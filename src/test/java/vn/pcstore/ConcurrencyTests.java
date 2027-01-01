package vn.pcstore;

import static org.assertj.core.api.Assertions.*;

import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;
import vn.pcstore.service.*;

@SpringBootTest(
    properties =
        "spring.datasource.url=jdbc:h2:mem:concurrent;MODE=MySQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000")
@ActiveProfiles("test")
@DirtiesContext
class ConcurrencyTests {
  @Autowired UserAccountRepository users;
  @Autowired ProductRepository products;
  @Autowired AddressRepository addresses;
  @Autowired CarrierRepository carriers;
  @Autowired AccountService accounts;
  @Autowired CartService carts;
  @Autowired OrderService orders;

  @Test
  void simultaneousBuyersCannotOversell() throws Exception {
    var p = products.findAll().get(35);
    p.stock = 1;
    products.saveAndFlush(p);
    var first = users.findByEmailIgnoreCase("user@pcstore.vn").orElseThrow();
    var second = users.findByEmailIgnoreCase("user2@pcstore.vn").orElseThrow();
    accounts.address(
        second.email,
        null,
        "Người mua thứ hai",
        "0901111111",
        "123 Đường thử nghiệm",
        "TP HCM",
        true);
    carts.add(first.email, p.id, 1);
    carts.add(second.email, p.id, 1);
    Long carrier = carriers.findAll().get(0).id;
    var ready = new CountDownLatch(2);
    var go = new CountDownLatch(1);
    var pool = Executors.newFixedThreadPool(2);
    try {
      List<Future<Boolean>> results = new ArrayList<>();
      for (var user : List.of(first, second)) {
        Long address = addresses.findByOwnerIdOrderByPrimaryAddressDescIdDesc(user.id).get(0).id;
        results.add(
            pool.submit(
                () -> {
                  ready.countDown();
                  go.await();
                  try {
                    orders.checkout(
                        user.email, address, carrier, "COD", "", UUID.randomUUID().toString());
                    return true;
                  } catch (IllegalArgumentException e) {
                    assertThat(e.getMessage()).contains("tồn kho");
                    return false;
                  }
                }));
      }
      assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
      go.countDown();
      int successes = 0;
      for (var f : results) if (f.get(15, TimeUnit.SECONDS)) successes++;
      assertThat(successes).isEqualTo(1);
      assertThat(products.findById(p.id).orElseThrow().stock).isZero();
    } finally {
      pool.shutdownNow();
    }
  }
}
