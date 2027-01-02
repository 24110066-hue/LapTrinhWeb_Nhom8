package vn.pcstore;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;
import vn.pcstore.service.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class VendorManagerTests {
  @Autowired MockMvc mvc;
  @Autowired UserAccountRepository users;
  @Autowired ShopRepository shops;
  @Autowired ProductRepository products;
  @Autowired CategoryRepository categories;
  @Autowired CarrierRepository carriers;
  @Autowired CouponRepository coupons;
  @Autowired ManagementService management;
  @Autowired CatalogService catalog;
  @Autowired ViewService views;

  private UserAccount account(String name) {
    return users.findByEmailIgnoreCase(name + "@pcstore.vn").orElseThrow();
  }

  private Shop shop(String vendor) {
    return shops.findByOwnerId(account(vendor).id).orElseThrow();
  }

  private Product sample(Shop shop) {
    return products.findByShopIdOrderByIdDesc(shop.id).get(0);
  }

  private java.util.List<Product> search(String sku) {
    return catalog.search(sku, null, null, null, null, "", "", 0, false).getContent();
  }

  @Test
  void buyerRegistersShopAndWaitsForAdminApproval() throws Exception {
    var buyer = account("user2");
    assertThat(shops.findByOwnerId(buyer.id)).isEmpty();
    mvc.perform(post("/account/shop").with(user(buyer.email).roles("USER")).with(csrf())
            .param("name", "Shop kiem thu Khuong")
            .param("description", "Cua hang thu nghiem linh kien may tinh"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/seller/products/edit"));
    var created = shops.findByOwnerId(buyer.id).orElseThrow();
    assertThat(created.active).isFalse();
    assertThat(users.findById(buyer.id).orElseThrow().role).isEqualTo(Role.VENDOR);
    assertThat(views.shops()).extracting(s -> s.id).doesNotContain(created.id);
  }

  @Test
  void vendorProductLifecycleUpdatesCatalogAndChatbotData() throws Exception {
    var vendor = account("vendor");
    var own = shop("vendor");
    var category = sample(own).category;
    String sku = "KHUONG-TEST-LIFECYCLE";
    mvc.perform(post("/seller/products").with(user(vendor.email).roles("VENDOR")).with(csrf())
            .param("shopId", own.id.toString()).param("categoryId", category.id.toString())
            .param("name", "Chuot gaming kiem thu").param("brand", "KhuongTest")
            .param("description", "Chuot danh cho kiem thu tich hop").param("specs", "USB 1600 DPI")
            .param("sku", sku).param("price", "250000").param("stock", "8")
            .param("discountPercent", "10").param("active", "true"))
        .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/seller/products"));
    var p = products.findByShopIdAndSku(own.id, sku).orElseThrow();
    assertThat(search(sku)).extracting(item -> item.id).containsExactly(p.id);
    management.productWithSku(vendor.email, p.id, own.id, category.id, p.name, p.brand,
        p.description, p.specs, BigDecimal.valueOf(300000), 12, 20, true, null, sku);
    products.flush();
    assertThat(search(sku)).singleElement().satisfies(item -> {
      assertThat(item.stock).isEqualTo(12);
      assertThat(item.getSalePrice()).isEqualByComparingTo("240000");
    });
    // Verify the current database projection, not a response from the Ollama model.
    assertThat(products.chatbotCatalog().stream().filter(row -> row.getId().equals(p.id)).toList())
        .singleElement().satisfies(row -> {
          assertThat(row.getPrice()).isEqualByComparingTo("300000");
          assertThat(row.getDiscountPercent()).isEqualTo(20);
          assertThat(row.getStock()).isEqualTo(12);
        });
    mvc.perform(post("/seller/products/" + p.id + "/toggle")
            .with(user(vendor.email).roles("VENDOR")).with(csrf()))
        .andExpect(redirectedUrl("/seller/products"));
    assertThat(search(sku)).isEmpty();
    assertThat(products.chatbotCatalog()).noneMatch(row -> row.getId().equals(p.id));
    management.hideProduct(vendor.email, p.id);
    assertThat(search(sku)).extracting(item -> item.id).containsExactly(p.id);
  }

  @Test
  void vendorAndManagerCannotAccessForeignProductById() throws Exception {
    var foreign = sample(shop("vendor2"));
    boolean original = foreign.active;
    for (String role : java.util.List.of("VENDOR", "MANAGER")) {
      var actor = account(role.toLowerCase(java.util.Locale.ROOT));
      mvc.perform(get("/seller/products/edit").param("id", foreign.id.toString())
              .with(user(actor.email).roles(role)))
          .andExpect(status().isForbidden());
      mvc.perform(post("/seller/products/" + foreign.id + "/toggle")
              .with(user(actor.email).roles(role)).with(csrf()))
          .andExpect(status().isForbidden());
    }
    assertThat(products.findById(foreign.id).orElseThrow().active).isEqualTo(original);
  }

  @Test
  void managerAndVendorListsOnlyContainAssignedShop() throws Exception {
    var own = shop("vendor");
    var foreign = shop("vendor2");
    for (String role : java.util.List.of("VENDOR", "MANAGER")) {
      var actor = account(role.toLowerCase(java.util.Locale.ROOT));
      assertThat(views.scope(actor)).extracting(s -> s.id).containsExactly(own.id);
      assertThat(views.workProducts(actor)).isNotEmpty().allMatch(p -> p.shop.id.equals(own.id));
      assertThat(views.workOrders(actor, "")).allMatch(o -> o.shop.id.equals(own.id));
      mvc.perform(get("/seller/products").with(user(actor.email).roles(role)))
          .andExpect(status().isOk()).andExpect(view().name("work/products"));
    }
    assertThat(views.scope(account("admin"))).extracting(s -> s.id).contains(own.id, foreign.id);
  }

  @Test
  void managerCanChangeCommissionButCannotReassignOrDeactivateShop() {
    var actor = account("manager");
    var own = shop("vendor");
    var other = shop("vendor2");
    var originalManager = own.manager.id;
    boolean originalActive = own.active;
    management.configureShop(actor.email, own.id, new BigDecimal("12.50"),
        account("vendor2").id, !originalActive);
    shops.flush();
    assertThat(own.commission).isEqualByComparingTo("12.50");
    assertThat(own.manager.id).isEqualTo(originalManager);
    assertThat(own.active).isEqualTo(originalActive);
    assertThatThrownBy(() -> management.configureShop(actor.email, other.id,
        BigDecimal.TEN, null, true)).isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void managerCanLockCustomerButCannotPromoteOrManageUnrelatedAccounts() throws Exception {
    var actor = account("manager");
    var buyer = account("user");
    var unrelated = account("user2");
    int version = buyer.tokenVersion;
    assertThat(views.workUsers(actor, buyer.email)).extracting(u -> u.id).containsExactly(buyer.id);
    assertThat(views.workUsers(actor, unrelated.email)).isEmpty();
    assertThat(views.workUsers(actor, "")).allMatch(u -> u.role == Role.USER);
    mvc.perform(post("/manage/users/" + buyer.id).with(user(actor.email).roles("MANAGER")).with(csrf())
            .param("role", "ADMIN").param("locked", "true"))
        .andExpect(redirectedUrl("/manage/users"));
    assertThat(buyer.role).isEqualTo(Role.USER);
    assertThat(buyer.locked).isTrue();
    assertThat(buyer.tokenVersion).isEqualTo(version + 1);
    management.user(actor.email, buyer.id, Role.USER, false);
    assertThat(buyer.locked).isFalse();
    mvc.perform(post("/manage/users/" + unrelated.id)
            .with(user(actor.email).roles("MANAGER")).with(csrf())
            .param("role", "USER").param("locked", "true"))
        .andExpect(status().isForbidden());
    assertThat(unrelated.locked).isFalse();
  }

  @Test
  void managerCanManageCategoriesAndCarriersButVendorCannot() throws Exception {
    var actor = account("manager");
    var vendor = account("vendor");
    management.category(actor.email, null, "Khuong test category", true);
    management.carrier(actor.email, null, "Khuong test carrier", BigDecimal.valueOf(25000), true);
    assertThat(categories.findByActiveTrueOrderByNameAsc()).anyMatch(c -> c.name.equals("Khuong test category"));
    assertThat(carriers.findByActiveTrueOrderByFeeAsc()).anyMatch(c ->
        c.name.equals("Khuong test carrier") && c.fee.compareTo(BigDecimal.valueOf(25000)) == 0);
    mvc.perform(post("/manage/categories").with(user(vendor.email).roles("VENDOR")).with(csrf())
            .param("name", "Unauthorized category").param("active", "true"))
        .andExpect(status().isForbidden());
    mvc.perform(post("/manage/carriers").with(user(vendor.email).roles("VENDOR")).with(csrf())
            .param("name", "Unauthorized carrier").param("fee", "1000").param("active", "true"))
        .andExpect(status().isForbidden());
  }

  @Test
  void vendorCanCreateShopCouponButCannotUseGlobalScope() {
    var vendor = account("vendor");
    var own = shop("vendor");
    management.coupon(vendor.email, null, "KHUONG10", own.id, "PERCENT", 10,
        BigDecimal.ZERO, BigDecimal.valueOf(50000), 20, 7, true);
    var saved = coupons.findAll().stream().filter(c -> c.code.equals("KHUONG10")).findFirst().orElseThrow();
    assertThat(saved.shop.id).isEqualTo(own.id);
    assertThat(views.workCoupons(vendor)).extracting(c -> c.id).contains(saved.id);
    assertThat(views.workCoupons(account("vendor2"))).extracting(c -> c.id).doesNotContain(saved.id);
    assertThatThrownBy(() -> management.coupon(vendor.email, null, "KHUONGGLOBAL", null,
        "PERCENT", 10, BigDecimal.ZERO, BigDecimal.valueOf(50000), 20, 7, true))
        .isInstanceOf(AccessDeniedException.class);
  }
}
