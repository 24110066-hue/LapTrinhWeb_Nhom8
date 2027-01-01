package vn.pcstore.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import vn.pcstore.domain.*;

public interface CartLineRepository extends JpaRepository<CartLine, Long> {
  List<CartLine> findByOwnerIdOrderByIdAsc(Long id);

  Optional<CartLine> findByOwnerIdAndProductId(Long user, Long product);

  void deleteByOwnerId(Long id);
}
