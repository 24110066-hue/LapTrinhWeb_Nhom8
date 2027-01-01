package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "pc_coupon")
@Getter
@Setter
@NoArgsConstructor
public class Coupon extends BaseEntity {
  @Column(nullable = false, unique = true, length = 30)
  public String code;

  @ManyToOne(fetch = FetchType.EAGER)
  public Shop shop;

  public String kind = "PERCENT";
  public int percent = 10;

  @Column(precision = 15, scale = 0)
  public BigDecimal maxDiscount = new BigDecimal("100000");

  @Column(precision = 15, scale = 0)
  public BigDecimal minOrder = BigDecimal.ZERO;

  public Instant startsAt = Instant.now();
  public Instant endsAt = Instant.now().plusSeconds(2592000);
  public int usageLimit = 100;
  public int used = 0;
  public boolean active = true;
}
