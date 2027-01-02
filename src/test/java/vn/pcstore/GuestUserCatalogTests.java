package vn.pcstore;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.Product;
import vn.pcstore.repository.ProductRepository;
import vn.pcstore.service.CatalogService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class GuestUserCatalogTests {
  @Autowired CatalogService catalog;
  @Autowired ProductRepository products;
  @Autowired MockMvc mvc;

  Product fixture(String name, String sku, boolean active) {
    var reference = products.findAll().stream()
        .filter(p -> p.active && p.shop.active && p.category.active)
        .findFirst().orElseThrow();
    var p = new Product();
    p.shop = reference.shop;
    p.category = reference.category;
    p.name = name;
    p.brand = "KiemThuCatalog";
    p.sku = sku;
    p.price = BigDecimal.valueOf(250000);
    p.stock = 3;
    p.sold = 11;
    p.active = active;
    return products.saveAndFlush(p);
  }

  Page<Product> search(String keyword) {
    return catalog.search(keyword, null, null, null, null, "", "", 0, false);
  }

  @Test
  void guestCanSearchBySkuCaseInsensitiveAndDisplayCode() throws Exception {
    var p = fixture("Phu kien kiem thu", "KIEN-CATALOG-812", true);
    assertThat(search("kien-catalog-812").getContent())
        .extracting(v -> v.id).containsExactly(p.id);
    assertThat(search(p.getCode().toLowerCase(Locale.ROOT)).getContent())
        .extracting(v -> v.id).contains(p.id);
    mvc.perform(get("/products").param("q", p.sku))
        .andExpect(status().isOk())
        .andExpect(view().name("catalog"))
        .andExpect(content().string(org.hamcrest.Matchers.containsString(p.name)));
  }

  @Test
  void wildcardCharactersAreLiteralNotMatchAll() {
    var literal = fixture("KT 50% test", "KT-LITERAL%_451", true);
    var distractor = fixture("KT 500 test", "KT-LITERALXA451", true);
    assertThat(search("%_").getContent())
        .extracting(v -> v.id).contains(literal.id).doesNotContain(distractor.id);
    // '%' alone must not expose the entire catalog as an accidental wildcard.
    assertThat(search("%").getContent())
        .extracting(v -> v.id).contains(literal.id).doesNotContain(distractor.id);
    assertThat(search("KT-LITERALXA451").getContent())
        .extracting(v -> v.id).containsExactly(distractor.id);
  }

  @Test
  void hiddenProductDoesNotAppearBySkuOrDisplayCode() {
    var p = fixture("An kiem thu", "KIEN-HIDDEN-752", false);
    assertThat(search(p.sku).getContent()).isEmpty();
    assertThat(search(p.getCode()).getContent())
        .extracting(v -> v.id).doesNotContain(p.id);
  }

  @Test
  void longDisplayCodeIsHandledWithoutNumberOverflow() {
    assertThat(search("SP999999999999999999999999999999999").getContent()).isEmpty();
  }

  @Test
  void allFourTopListsStayLimitedAndHaveStableUniquePages() {
    for (String kind : List.of("new", "best", "rating", "favorites")) {
      var first = catalog.search(null, null, null, null, null, "", kind, 0, false);
      var second = catalog.search(null, null, null, null, null, "", kind, 1, false);
      var third = catalog.search(null, null, null, null, null, "", kind, 2, false);
      assertThat(first.getTotalElements()).isEqualTo(20);
      assertThat(first.getContent()).hasSize(8);
      assertThat(second.getContent()).hasSize(8);
      assertThat(third.getContent()).hasSize(4);
      Set<Long> ids = new HashSet<>();
      for (var page : List.of(first, second, third)) {
        for (var p : page.getContent()) assertThat(ids.add(p.id)).isTrue();
      }
      assertThat(ids).hasSize(20);
    }
  }
}
