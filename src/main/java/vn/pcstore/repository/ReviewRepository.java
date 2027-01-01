package vn.pcstore.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import vn.pcstore.domain.*;

public interface ReviewRepository extends JpaRepository<Review, Long> {
  List<Review> findByProductIdOrderByIdDesc(Long id);

  boolean existsByOwnerIdAndProductId(Long owner, Long product);
}
