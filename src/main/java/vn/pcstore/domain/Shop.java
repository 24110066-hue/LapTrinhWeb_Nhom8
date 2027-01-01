package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "pc_shop", uniqueConstraints = @UniqueConstraint(columnNames = {"owner_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Shop extends BaseEntity {
  @Column(nullable = false, length = 100)
  public String name;

  @Column(length = 3000)
  public String description = "";

  @Column(length = 300)
  public String address = "";
  @Column(length = 20)
  public String phone = "";
  public String banner = "";
  public boolean active = false;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public UserAccount owner;

  @ManyToOne(fetch = FetchType.EAGER)
  public UserAccount manager;

  @Column(precision = 5, scale = 2)
  public BigDecimal commission = new BigDecimal("5.00");
}
