package vn.pcstore;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;
import vn.pcstore.service.*;
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test") @Transactional
class OrderUiTests {
 @Autowired AccountService account;
 @Autowired OrderEventRepository events;
 @Autowired MockMvc mvc; @Autowired OrderService service;
 @Autowired ProductRepository products; @Autowired UserAccountRepository users;
 @Autowired AddressRepository addresses; @Autowired CarrierRepository carriers;
 @Autowired CouponRepository coupons; @Autowired ViewService views;
 PurchaseOrder create() {
  var u=users.findByEmailIgnoreCase("user@pcstore.vn").orElseThrow();
  var p=products.findAll().get(0);
  return service.buyNow(u.email,p.id,1,addresses.findByOwnerIdOrderByPrimaryAddressDescIdDesc(u.id).get(0).id,
    carriers.findAll().get(0).id,"COD","",UUID.randomUUID().toString()).get(0);
 }
 @Test void buyerSeesWaitingMessageAndSingleSelectCoupons() throws Exception {
  create();
  mvc.perform(get("/orders").with(user("user@pcstore.vn").roles("USER"))).andExpect(status().isOk())
   .andExpect(content().string(org.hamcrest.Matchers.containsString("Chờ shop xác nhận")))
   .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("data-confirm=\"Xác nhận đã kiểm tra")))) ;
  mvc.perform(get("/buy/"+products.findAll().get(0).id).with(user("user@pcstore.vn").roles("USER")))
   .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("form=\"checkout-form\"")))
   .andExpect(content().string(org.hamcrest.Matchers.containsString("type=\"radio\"")));
 }
 @Test void sellerCanConfirmOnlyOwnScopedOrderAndBuyerSeesUpdate() throws Exception {
  var o=create();
  mvc.perform(get("/work/orders?status=NEW").with(user(o.shop.owner.email).roles("VENDOR")))
   .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Xác nhận đơn")));
  mvc.perform(post("/orders/"+o.id+"/status").with(csrf()).with(user(o.shop.owner.email).roles("VENDOR"))
    .param("status","CONFIRMED")).andExpect(status().is3xxRedirection());
  assertThat(o.status).isEqualTo(OrderStatus.CONFIRMED);
  mvc.perform(get("/orders?status=CONFIRMED").with(user(o.buyer.email).roles("USER"))).andExpect(status().isOk());
 }
 @Test void foreignSellerCannotSeeConfirmOrAssignAnotherShopsOrder() throws Exception {
  var o=create();
  var foreign=products.findAll().stream().filter(p->!p.shop.id.equals(o.shop.id)).findFirst().orElseThrow().shop.owner;
  mvc.perform(get("/work/orders").with(user(foreign.email).roles("VENDOR")))
   .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Đơn #"+o.id+"<"))));
  mvc.perform(get("/orders/"+o.id).with(user(foreign.email).roles("VENDOR"))).andExpect(status().isForbidden());
  assertThatThrownBy(()->service.transition(foreign.email,o.id,OrderStatus.CONFIRMED,"")).isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
  var shipper=users.findByEmailIgnoreCase("shipper@pcstore.vn").orElseThrow();
  assertThatThrownBy(()->service.assign(foreign.email,o.id,shipper.id)).isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
 }
 @Test void sellerConfirmsAssignsShipperAndBuyerTracksDeliveredOrder() throws Exception {
  var o=create(); var shipper=users.findByEmailIgnoreCase("shipper@pcstore.vn").orElseThrow();
  service.transition(o.shop.owner.email,o.id,OrderStatus.CONFIRMED,"");
  mvc.perform(get("/orders/"+o.id).with(user(o.shop.owner.email).roles("VENDOR")))
   .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Phân công shipper")));
  service.assign(o.shop.owner.email,o.id,shipper.id);
  for(var st:new OrderStatus[]{OrderStatus.PICKED_UP,OrderStatus.SHIPPING,OrderStatus.DELIVERED}) service.transition(shipper.email,o.id,st,"");
  assertThat(o.status).isEqualTo(OrderStatus.DELIVERED); assertThat(o.paymentState).isEqualTo("PAID");
  mvc.perform(get("/orders/"+o.id).with(user(o.buyer.email).roles("USER")))
   .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Đã giao")));
 }
 @Test void vendorWithoutShopCanRegisterAndThenAddProductToOwnShop() throws Exception {
  var owner=new UserAccount();owner.email="new-vendor-"+UUID.randomUUID()+"@example.test";
  owner.name="Vendor mới";owner.enabled=true;owner.role=Role.VENDOR;
  owner.password=users.findByEmailIgnoreCase("user@pcstore.vn").orElseThrow().password;users.saveAndFlush(owner);
  mvc.perform(get("/account").with(user(owner.email).roles("VENDOR"))).andExpect(status().isOk())
   .andExpect(content().string(org.hamcrest.Matchers.containsString("Đăng ký mở shop")));
  mvc.perform(get("/seller/products/edit").with(user(owner.email).roles("VENDOR"))).andExpect(status().isOk())
   .andExpect(content().string(org.hamcrest.Matchers.containsString("Chưa có cửa hàng để thêm sản phẩm")))
   .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("id=\"shopId\""))));
  mvc.perform(post("/account/shop").with(csrf()).with(user(owner.email).roles("VENDOR"))
    .param("name","Shop của Vendor mới").param("description","Shop máy tính của tài khoản Vendor mới"))
   .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/seller/products/edit"));
  var shop=views.ownedShop(owner);assertThat(shop).isNotNull();assertThat(shop.active).isFalse();
  mvc.perform(get("/seller/products/edit").with(user(owner.email).roles("VENDOR"))).andExpect(status().isOk())
   .andExpect(content().string(org.hamcrest.Matchers.containsString("Shop của Vendor mới")))
   .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"shopId\"")));
  mvc.perform(get("/account/shop").with(user(owner.email).roles("VENDOR")))
   .andExpect(redirectedUrl("/seller/shops"));
  var category=products.findAll().get(0).category;
  mvc.perform(post("/seller/products").with(csrf()).with(user(owner.email).roles("VENDOR"))
    .param("shopId",shop.id.toString()).param("categoryId",category.id.toString())
    .param("name","Sản phẩm kiểm thử Vendor").param("brand","TEST")
    .param("description","Mô tả sản phẩm kiểm thử cửa hàng mới").param("specs","Thông số kiểm thử")
    .param("price","100000").param("stock","5").param("active","true"))
   .andExpect(redirectedUrl("/seller/products"));
  assertThat(products.findByShopIdOrderByIdDesc(shop.id)).hasSize(1);
 }
 @Test void voucherListExcludesForeignShopAndInsufficientSubtotal() {
  var o=create();var c=new Coupon();c.code="UI-FOREIGN";c.shop=products.findAll().stream().filter(p->!p.shop.id.equals(o.shop.id)).findFirst().orElseThrow().shop;coupons.save(c);
  var high=new Coupon();high.code="UI-MIN";high.minOrder=new java.math.BigDecimal("999999999");coupons.save(high);
  var u=o.buyer;var p=o.lines.get(0).product;
  @SuppressWarnings("unchecked") var list=(java.util.List<Coupon>)views.buyNow(u,p.id,1).get("coupons");
  assertThat(list).noneMatch(x->x.code.equals("UI-FOREIGN")||x.code.equals("UI-MIN"));
 }
 PurchaseOrder deliver() {
  var o=create();var shipper=users.findByEmailIgnoreCase("shipper@pcstore.vn").orElseThrow();
  service.transition(o.shop.owner.email,o.id,OrderStatus.CONFIRMED,"");service.assign(o.shop.owner.email,o.id,shipper.id);
  for(var state:new OrderStatus[]{OrderStatus.PICKED_UP,OrderStatus.SHIPPING,OrderStatus.DELIVERED}) service.transition(shipper.email,o.id,state,"");
  return o;
 }
 @Test void buyerReceiptIsRequiredBeforeInlineReviewAndDoesNotChangeMoneyOrStock() throws Exception {
  var o=deliver();var p=o.lines.get(0).product;int stock=p.stock;long sold=p.sold;var total=o.total;
  mvc.perform(get("/orders/"+o.id).with(user(o.buyer.email).roles("USER")))
    .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Đã nhận hàng")));
  assertThatThrownBy(()->account.review(o.buyer.email,p.id,5,"x".repeat(60),null)).isInstanceOf(IllegalArgumentException.class);
  mvc.perform(post("/orders/"+o.id+"/received").with(csrf()).with(user(o.buyer.email).roles("USER")))
    .andExpect(redirectedUrl("/orders/"+o.id+"#reviews"));
  assertThat(o.receivedAt).isNotNull();long count=events.count();service.confirmReceived(o.buyer.email,o.id);assertThat(events.count()).isEqualTo(count);
  assertThat(p.stock).isEqualTo(stock);assertThat(p.sold).isEqualTo(sold);assertThat(o.total).isEqualTo(total);assertThat(o.paymentState).isEqualTo("PAID");
  mvc.perform(get("/orders/"+o.id).with(user(o.buyer.email).roles("USER")))
    .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Đánh giá sản phẩm")));
  mvc.perform(post("/orders/"+o.id+"/reviews/"+p.id).with(csrf()).with(user(o.buyer.email).roles("USER"))
    .param("stars","5").param("content","Sản phẩm hoạt động ổn định và đóng gói cẩn thận, giao hàng đúng thời gian dự kiến."))
    .andExpect(redirectedUrl("/orders/"+o.id+"#reviews"));
  assertThat(views.canReview(o.buyer,p.id)).isFalse();
  mvc.perform(get("/orders").with(user(o.buyer.email).roles("USER"))).andExpect(status().isOk());
  mvc.perform(get("/orders/"+o.id).with(user(o.buyer.email).roles("USER"))).andExpect(status().isOk());
 }
 @Test void receiptRejectsOtherActorsPrematureOrdersAndMissingCsrf() throws Exception {
  var o=create();assertThatThrownBy(()->service.confirmReceived(o.buyer.email,o.id)).isInstanceOf(IllegalArgumentException.class);
  var delivered=deliver();
  for(String email:new String[]{"user2@pcstore.vn",delivered.shop.owner.email,"shipper@pcstore.vn","admin@pcstore.vn"})
    assertThatThrownBy(()->service.confirmReceived(email,delivered.id)).isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
  mvc.perform(post("/orders/"+delivered.id+"/received").with(user(delivered.buyer.email).roles("USER"))).andExpect(status().isForbidden());
  assertThat(delivered.receivedAt).isNull();
 }
 @Test void receiptKeepsReturnFlowAvailableAndCannotBeConfirmedAfterReturn() {
  var o=deliver();service.confirmReceived(o.buyer.email,o.id);
  service.transition(o.buyer.email,o.id,OrderStatus.RETURN_REQUESTED,"Sản phẩm cần đổi mẫu khác phù hợp hơn");
  assertThatThrownBy(()->service.confirmReceived(o.buyer.email,o.id)).isInstanceOf(IllegalArgumentException.class);
  assertThat(o.status).isEqualTo(OrderStatus.RETURN_REQUESTED);
 }
}
