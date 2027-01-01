package vn.pcstore.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import vn.pcstore.domain.*;

public interface ShopRepository extends JpaRepository<Shop, Long> {
  Optional<Shop> findByOwnerId(Long id);

  List<Shop> findByActiveTrue();
}
