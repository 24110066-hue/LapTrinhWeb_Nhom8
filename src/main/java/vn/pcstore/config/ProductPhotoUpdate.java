package vn.pcstore.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.repository.ProductRepository;

/** Upgrade only the bundled old illustration URLs, keeping shop-uploaded photos. */
@Component
@Order(3)
@RequiredArgsConstructor
public class ProductPhotoUpdate implements CommandLineRunner {
  private final ProductRepository products;
  @Transactional
  public void run(String... args) {
    var old = java.util.Set.of("pc", "cpu", "gpu", "ram", "ssd", "board");
    for (var p : products.findAll()) {
      for (String type : old) {
        if (("/assets/" + type + ".svg").equals(p.image)) {
          p.image = "/assets/products/" + type + ".jpg";
          break;
        }
      }
    }
  }
}
