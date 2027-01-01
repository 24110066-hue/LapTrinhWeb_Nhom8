package vn.pcstore.repository;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import vn.pcstore.domain.*;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
  List<PurchaseOrder> findByBuyerIdOrderByIdDesc(Long id);

  List<PurchaseOrder> findByShopIdOrderByIdDesc(Long id);

  List<PurchaseOrder> findByShipperIdOrderByIdDesc(Long id);

  List<PurchaseOrder> findByBuyerIdAndCheckoutKeyStartingWith(Long id, String prefix);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select o from PurchaseOrder o where o.id=:id")
  Optional<PurchaseOrder> lock(@Param("id") Long id);

  @Query(
      "select count(l) from OrderLine l where l.purchaseOrder.buyer.id=:buyer and"
          + " l.product.id=:product and"
          + " l.purchaseOrder.status=vn.pcstore.domain.OrderStatus.DELIVERED"
          + " and l.purchaseOrder.receivedAt is not null")
  long purchased(@Param("buyer") Long buyer, @Param("product") Long product);
}
