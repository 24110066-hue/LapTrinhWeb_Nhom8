package vn.pcstore;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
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
class BuyNowTests {
  @Autowired MockMvc mvc;
  @Autowired ProductRepository products;
  @Autowired UserAccountRepository users;
  @Autowired ShopRepository shops;
  @Autowired CartLineRepository carts;
  @Autowired PurchaseOrderRepository orders;
  @Autowired AddressRepository addresses;
  @Autowired CarrierRepository carriers;
  @Autowired CatalogService catalog;
  @Autowired CartService cart;
  @Autowired OrderService service;

  UserAccount buyer() { return users.findByEmailIgnoreCase("user@pcstore.vn").orElseThrow(); }
  Product product() { return products.findAll().get(0); }
  Long address() { return addresses.findByOwnerIdOrderByPrimaryAddressDescIdDesc(buyer().id).get(0).id; }
  Long carrier() { return carriers.findAll().get(0).id; }

  @Test
  void guestSeesCodeStockAndBranchesThenLoginReturnsToBuyWithQuantity() throws Exception {
    var p = product();
    mvc.perform(get("/products/" + p.id)).andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString(p.getCode())))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Chi nhánh còn hàng")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Mua ngay")));
    long before = carts.count();
    var denied = mvc.perform(get("/buy/" + p.id).queryParam("quantity", "2"))
        .andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"))
        .andReturn();
    var session = (MockHttpSession) denied.getRequest().getSession(false);
    var logged = mvc.perform(post("/login").session(session).with(csrf())
        .param("email", buyer().email).param("password", "Demo@12345"))
        .andExpect(status().is3xxRedirection()).andReturn();
    String next = logged.getResponse().getRedirectedUrl();
    assertThat(next).contains("/buy/" + p.id).contains("quantity=2");
    mvc.perform(get(next).session(session)).andExpect(status().isOk())
        .andExpect(model().attribute("buyNow", true)).andExpect(model().attribute("buyQuantity", 2))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("/checkout/buy-now")));
    assertThat(carts.count()).isEqualTo(before);
  }

  @Test
  void directCheckoutBuysOnlySelectedQuantityKeepsWholeCartAndIsIdempotent() {
    var p = product();
    var other = products.findAll().get(1);
    cart.add(buyer().email, other.id, 1);
    cart.add(buyer().email, p.id, 3);
    int stock = p.stock;
    long count = orders.count();
    String key = UUID.randomUUID().toString();
    var result = service.buyNow(buyer().email, p.id, 2, address(), carrier(), "COD", "", key);
    assertThat(result).hasSize(1);
    assertThat(result.get(0).lines).hasSize(1);
    assertThat(result.get(0).lines.get(0).quantity).isEqualTo(2);
    assertThat(result.get(0).lines.get(0).product.id).isEqualTo(p.id);
    assertThat(products.findById(p.id).orElseThrow().stock).isEqualTo(stock - 2);
    assertThat(carts.findByOwnerIdAndProductId(buyer().id, p.id).orElseThrow().quantity).isEqualTo(3);
    assertThat(carts.findByOwnerIdAndProductId(buyer().id, other.id).orElseThrow().quantity).isEqualTo(1);
    service.buyNow(buyer().email, p.id, 2, address(), carrier(), "COD", "", key);
    assertThat(orders.count()).isEqualTo(count + 1);
    assertThat(p.stock).isEqualTo(stock - 2);
  }

  @Test
  void branchAvailabilityUsesActualStockAndDoesNotInventOtherBranches() throws Exception {
    var p = product();
    var alternative = new Product();
    alternative.shop = shops.findAll().stream().filter(s -> !s.id.equals(p.shop.id)).findFirst().orElseThrow();
    alternative.sku = p.sku;
    alternative.category = p.category;
    alternative.name = p.name;
    alternative.brand = p.brand;
    alternative.price = p.price;
    alternative.stock = 4;
    products.saveAndFlush(alternative);
    p.stock = 0;
    products.saveAndFlush(p);
    assertThat(catalog.stockedBranches(p)).extracting(v -> v.id).contains(alternative.id).doesNotContain(p.id);
    mvc.perform(get("/products/" + p.id)).andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Hết hàng")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Còn 4")));
    alternative.active = false;
    products.saveAndFlush(alternative);
    assertThat(catalog.stockedBranches(p)).isEmpty();
  }

  @Test
  void stockIsRecheckedWhenSubmittingEvenIfPreviouslyAvailable() {
    var p = product();
    p.stock = 0;
    products.saveAndFlush(p);
    assertThatThrownBy(() -> service.buyNow(buyer().email, p.id, 1, address(), carrier(),
        "COD", "", UUID.randomUUID().toString())).isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("tồn kho");
  }

  @Test
  void checkoutRejectsTamperedSelectionAndRequiresCsrf() throws Exception {
    var p = product();
    var page = mvc.perform(get("/buy/" + p.id).with(user(buyer().email)).param("quantity", "1"))
        .andExpect(status().isOk()).andReturn();
    var session = (MockHttpSession) page.getRequest().getSession(false);
    mvc.perform(post("/checkout/buy-now").session(session).with(user(buyer().email)))
        .andExpect(status().isForbidden());
    mvc.perform(post("/checkout/buy-now").session(session).with(user(buyer().email)).with(csrf())
        .param("productId", p.id.toString()).param("quantity", "2")
        .param("addressId", address().toString()).param("carrierId", carrier().toString())
        .param("paymentMethod", "COD").param("checkoutKey", session.getAttribute("buyCheckoutKey").toString()))
        .andExpect(status().isBadRequest());
    long before = orders.count();
    for (int attempt = 0; attempt < 2; attempt++) {
      mvc.perform(post("/checkout/buy-now").session(session).with(user(buyer().email)).with(csrf())
          .param("productId", p.id.toString()).param("quantity", "1")
          .param("addressId", address().toString()).param("carrierId", carrier().toString())
          .param("paymentMethod", "COD").param("checkoutKey", session.getAttribute("buyCheckoutKey").toString()))
          .andExpect(redirectedUrl("/orders"));
    }
    assertThat(orders.count()).isEqualTo(before + 1);
  }
}
