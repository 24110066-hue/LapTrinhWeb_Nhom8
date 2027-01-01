package vn.pcstore.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import vn.pcstore.domain.*;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
  List<Favorite> findByOwnerIdOrderByIdDesc(Long id);

  Optional<Favorite> findByOwnerIdAndProductId(Long user, Long product);

  long countByProductId(Long id);
}
