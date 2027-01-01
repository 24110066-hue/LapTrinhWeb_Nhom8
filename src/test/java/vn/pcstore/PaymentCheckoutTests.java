package vn.pcstore;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;
import vn.pcstore.service.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:paymentcheckout;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "VNPAY_TMN_CODE=TESTCODE", "VNPAY_HASH_SECRET=test-fixture-secret-not-a-real-merchant"})
@AutoConfigureMockMvc @ActiveProfiles("test") @Transactional
class PaymentCheckoutTests {
  @Autowired MockMvc mvc;
  @Autowired OrderService service;
  @Autowired PaymentService payments;
  @Autowired CartService carts;
  @Autowired ProductRepository products;
  @Autowired UserAccountRepository users;
  @Autowired AddressRepository addresses;
  @Autowired CarrierRepository carriers;
  @Autowired PurchaseOrderRepository orders;
  @Autowired OrderEventRepository events;
  UserAccount buyer() { return users.findByEmailIgnoreCase("user@pcstore.vn").orElseThrow(); }
  Product product() { return products.findAll().get(0); }
  Long address() { return addresses.findByOwnerIdOrderByPrimaryAddressDescIdDesc(buyer().id).get(0).id; }
  Long carrier() { return carriers.findAll().get(0).id; }
  PurchaseOrder checkout(String method) {
    return service.buyNow(buyer().email,product().id,1,address(),carrier(),method,"",UUID.randomUUID().toString()).get(0);
  }
  Map<String,String> callback(PurchaseOrder o, String response) {
    var p=new HashMap<String,String>();
    p.put("vnp_TmnCode","TESTCODE"); p.put("vnp_TxnRef",o.paymentReference);
    p.put("vnp_Amount",o.total.multiply(BigDecimal.valueOf(100)).toBigIntegerExact().toString());
    p.put("vnp_ResponseCode",response);p.put("vnp_TransactionStatus",response);
    p.put("vnp_TransactionNo","TEST-TRANSACTION-100");
    p.put("vnp_SecureHash",payments.sign(payments.canonical(p)));return p;
  }
  @Test void checkoutShowsCodAndVnpayWithoutManualTransferOrQr() throws Exception {
    mvc.perform(get("/buy/"+product().id).with(user(buyer().email).roles("USER")))
      .andExpect(status().isOk()).andExpect(content().string(containsString("value=\"COD\"")))
      .andExpect(content().string(containsString("value=\"VNPAY\"")))
      .andExpect(content().string(not(containsString("BANK_TRANSFER"))))
      .andExpect(content().string(not(containsString("bank-confirm"))));
    String tmn=(String)ReflectionTestUtils.getField(payments,"tmn");
    ReflectionTestUtils.setField(payments,"tmn","");
    try { assertThatThrownBy(()->checkout("VNPAY")).isInstanceOf(IllegalArgumentException.class);
      assertThat(checkout("COD").paymentMethod).isEqualTo("COD");
    } finally { ReflectionTestUtils.setField(payments,"tmn",tmn); }
  }
  @Test void retiredMethodCannotCreateOrdersOrReserveStock() {
    long count=orders.count();int stock=product().stock;
    assertThatThrownBy(()->checkout("BANK_TRANSFER")).isInstanceOf(IllegalArgumentException.class);
    assertThat(orders.count()).isEqualTo(count);assertThat(product().stock).isEqualTo(stock);
  }
  @Test void singleShopVnpayCheckoutRedirectsToGatewayAndWaitsForIpn() throws Exception {
    var p=product();var session=new MockHttpSession();String key=UUID.randomUUID().toString();
    session.setAttribute("buyCheckoutKey",key);session.setAttribute("buyProductId",p.id);session.setAttribute("buyQuantity",1);
    mvc.perform(post("/checkout/buy-now").session(session).with(csrf()).with(user(buyer().email).roles("USER"))
      .param("productId",p.id.toString()).param("quantity","1").param("addressId",address().toString())
      .param("carrierId",carrier().toString()).param("paymentMethod","VNPAY").param("checkoutKey",key))
      .andExpect(status().is3xxRedirection()).andExpect(header().string("Location",startsWith("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?")));
    var order=orders.findByBuyerIdAndCheckoutKeyStartingWith(buyer().id,key+":").get(0);
    assertThat(order.paymentState).isEqualTo("PENDING");assertThat(order.paymentReference).matches("[0-9]+T[0-9a-f]{32}");
    var cb=callback(order,"00");
    var ret=get("/payments/vnpay/return");cb.forEach(ret::param);
    mvc.perform(ret).andExpect(status().isOk()).andExpect(content().string(containsString("VNPAY thông báo giao dịch thành công")));
    assertThat(order.paymentState).isEqualTo("PENDING");
    var ipn=get("/payments/vnpay/ipn");cb.forEach(ipn::param);
    mvc.perform(ipn).andExpect(status().isOk()).andExpect(jsonPath("$.RspCode").value("00"));
    assertThat(order.paymentState).isEqualTo("PAID");
    service.transition(order.shop.owner.email,order.id,OrderStatus.CONFIRMED,"");
    assertThat(order.status).isEqualTo(OrderStatus.CONFIRMED);
  }
  @Test void unpaidVnpayCannotBeConfirmedAndRepeatedSuccessDoesNotDuplicateEvents() {
    var o=checkout("VNPAY"); payments.link(buyer().email,o.id,"127.0.0.1");
    assertThatThrownBy(()->service.transition(o.shop.owner.email,o.id,OrderStatus.CONFIRMED,""))
      .isInstanceOf(IllegalArgumentException.class);
    var cb=callback(o,"00");assertThat(payments.ipn(cb).get("RspCode")).isEqualTo("00");
    long count=events.count();assertThat(payments.ipn(cb).get("RspCode")).isEqualTo("02");
    assertThat(events.count()).isEqualTo(count);
  }
  @Test void cancelReturnDoesNotMarkPaidAndLateIpnNeedsRefund() throws Exception {
    var o=checkout("VNPAY");payments.link(buyer().email,o.id,"127.0.0.1");
    var cb=callback(o,"24");var ret=get("/payments/vnpay/return");cb.forEach(ret::param);
    mvc.perform(ret).andExpect(status().isOk()).andExpect(content().string(containsString("Bạn đã hủy thanh toán")));
    assertThat(o.paymentState).isEqualTo("PENDING");
    service.transition(buyer().email,o.id,OrderStatus.CANCELED,"Hủy đơn kiểm thử thanh toán");
    assertThat(payments.ipn(callback(o,"00")).get("RspCode")).isEqualTo("00");
    assertThat(o.status).isEqualTo(OrderStatus.CANCELED);assertThat(o.paymentState).isEqualTo("REFUND_PENDING");
  }
  @Test void multiShopCheckoutOffersSeparatePaymentsAndRestrictsPaymentToBuyer() throws Exception {
    var p=product();var other=products.findAll().stream().filter(x->!x.shop.id.equals(p.shop.id)).findFirst().orElseThrow();
    carts.add(buyer().email,p.id,1);carts.add(buyer().email,other.id,1);
    var session=new MockHttpSession();String key=UUID.randomUUID().toString();session.setAttribute("checkoutKey",key);
    mvc.perform(post("/checkout").session(session).with(csrf()).with(user(buyer().email).roles("USER"))
      .param("addressId",address().toString()).param("carrierId",carrier().toString())
      .param("paymentMethod","VNPAY").param("checkoutKey",key)).andExpect(redirectedUrl("/orders"));
    var list=orders.findByBuyerIdAndCheckoutKeyStartingWith(buyer().id,key+":");assertThat(list).hasSize(2);
    mvc.perform(get("/orders").with(user(buyer().email).roles("USER")))
      .andExpect(status().isOk()).andExpect(content().string(containsString("/orders/"+list.get(0).id+"/pay")))
      .andExpect(content().string(containsString("/orders/"+list.get(1).id+"/pay")));
    assertThatThrownBy(()->payments.link(p.shop.owner.email,list.get(0).id,"127.0.0.1"))
      .isInstanceOf(IllegalArgumentException.class);
  }
  @Test void existingVnpayReferenceStillAcceptsTheMatchingCallback() {
    var o=checkout("VNPAY");o.paymentReference=o.id+"-existing-reference";orders.saveAndFlush(o);
    assertThat(payments.ipn(callback(o,"00")).get("RspCode")).isEqualTo("00");
    assertThat(o.paymentState).isEqualTo("PAID");
  }
  @Test void oldConfirmationEndpointIsGoneAndLegacyOrderStillRenders() throws Exception {
    var o=checkout("COD");o.paymentMethod="LEGACY";o.paymentState="PAID";orders.saveAndFlush(o);
    mvc.perform(get("/orders/"+o.id).with(user(buyer().email).roles("USER")))
      .andExpect(status().isOk()).andExpect(content().string(containsString("Phương thức cũ")))
      .andExpect(content().string(containsString("Đã thanh toán")))
      .andExpect(content().string(not(containsString("bank-confirm"))))
      .andExpect(content().string(not(containsString("QR_chuyentien"))));
    mvc.perform(post("/orders/"+o.id+"/bank-confirm").with(csrf()).with(user("admin@pcstore.vn").roles("ADMIN"))
      .param("receivedAmount",o.total.toPlainString()).param("reference","TEST-REMOVED"))
      .andExpect(status().isNotFound());
    assertThat(o.paymentState).isEqualTo("PAID");
  }
}
