package vn.pcstore.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import vn.pcstore.domain.*;

public interface CategoryRepository extends JpaRepository<Category, Long> {
  List<Category> findByActiveTrueOrderByNameAsc();
}
