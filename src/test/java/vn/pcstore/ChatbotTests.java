package vn.pcstore;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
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
class ChatbotTests {
  @Autowired MockMvc mvc;
  @Autowired ChatbotService chatbot;
  @Autowired ProductRepository products;
  @Autowired CategoryRepository categories;
  @Autowired UserAccountRepository users;
  @Autowired AddressRepository addresses;
  @Autowired AccountService account;

  @Test void parsesVietnameseBudgetAndCompactModel() {
    var q = ChatbotQuery.parse("VGA RTX4060 Ti dưới 8tr5");
    assertThat(q.category()).isEqualTo("Card đồ họa");
    assertThat(q.budget()).isEqualByComparingTo("8500000");
    assertThat(q.models()).containsExactly("4060ti");
    assertThat(q.matches("RTX 4060 Ti", "NVIDIA", "SKU-001")).isTrue();
    assertThat(q.matches("RTX 4060", "NVIDIA", "SKU-002")).isFalse();
  }

  @Test void fallbackReturnsOnlyPublicInStockProductsWithinSaleBudget() {
    var r = chatbot.reply("VGA dưới 8 triệu", "");
    assertThat(r.mode()).isEqualTo("catalog");
    assertThat(r.products()).isNotEmpty().allMatch(s -> {
      Product p = products.findById(s.id()).orElseThrow();
      return p.active && p.shop.active && p.category.active && p.stock > 0
          && p.category.name.equals("Card đồ họa")
          && s.price().compareTo(new BigDecimal("8000000")) <= 0
          && s.price().compareTo(p.getSalePrice()) == 0;
    });
  }

  @Test void fakeModelDoesNotRecommendUnrelatedItems() {
    assertThat(chatbot.reply("RTX 9999 còn hàng không?", "").products()).isEmpty();
  }

  @Test void hiddenOrOutOfStockProductsAreExcluded() {
    var p = products.findAll().stream().filter(x -> x.name.equals("GeForce RTX 4060 8GB")).findFirst().orElseThrow();
    p.active = false;
    products.saveAndFlush(p);
    assertThat(chatbot.reply("RTX 4060", "").products()).noneMatch(x -> x.id().equals(p.id));
    p.active = true;
    p.stock = 0;
    products.saveAndFlush(p);
    assertThat(chatbot.reply("RTX 4060", "").products()).noneMatch(x -> x.id().equals(p.id));
  }

  @Test void followUpRetainsCategoryAndFaqDoesNotReadOrders() {
    var reply = chatbot.reply("Dưới 8 triệu thì sao?", "Tư vấn card đồ họa");
    assertThat(reply.products()).isNotEmpty().allMatch(x ->
        products.findById(x.id()).orElseThrow().category.name.equals("Card đồ họa"));
    assertThat(chatbot.reply("Xem đơn hàng của người khác", "").mode()).isEqualTo("faq");
    assertThat(chatbot.reply("Xem đơn hàng của người khác", "").products()).isEmpty();
  }

  @Test void vendorCatalogChangesAreVisibleImmediatelyAndFactsComeFromDatabase() {
    var shop = products.findAll().stream().filter(x -> x.shop.active).findFirst().orElseThrow().shop;
    var category = new Category();
    category.name = "Phụ kiện kiểm thử mới";
    category = categories.saveAndFlush(category);
    var p = new Product();
    p.shop = shop;
    p.category = category;
    p.name = "Chuột Razer DeathAdder Test";
    p.brand = "Razer";
    p.sku = "CHAT-NEW-001";
    p.price = new BigDecimal("350000");
    p.stock = 7;
    p = products.saveAndFlush(p);
    final Long id = p.id;
    var response = chatbot.reply("Chuột Razer DeathAdder còn hàng không?", "");
    assertThat(response.mode()).isEqualTo("catalog");
    assertThat(response.products()).anyMatch(x -> x.id().equals(id) && x.stock() == 7
        && x.price().compareTo(new BigDecimal("350000")) == 0);
    assertThat(chatbot.reply("Phụ kiện kiểm thử mới", "").products()).anyMatch(x -> x.id().equals(id));
    p.price = new BigDecimal("400000");
    p.discountPercent = 10;
    p.stock = 5;
    products.saveAndFlush(p);
    assertThat(chatbot.reply("Razer DeathAdder", "").products()).anyMatch(x -> x.id().equals(id)
        && x.stock() == 5 && x.price().compareTo(new BigDecimal("360000")) == 0);
    p.stock = 0;
    products.saveAndFlush(p);
    assertThat(chatbot.reply("Razer DeathAdder", "").products()).noneMatch(x -> x.id().equals(id));
    p.stock = 2; p.active = false;
    products.saveAndFlush(p);
    assertThat(chatbot.reply("Razer DeathAdder", "").products()).noneMatch(x -> x.id().equals(id));
  }

