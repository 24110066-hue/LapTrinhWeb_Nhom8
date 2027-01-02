package vn.pcstore.config;

import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;

/** Explicit demo profile only; never inserts catalog fixtures into the MySQL profile. */
@Component
@Profile("demo & !vscode-mysql & !mysql & !postgres & !test")
@Order(5)
@RequiredArgsConstructor
public class BuildDemoData implements CommandLineRunner {
  private final ProductRepository products;
  private final CategoryRepository categories;
  private final ShopRepository shops;

  private record Item(String category, String sku, String name, String specs, long price, String image) {}

  @Transactional
  public void run(String... args) {
    var shop = shops.findByActiveTrue().stream()
        .filter(s -> "vendor@pcstore.vn".equalsIgnoreCase(s.owner.email)).findFirst().orElse(null);
    if (shop == null) return;
    var items = List.of(
        new Item("CPU","BUILD-DEMO-CPU","CPU mẫu AM4", "Socket: AM4\nThông số minh họa",2200000,"ry55600.jpg"),
        new Item("Mainboard","BUILD-DEMO-BOARD","Mainboard mẫu AM4 DDR4","Socket: AM4\nRAM: DDR4",1600000,"gigabyteb550m.jpg"),
        new Item("RAM","BUILD-DEMO-RAM","RAM mẫu DDR4 16GB","RAM: DDR4",900000,"gskill_ripjaws16gb.jpg"),
        new Item("SSD","BUILD-DEMO-SSD","SSD mẫu 1TB","Dung lượng: 1TB",1000000,"samsung980.jpg"),
        new Item("Card đồ họa","BUILD-DEMO-GPU","Card đồ họa mẫu","VRAM: 8GB",3500000,"rtx4060.jpg"),
        new Item("Nguồn máy tính","BUILD-DEMO-PSU","Nguồn máy tính mẫu 650W","Công suất mẫu: 650W",1100000,"pc.jpg"),
        new Item("Case","BUILD-DEMO-CASE","Vỏ case mẫu mATX","Kích cỡ mẫu: mATX",700000,"pc.jpg"));
    for (var item : items) {
      if (products.findByShopIdAndSku(shop.id,item.sku()).isPresent()) continue;
      var category = categories.findAll().stream().filter(c -> c.name.equals(item.category())).findFirst().orElseGet(() -> {
        var c = new Category(); c.name = item.category(); return categories.save(c);
      });
      var p = new Product();p.shop=shop;p.category=category;p.sku=item.sku();p.name=item.name();
      p.brand="PCStore Demo";p.description="Dữ liệu minh họa cho chức năng Build PC, không đại diện thông số hoặc giá sản phẩm thật.";
      p.specs=item.specs();p.price=BigDecimal.valueOf(item.price());p.stock=10;
      p.image="/assets/products/"+item.image();products.save(p);
    }
  }
}
