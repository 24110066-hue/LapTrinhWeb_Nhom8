package vn.pcstore.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import vn.pcstore.domain.*;

public interface ViewedRepository extends JpaRepository<Viewed, Long> {
  List<Viewed> findTop20ByOwnerIdOrderByViewedAtDesc(Long id);

  Optional<Viewed> findByOwnerIdAndProductId(Long user, Long product);
}
