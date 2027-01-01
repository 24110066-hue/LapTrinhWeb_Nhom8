package vn.pcstore.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import vn.pcstore.domain.*;

public interface CarrierRepository extends JpaRepository<Carrier, Long> {
  List<Carrier> findByActiveTrueOrderByFeeAsc();
}