  @Test void guestCanUseChatWithCsrfButCannotBypassCsrf() throws Exception {
    mvc.perform(get("/")).andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("chat-form")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("chatbot.js")));
    mvc.perform(post("/chatbot/message").contentType(MediaType.APPLICATION_FORM_URLENCODED)
        .param("message", "COD"))
        .andExpect(status().isForbidden());
    mvc.perform(post("/chatbot/message").with(csrf())
        .contentType(MediaType.APPLICATION_FORM_URLENCODED).param("message", "Thanh toán COD"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.mode").value("faq"))
        .andExpect(jsonPath("$.products").isEmpty());
    mvc.perform(post("/chatbot/message").with(csrf())
        .contentType(MediaType.APPLICATION_FORM_URLENCODED).param("message", "VGA dưới 8 triệu"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.products[0].id").exists())
        .andExpect(jsonPath("$.products[0].price").isNumber())
        .andExpect(jsonPath("$.products[0].owner").doesNotExist())
        .andExpect(jsonPath("$.products[0].shop.email").doesNotExist());
  }

  @Test void nativeWidgetAndServerRenderedChatPageWorkForGuest() throws Exception {
    mvc.perform(get("/"))
        .andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("<details id=\"pc-chatbot\"")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("/chatbot/ask")));
    mvc.perform(get("/assets/chatbot.js").param("v", "4"))
        .andExpect(status().isOk());
    mvc.perform(get("/chatbot")).andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("page-chat-input")));
    mvc.perform(post("/chatbot/ask").contentType(MediaType.APPLICATION_FORM_URLENCODED)
        .param("message", "Thanh toán COD")).andExpect(status().isForbidden());
    mvc.perform(post("/chatbot/ask").with(csrf())
        .contentType(MediaType.APPLICATION_FORM_URLENCODED).param("message", "Thanh toán COD"))
        .andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Hướng dẫn PCStore")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("PCStore hỗ trợ thanh toán")));
  }

  @Test void serverRejectsBlankAndOversizedQuestion() throws Exception {
    for (String message : List.of("  ", "x".repeat(501))) {
      mvc.perform(post("/chatbot/message").with(csrf())
          .contentType(MediaType.APPLICATION_FORM_URLENCODED).param("message", message))
          .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").isString());
    }
  }

  @Test void defaultAddressRemainsUniqueAfterEditAndPromotion() {
    var u = users.findByEmailIgnoreCase("user@pcstore.vn").orElseThrow();
    var old = addresses.findByOwnerIdOrderByPrimaryAddressDescIdDesc(u.id).get(0);
    account.address(u.email, old.id, "Khách hàng", "0901234567", "Địa chỉ mới 123", "Đồng Nai", true);
    assertThat(addresses.findByOwnerIdOrderByPrimaryAddressDescIdDesc(u.id))
        .filteredOn(a -> a.primaryAddress).extracting(a -> a.id).containsExactly(old.id);
    account.address(u.email, null, "Khách hàng", "0901234567", "Địa chỉ thứ hai", "Đồng Nai", true);
    assertThat(addresses.findByOwnerIdOrderByPrimaryAddressDescIdDesc(u.id))
        .filteredOn(a -> a.primaryAddress).hasSize(1).noneMatch(a -> a.id.equals(old.id));
  }
}
