package vn.pcstore;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;
import vn.pcstore.service.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MarketplaceTests {
  @Autowired MockMvc mvc;
  @Autowired UserAccountRepository users;
  @Autowired ProductRepository products;
  @Autowired ShopRepository shops;
  @Autowired AddressRepository addresses;
  @Autowired CarrierRepository carriers;
  @Autowired CouponRepository coupons;
  @Autowired PurchaseOrderRepository orders;
  @Autowired OtpTokenRepository otps;
  @Autowired CartLineRepository carts;
  @Autowired AccessService access;
  @Autowired CatalogService catalog;
  @Autowired CartService cart;
  @Autowired OrderService service;
  @Autowired AccountService account;
  @Autowired ManagementService management;
  @Autowired AuthService auth;
  @Autowired PasswordEncoder passwords;
  @Autowired TokenService tokens;
  @Autowired PaymentService payments;

  UserAccount u(String email) {
    return users.findByEmailIgnoreCase(email + "@pcstore.vn").orElseThrow();
  }

  Product product(int index) {
    return products.findAll().get(index);
  }

  Long address() {
    return addresses.findByOwnerIdOrderByPrimaryAddressDescIdDesc(u("user").id).get(0).id;
  }

  Long carrier() {
    return carriers.findAll().get(0).id;
  }

  PurchaseOrder checkout() {
    cart.add(u("user").email, product(0).id, 1);
    return service
        .checkout(u("user").email, address(), carrier(), "COD", "", UUID.randomUUID().toString())
        .get(0);
  }

  @AfterEach
  void restorePayment() {
    ReflectionTestUtils.setField(payments, "tmn", "");
    ReflectionTestUtils.setField(payments, "secret", "");
  }

  @Test
  void guestHomeRequiresMoreThanTenSoldAndDescending() {
    var page = catalog.search(null, null, null, null, null, "", "", 0, true);
    assertThat(page.getContent()).hasSize(12).allMatch(p -> p.sold > 10);
    assertThat(page.getContent())
        .extracting(p -> p.sold)
        .isSortedAccordingTo(Comparator.reverseOrder());
  }

  @Test
  void listsTopTwentyArePaginated() {
    var p = catalog.search(null, null, null, null, null, "", "new", 0, false);
    assertThat(p.getTotalElements()).isEqualTo(20);
    assertThat(p.getContent()).hasSize(8);
    assertThat(catalog.search(null, null, null, null, null, "", "new", 2, false).getContent())
        .hasSize(4);
  }

  @Test
  void priceFilterUsesDiscountedPrice() {
    var page =
        catalog.search(
            null,
            null,
            null,
            BigDecimal.valueOf(1000000),
            BigDecimal.valueOf(3000000),
            "price-asc",
            "",
            0,
            false);
    assertThat(page.getContent())
        .allMatch(
            p ->
                p.getSalePrice().compareTo(BigDecimal.valueOf(1000000)) >= 0
                    && p.getSalePrice().compareTo(BigDecimal.valueOf(3000000)) <= 0);
    assertThat(page.getContent()).extracting(Product::getSalePrice).isSorted();
  }

  @Test
  void passwordStoredAsBcrypt() {
    assertThat(u("user").password).startsWith("$2");
    assertThat(passwords.matches("Demo@12345", u("user").password)).isTrue();
  }

  @Test
  void otpActivationAndSingleUse() {
    auth.register("new@example.com", "Người dùng mới", "Strong@12345");
    var user = users.findByEmailIgnoreCase("new@example.com").orElseThrow();
    assertThat(user.enabled).isFalse();
    var t = otps.findByOwnerIdAndPurpose(user.id, "ACTIVATE").orElseThrow();
    t.codeHash = passwords.encode("123456");
    otps.save(t);
    auth.verify(user.email, "ACTIVATE", "123456", "");
    assertThat(user.enabled).isTrue();
    assertThatThrownBy(() -> auth.verify(user.email, "ACTIVATE", "123456", ""))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void otpLimitsAttempts() {
    auth.request(u("user").email, "RESET");
    var t = otps.findByOwnerIdAndPurpose(u("user").id, "RESET").orElseThrow();
    t.codeHash = passwords.encode("123456");
    otps.save(t);
    for (int i = 0; i < 5; i++)
      assertThatThrownBy(() -> auth.verify(u("user").email, "RESET", "000000", "Changed@123"))
          .isInstanceOf(IllegalArgumentException.class);
    assertThat(t.attempts).isEqualTo(5);
    assertThatThrownBy(() -> auth.verify(u("user").email, "RESET", "123456", "Changed@123"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void expiredOtpRejected() {
    auth.request(u("user").email, "RESET");
    var t = otps.findByOwnerIdAndPurpose(u("user").id, "RESET").orElseThrow();
    t.codeHash = passwords.encode("123456");
    t.expiresAt = Instant.now().minusSeconds(1);
    otps.save(t);
    assertThatThrownBy(() -> auth.verify(u("user").email, "RESET", "123456", "Changed@123"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void otpCooldown() {
    auth.request(u("user").email, "RESET");
    assertThatThrownBy(() -> auth.request(u("user").email, "RESET"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void checkoutSplitsShopsAndIsIdempotent() {
    var a = product(0);
    var b = product(1);
    int stock = a.stock;
    cart.add(u("user").email, a.id, 2);
    cart.add(u("user").email, b.id, 1);
    String key = UUID.randomUUID().toString();
    var result = service.checkout(u("user").email, address(), carrier(), "COD", "PC10", key);
    assertThat(result).hasSize(2);
    assertThat(a.stock).isEqualTo(stock - 2);
    assertThat(result.get(0).discount).isPositive();
    assertThat(carts.findByOwnerIdOrderByIdAsc(u("user").id)).isEmpty();
    assertThat(service.checkout(u("user").email, address(), carrier(), "COD", "PC10", key))
        .extracting(o -> o.id)
        .containsExactlyInAnyOrderElementsOf(result.stream().map(o -> o.id).toList());
  }

  @Test
  void checkoutRechecksStock() {
    var p = product(0);
    cart.add(u("user").email, p.id, 2);
    p.stock = 1;
    products.saveAndFlush(p);
    assertThatThrownBy(
            () ->
                service.checkout(
                    u("user").email, address(), carrier(), "COD", "", UUID.randomUUID().toString()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void foreignAddressRejected() {
    cart.add(u("user2").email, product(0).id, 1);
    assertThatThrownBy(
            () ->
                service.checkout(
                    u("user2").email,
                    address(),
                    carrier(),
                    "COD",
                    "",
                    UUID.randomUUID().toString()))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void cartOwnershipEnforced() {
    cart.add(u("user").email, product(0).id, 1);
    var c = carts.findByOwnerIdOrderByIdAsc(u("user").id).get(0);
    assertThatThrownBy(() -> cart.update(u("user2").email, c.id, 0))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void cancelRestoresStockExactlyOnce() {
    var p = product(0);
    int before = p.stock;
    var o = checkout();
    service.transition(u("user").email, o.id, OrderStatus.CANCELED, "Đổi cấu hình máy");
    assertThat(p.stock).isEqualTo(before);
    assertThatThrownBy(
            () ->
                service.transition(u("user").email, o.id, OrderStatus.CANCELED, "Đổi cấu hình máy"))
        .isInstanceOf(AccessDeniedException.class);
    assertThat(p.stock).isEqualTo(before);
  }

  @Test
  void foreignVendorCannotEditProduct() {
    assertThatThrownBy(() -> management.hideProduct(u("vendor2").email, product(0).id))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void managerCannotReadOtherShopOrder() {
    var o =
        orders.findAll().stream()
            .filter(x -> !x.shop.id.equals(product(0).shop.id))
            .findFirst()
            .orElseThrow();
    assertThatThrownBy(() -> service.read(u("manager").email, o.id))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void unassignedShipperCannotTransition() {
    var o = checkout();
    service.transition(u("vendor").email, o.id, OrderStatus.CONFIRMED, "");
    assertThatThrownBy(
            () -> service.transition(u("shipper").email, o.id, OrderStatus.PICKED_UP, ""))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void completeCodDeliveryReturnAndManualRefund() {
    var o = checkout();
    int stock = product(0).stock;
    service.transition(u("vendor").email, o.id, OrderStatus.CONFIRMED, "");
    service.assign(u("vendor").email, o.id, u("shipper").id);
    service.transition(u("shipper").email, o.id, OrderStatus.PICKED_UP, "");
    service.transition(u("shipper").email, o.id, OrderStatus.SHIPPING, "");
    service.transition(u("shipper").email, o.id, OrderStatus.DELIVERED, "");
    assertThat(o.paymentState).isEqualTo("PAID");
    service.transition(
        u("user").email, o.id, OrderStatus.RETURN_REQUESTED, "Sản phẩm cần đổi mẫu phù hợp hơn");
    service.transition(
        u("vendor").email, o.id, OrderStatus.RETURNED, "Đã nhận lại hàng và kiểm tra");
    assertThat(product(0).stock).isEqualTo(stock + 1);
    assertThat(o.paymentState).isEqualTo("REFUND_PENDING");
    service.refund(u("admin").email, o.id, "BANK-TEST-123");
    assertThat(o.status).isEqualTo(OrderStatus.REFUNDED);
  }

  @Test
  void userCannotSkipOrderStates() {
    var o = checkout();
    assertThatThrownBy(() -> service.transition(u("user").email, o.id, OrderStatus.DELIVERED, ""))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void reviewRequiresPurchaseAndFiftyCharacters() {
    assertThatThrownBy(
            () -> account.review(u("user2").email, product(0).id, 5, "x".repeat(60), null))
        .isInstanceOf(IllegalArgumentException.class);
    var delivered =
        orders.findAll().stream()
            .filter(o -> o.status == OrderStatus.DELIVERED)
            .findFirst()
            .orElseThrow();
    service.confirmReceived(delivered.buyer.email, delivered.id);
    Long pid = delivered.lines.get(0).product.id;
    assertThatThrownBy(() -> account.review(u("user").email, pid, 5, "short", null))
        .isInstanceOf(IllegalArgumentException.class);
    account.review(
        u("user").email,
        pid,
        5,
        "Sản phẩm hoạt động ổn định, đóng gói cẩn thận và giao hàng nhanh chóng.",
        null);
    assertThatThrownBy(() -> account.review(u("user").email, pid, 5, "x".repeat(60), null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void htmlUploadRejected() {
    var delivered =
        orders.findAll().stream()
            .filter(o -> o.status == OrderStatus.DELIVERED)
            .findFirst()
            .orElseThrow();
    service.confirmReceived(delivered.buyer.email, delivered.id);
    var file =
        new MockMultipartFile(
            "media", "x.png", "image/png", "<script>alert(1)</script>".getBytes());
    assertThatThrownBy(
            () ->
                account.review(
                    u("user").email, delivered.lines.get(0).product.id, 5, "x".repeat(60), file))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void expiredCouponRejected() {
    var c = coupons.findByCodeIgnoreCase("PC10").orElseThrow();
    c.endsAt = Instant.now().minusSeconds(1);
    coupons.save(c);
    cart.add(u("user").email, product(0).id, 1);
    assertThatThrownBy(
            () ->
                service.checkout(
                    u("user").email,
                    address(),
                    carrier(),
                    "COD",
                    "PC10",
                    UUID.randomUUID().toString()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shippingCouponDoesNotReduceShopRevenue() {
    cart.add(u("user").email, product(0).id, 1);
    var o =
        service
            .checkout(
                u("user").email,
                address(),
                carrier(),
                "COD",
                "FREESHIP",
                UUID.randomUUID().toString())
            .get(0);
    assertThat(o.shipping).isZero();
    assertThat(o.discount).isZero();
    assertThat(o.getShopRevenue()).isEqualByComparingTo(o.subtotal.subtract(o.getPlatformFee()));
  }

  @Test
  void jwtSignatureAndAccountRevocation() throws Exception {
    String jwt = (String) tokens.token(u("user").email, "Demo@12345").get("access_token");
    mvc.perform(get("/api/me").header("Authorization", "Bearer " + jwt))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value(u("user").email));
    mvc.perform(get("/api/me").header("Authorization", "Bearer " + jwt + "x"))
        .andExpect(status().isUnauthorized());
    u("user").tokenVersion++;
    users.saveAndFlush(u("user"));
    mvc.perform(get("/api/me").header("Authorization", "Bearer " + jwt))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void apiDoesNotAcceptSessionAuth() throws Exception {
    mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(username = "user@pcstore.vn")
  void csrfAndRoleSecurity() throws Exception {
    mvc.perform(post("/cart/add").param("productId", product(0).id.toString()))
        .andExpect(status().isForbidden());
    mvc.perform(get("/manage/users")).andExpect(status().isForbidden());
    mvc.perform(get("/seller/products")).andExpect(status().isForbidden());
  }

  @Test
  void anonymousPagesRender() throws Exception {
    for (String url :
        List.of(
            "/",
            "/products",
            "/products?kind=new",
            "/products?sort=price-asc&min=1000000",
            "/products/" + product(0).id,
            "/shops",
            "/shops/" + product(0).shop.id,
            "/login",
            "/auth/register",
            "/auth/forgot",
            "/auth/otp")) mvc.perform(get(url)).andExpect(status().isOk());
  }

  @Test
  @WithMockUser(username = "user@pcstore.vn")
  void buyerPagesRender() throws Exception {
    for (String url :
        List.of(
            "/account",
            "/cart",
            "/account/saved",
            "/account/saved?kind=viewed",
            "/account/shop",
            "/orders",
            "/orders/1",
            "/work")) mvc.perform(get(url)).andExpect(status().isOk());
    cart.add(u("user").email, product(0).id, 1);
    mvc.perform(get("/cart")).andExpect(status().isOk());
  }

  @Test
  @WithMockUser(username = "admin@pcstore.vn", roles = "ADMIN")
  void allManagementPagesRender() throws Exception {
    for (String url :
        List.of(
            "/work",
            "/work/orders",
            "/seller/products",
            "/seller/products/edit",
            "/seller/products/edit?id=" + product(0).id,
            "/seller/shops",
            "/seller/coupons",
            "/seller/coupons?id=1",
            "/manage/users",
            "/manage/settings",
            "/orders/2")) mvc.perform(get(url)).andExpect(status().isOk());
  }

  @Test
  @WithMockUser(username = "shipper@pcstore.vn", roles = "SHIPPER")
  void shipperPagesRender() throws Exception {
    mvc.perform(get("/shipper")).andExpect(status().isOk());
    mvc.perform(get("/work/orders")).andExpect(status().isOk());
  }

  @Test
  void vnpayRejectsForgeryWrongAmountAndIsIdempotent() {
    ReflectionTestUtils.setField(payments, "tmn", "TESTCODE");
    ReflectionTestUtils.setField(payments, "secret", "test-vnpay-secret-123456789");
    cart.add(u("user").email, product(0).id, 1);
    var o =
        service
            .checkout(
                u("user").email, address(), carrier(), "VNPAY", "", UUID.randomUUID().toString())
            .get(0);
    String link = payments.link(u("user").email, o.id, "127.0.0.1");
    assertThat(link).contains("vnp_SecureHash=");
    var p = new HashMap<String, String>();
    p.put("vnp_TmnCode", "TESTCODE");
    p.put("vnp_TxnRef", o.paymentReference);
    p.put("vnp_Amount", o.total.multiply(BigDecimal.valueOf(100)).toPlainString());
    p.put("vnp_ResponseCode", "00");
    p.put("vnp_TransactionStatus", "00");
    p.put("vnp_SecureHash", "forged");
    assertThat(payments.ipn(p).get("RspCode")).isEqualTo("97");
    p.put("vnp_SecureHash", payments.sign(payments.canonical(p)));
    assertThat(payments.ipn(p).get("RspCode")).isEqualTo("00");
    assertThat(o.paymentState).isEqualTo("PAID");
    assertThat(payments.ipn(p).get("RspCode")).isEqualTo("02");
  }

  @Test
  void vnpaySignedWrongAmountRejected() {
    ReflectionTestUtils.setField(payments, "tmn", "TESTCODE");
    ReflectionTestUtils.setField(payments, "secret", "test-vnpay-secret-123456789");
    cart.add(u("user").email, product(0).id, 1);
    var o =
        service
            .checkout(
                u("user").email, address(), carrier(), "VNPAY", "", UUID.randomUUID().toString())
            .get(0);
    payments.link(u("user").email, o.id, "127.0.0.1");
    var p =
        new HashMap<String, String>(
            Map.of(
                "vnp_TmnCode",
                "TESTCODE",
                "vnp_TxnRef",
                o.paymentReference,
                "vnp_Amount",
                "1",
                "vnp_ResponseCode",
                "00",
                "vnp_TransactionStatus",
                "00"));
    p.put("vnp_SecureHash", payments.sign(payments.canonical(p)));
    assertThat(payments.ipn(p).get("RspCode")).isEqualTo("04");
    assertThat(o.paymentState).isEqualTo("PENDING");
  }
}
