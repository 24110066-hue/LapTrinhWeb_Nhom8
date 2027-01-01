package vn.pcstore.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import vn.pcstore.domain.*;

public interface AddressRepository extends JpaRepository<Address, Long> {
  List<Address> findByOwnerIdOrderByPrimaryAddressDescIdDesc(Long id);
}
