package vn.pcstore;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.config.CatalogUpgrade;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;
import vn.pcstore.service.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CompletionTests {
  @Autowired ProductRepository products;
  @Autowired ShopRepository shops;
  @Autowired UserAccountRepository users;
  @Autowired CouponRepository coupons;
  @Autowired PurchaseOrderRepository orders;
  @Autowired ManagementService management;
  @Autowired CatalogService catalog;
  @Autowired ViewService views;
  @Autowired RevenueService revenue;
  @Autowired CatalogUpgrade upgrade;
  @Autowired MockMvc mvc;

  UserAccount u(String name) { return users.findByEmailIgnoreCase(name + "@pcstore.vn").orElseThrow(); }
  Product p() { return products.findAll().get(0); }

  @Test void dataUpgradeDoesNotResetExistingNamePhotoStockAndKeepsStableSku() {
    var p = p();
    p.sku = null; p.name = "Cấu hình riêng của nhóm";
    p.image = "/assets/products/my-personal-photo.jpg"; p.stock = 7;
    products.saveAndFlush(p);
    upgrade.run();
    String sku = p.sku;
    upgrade.run();
    assertThat(sku).startsWith("LEGACY-");
    assertThat(p.sku).isEqualTo(sku);
    assertThat(p.name).isEqualTo("Cấu hình riêng của nhóm");
    assertThat(p.stock).isEqualTo(7);
    assertThat(p.image).endsWith("my-personal-photo.jpg");
  }

  @Test void sameSkuFindsOtherBranchEvenWithDifferentDisplayNameAndIndependentStock() {
    var first = p();
    var branch = shops.findByOwnerId(u("vendor2").id).orElseThrow();
    management.productWithSku(u("vendor2").email, null, branch.id, first.category.id,
        "Tên quảng cáo tại chi nhánh khác", first.brand, "Mô tả sản phẩm tại chi nhánh", "RAM 16 GB",
        first.price, 4, 0, true, null, first.sku);
    var second = products.findByShopIdAndSku(branch.id, first.sku).orElseThrow();
    int otherStock = second.stock;
    first.name = "Tên mới không thay đổi model";
    first.stock = 0;
    products.saveAndFlush(first);
    assertThat(catalog.stockedBranches(first)).extracting(x -> x.id).contains(second.id).doesNotContain(first.id);
    assertThat(second.stock).isEqualTo(otherStock);
  }

  @Test void duplicateSkuInOneBranchAndDifferentBrandAcrossBranchesAreRejected() {
    var p = p(); var branch = shops.findByOwnerId(u("vendor2").id).orElseThrow();
    assertThatThrownBy(() -> management.productWithSku("admin@pcstore.vn", null, p.shop.id,
        p.category.id, p.name, p.brand, p.description, p.specs, p.price, 3, 0, true, null, p.sku))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("đã tồn tại");
    assertThatThrownBy(() -> management.productWithSku("admin@pcstore.vn", null, branch.id,
        p.category.id, p.name, "Hãng khác", p.description, p.specs, p.price, 3, 0, true, null, p.sku))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("cùng danh mục");
  }

  @Test void managerCannotCreateEditOrReadGlobalCoupon() {
    assertThatThrownBy(() -> management.coupon(u("manager").email, null, "GLOBAL", null,
        "PERCENT", 10, BigDecimal.ZERO, BigDecimal.TEN, 10, 30, true))
        .isInstanceOf(AccessDeniedException.class);
    var global = coupons.findAll().stream().filter(c -> c.shop == null).findFirst().orElseThrow();
    assertThatThrownBy(() -> views.editCoupon(u("manager"), global.id)).isInstanceOf(AccessDeniedException.class);
    assertThat(views.workCoupons(u("manager"))).allMatch(c -> c.shop != null);
  }

  @Test void managerCanCreateShopCouponButCannotCreateCouponForForeignShop() {
    var own = shops.findByOwnerId(u("vendor").id).orElseThrow();
    var foreign = shops.findByOwnerId(u("vendor2").id).orElseThrow();
    management.coupon(u("manager").email, null, "MGRSHOP", own.id, "SHIPPING", 10,
        BigDecimal.ZERO, BigDecimal.valueOf(30000), 10, 30, true);
    assertThat(views.workCoupons(u("manager"))).anyMatch(c -> c.code.equals("MGRSHOP"));
    assertThatThrownBy(() -> management.coupon(u("manager").email, null, "MGROTHER", foreign.id,
        "PERCENT", 10, BigDecimal.ZERO, BigDecimal.TEN, 10, 30, true))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test void contactDetailsAreOwnedValidatedAndShownAtProduct() throws Exception {
    var p = p();
    management.shopContact("admin@pcstore.vn", p.shop.id, "122 Đường thử nghiệm, TP.HCM", "0376231388");
    mvc.perform(get("/products/" + p.id)).andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("122 Đường thử nghiệm")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString(p.sku)));
    assertThatThrownBy(() -> management.shopContact(u("vendor2").email, p.shop.id, "Địa chỉ khác", "0376231388"))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test void revenueFiltersByDeliveryDayScopeAndExcludesReturnedOrders() {
    var o = orders.findAll().stream().filter(x -> x.status == OrderStatus.DELIVERED).findFirst().orElseThrow();
    LocalDate day = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    o.deliveredAt = day.atTime(12, 0).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant();
    o.subtotal = new BigDecimal("1000000"); o.discount = new BigDecimal("100000");
    o.commissionRate = new BigDecimal("5"); orders.saveAndFlush(o);
    assertThat(revenue.report(u("vendor"), day, day).net()).isEqualByComparingTo("855000");
    assertThat(revenue.report(u("vendor2"), day, day).net()).isEqualByComparingTo("0");
    assertThat(revenue.report(u("vendor"), day.minusDays(3), day.minusDays(1)).net()).isEqualByComparingTo("0");
    o.status = OrderStatus.RETURNED; orders.saveAndFlush(o);
    assertThat(revenue.report(u("vendor"), day, day).net()).isEqualByComparingTo("0");
  }

  @Test void revenueCsvAndAccessChecks() throws Exception {
    mvc.perform(get("/work/revenue.csv").with(user(u("vendor").email).roles("VENDOR")))
        .andExpect(status().isOk()).andExpect(header().string("Content-Disposition", "attachment; filename=pcstore-revenue.csv"));
    mvc.perform(get("/work/revenue.csv").with(user(u("user").email)))
        .andExpect(status().isForbidden());
    assertThatThrownBy(() -> revenue.report(u("admin"), LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1)))
        .isInstanceOf(IllegalArgumentException.class);
  }
  @Test void dashboardRendersNewChartsAndKeepsRevenueScoped() throws Exception {
    LocalDate day = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    for (String role : java.util.List.of("vendor", "manager", "admin")) {
      mvc.perform(get("/work").param("from", day.minusDays(7).toString()).param("to", day.toString())
              .with(user(u(role).email).roles(role.toUpperCase(java.util.Locale.ROOT))))
          .andExpect(status().isOk())
          .andExpect(content().string(org.hamcrest.Matchers.containsString("revenue-chart")))
          .andExpect(content().string(org.hamcrest.Matchers.containsString("status-chart")));
    }
    mvc.perform(get("/work").with(user(u("user").email).roles("USER")))
        .andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("revenue-chart"))));
  }

}
