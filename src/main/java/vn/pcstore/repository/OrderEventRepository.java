package vn.pcstore.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import vn.pcstore.domain.*;

public interface OrderEventRepository extends JpaRepository<OrderEvent, Long> {
  List<OrderEvent> findByPurchaseOrderIdOrderByIdAsc(Long id);
}
