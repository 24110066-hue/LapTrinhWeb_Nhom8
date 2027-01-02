package vn.pcstore.repository;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import java.math.BigDecimal;
import org.springframework.data.repository.query.Param;
import vn.pcstore.domain.*;

public interface ProductRepository
    extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select p from Product p where p.id=:id")
  Optional<Product> lock(@Param("id") Long id);

  List<Product> findByShopIdOrderByIdDesc(Long id);

  @Query("select p from Product p where p.sku=:sku and p.active=true"
      + " and p.shop.active=true and p.category.active=true and p.stock>0 order by p.shop.name, p.id")
  List<Product> stockedBranches(@Param("sku") String sku);

  // Scalar projection: only public catalog facts, never user/order data or media blobs.
  interface ChatCatalogRow {
    Long getId();
    String getName();
    String getBrand();
    String getSku();
    String getCategoryName();
    String getShopName();
    BigDecimal getPrice();
    int getDiscountPercent();
    int getStock();
    long getSold();
    double getRating();
  }

  @Query("select p.id as id, p.name as name, p.brand as brand, p.sku as sku,"
      + " c.name as categoryName, s.name as shopName, p.price as price,"
      + " p.discountPercent as discountPercent, p.stock as stock, p.sold as sold, p.rating as rating"
      + " from Product p join p.category c join p.shop s"
      + " where p.active=true and c.active=true and s.active=true")
  List<ChatCatalogRow> chatbotCatalog();

  @Query("select p from Product p where p.active=true and p.shop.active=true and p.category.active=true order by p.id")
  List<Product> publicProducts();

  @Query("select p from Product p where p.active=true and p.shop.active=true and p.category.active=true and p.category.id=:category order by p.name, p.id")
  List<Product> publicProductsInCategory(@Param("category") Long category);

  List<Product> findBySku(String sku);
  Optional<Product> findByShopIdAndSku(Long shopId, String sku);
}
