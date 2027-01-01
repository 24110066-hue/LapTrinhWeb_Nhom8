package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "pc_carrier")
@Getter
@Setter
@NoArgsConstructor
public class Carrier extends BaseEntity {
  @Column(nullable = false, unique = true)
  public String name;

  @Column(precision = 15, scale = 0)
  public BigDecimal fee;

  public boolean active = true;
}
