package vn.pcstore.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.repository.ProductRepository;

/** Add stable SKU values without reseeding, renaming or resetting existing inventory/images. */
@Component
@Order(4)
@RequiredArgsConstructor
public class CatalogUpgrade implements CommandLineRunner {
  private final ProductRepository products;
  @Transactional
  public void run(String... args) {
    for (var p : products.findAll()) {
      if (p.sku == null || p.sku.isBlank()) {
        String candidate = "LEGACY-" + p.id;
        while (products.findByShopIdAndSku(p.shop.id, candidate).isPresent()) candidate += "X";
        p.sku = candidate;
        products.save(p);
      }
    }
  }
}
