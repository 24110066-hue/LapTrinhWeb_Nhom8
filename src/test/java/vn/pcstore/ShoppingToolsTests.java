package vn.pcstore;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.Product;
import vn.pcstore.repository.*;
import vn.pcstore.service.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ShoppingToolsTests {
  @Autowired MockMvc mvc;
  @Autowired ShoppingToolsService tools;
  @Autowired ChatbotService chatbot;
  @Autowired ProductRepository products;
  @Autowired UserAccountRepository users;
  @Autowired CartLineRepository carts;
  @Autowired OrderService orders;
  @Autowired AddressRepository addresses;
  @Autowired CarrierRepository carriers;

  Product part(String category) {
    return products.publicProducts().stream().filter(p->p.category.name.equals(category)&&p.stock>0).findFirst().orElseThrow();
  }
  @Test void guestCanOpenBuilderAndCompareTemplates() throws Exception {
    mvc.perform(get("/build-pc").param("budget","20000000").param("recommend","true"))
        .andExpect(status().isOk()).andExpect(view().name("build-pc")).andExpect(content().string(containsString("Tổng cấu hình")));
    var p=part("CPU");
    mvc.perform(get("/compare").param("category",p.category.id.toString()).param("ids",p.id.toString()))
        .andExpect(status().isOk()).andExpect(view().name("compare")).andExpect(content().string(containsString(p.name)));
  }

  @Test void compareRejectsCrossCategoryAndHiddenProduct() throws Exception {
    var cpu=part("CPU");var ram=part("RAM");
    mvc.perform(get("/compare").param("ids",cpu.id.toString(),ram.id.toString())).andExpect(status().isBadRequest());
    cpu.active=false;products.saveAndFlush(cpu);
    assertThatThrownBy(()->tools.compare(cpu.category.id,List.of(cpu.id))).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void builderRequiresCsrfAndReusesDatabaseCart() throws Exception {
    var cpu=part("CPU");var ram=part("RAM");
    var buyer=users.findByEmailIgnoreCase("user2@pcstore.vn").orElseThrow();
    mvc.perform(post("/build-pc/cart").with(user(buyer.email).roles("USER"))
        .param("ids",cpu.id.toString(),ram.id.toString())).andExpect(status().isForbidden());
    mvc.perform(post("/build-pc/cart").with(user(buyer.email).roles("USER")).with(csrf())
        .param("ids",cpu.id.toString(),ram.id.toString())).andExpect(redirectedUrl("/cart"));
    assertThat(carts.findByOwnerIdAndProductId(buyer.id,cpu.id)).isPresent();
    assertThat(carts.findByOwnerIdAndProductId(buyer.id,ram.id)).isPresent();
  }

  @Test void buildChatUsesLiveCatalogAndReportsMissingGroups() {
    var reply=chatbot.reply("Build PC gaming 20 triệu","");
    assertThat(reply.mode()).isEqualTo("build");
    assertThat(reply.buildBudget()).isEqualByComparingTo("20000000");
    assertThat(reply.products()).isNotEmpty().allMatch(p->{
      var product=products.findById(p.id()).orElseThrow();
      return product.stock>0 && product.active && product.shop.active && product.category.active
          && product.getSalePrice().compareTo(p.price())==0;
    });
    assertThat(reply.products().stream().map(ChatbotService.Suggestion::price).reduce(BigDecimal.ZERO,BigDecimal::add))
        .isLessThanOrEqualTo(reply.buildBudget());
    assertThat(reply.answer()).contains("Còn thiếu");
    assertThat(chatbot.reply("15 triệu","Build PC gaming").mode()).isEqualTo("build");
    assertThat(chatbot.reply("Chuột dưới 3 triệu","Build PC gaming 20 triệu").mode()).isEqualTo("catalog");
  }

  @Test void invoiceIsPdfAndOtherBuyerCannotDownload() throws Exception {
    var buyer=users.findByEmailIgnoreCase("user@pcstore.vn").orElseThrow();
    var p=part("CPU");
    var address=addresses.findByOwnerIdOrderByPrimaryAddressDescIdDesc(buyer.id).get(0);
    var order=orders.buyNow(buyer.email,p.id,1,address.id,carriers.findAll().get(0).id,
        "COD","",UUID.randomUUID().toString()).get(0);
    byte[] data=mvc.perform(get("/orders/"+order.id+"/invoice.pdf").with(user(buyer.email).roles("USER")))
        .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"))
        .andExpect(header().string("Cache-Control",containsString("no-store"))).andReturn().getResponse().getContentAsByteArray();
    assertThat(new String(data,0,8,java.nio.charset.StandardCharsets.US_ASCII)).startsWith("%PDF-1.4");
    mvc.perform(get("/orders/"+order.id+"/invoice.pdf").with(user("user2@pcstore.vn").roles("USER")))
        .andExpect(status().isForbidden());
  }

  @Test void sellerDashboardRendersChartsAndInventoryAlerts() throws Exception {
    mvc.perform(get("/work").with(user("vendor@pcstore.vn").roles("VENDOR")))
        .andExpect(status().isOk()).andExpect(content().string(containsString("Cảnh báo tồn kho")))
        .andExpect(content().string(containsString("Top 5 sản phẩm bán chạy trong kỳ")));
    mvc.perform(get("/work").with(user("shipper@pcstore.vn").roles("SHIPPER")))
        .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.not(containsString("Cảnh báo tồn kho"))));
  }
}
