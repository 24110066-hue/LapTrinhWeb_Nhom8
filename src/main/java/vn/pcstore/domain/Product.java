package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "pc_product", uniqueConstraints = @UniqueConstraint(columnNames = {"shop_id", "sku"}))
@Getter
@Setter
@NoArgsConstructor
public class Product extends BaseEntity {
  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public Shop shop;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public Category category;

  @Column(nullable = false, length = 180)
  public String name;

  @Column(length = 6000)
  public String description = "";

  @Column(length = 3000)
  public String specs = "";

  @Column(length = 40)
  public String sku;

  public String brand = "";
  public String image = "/assets/products/pc.jpg";

  @Column(precision = 15, scale = 0, nullable = false)
  public BigDecimal price;

  public int stock;
  public long sold;
  public double rating;
  public int favoriteCount;
  public int discountPercent;
  public boolean active = true;
  public Instant createdAt = Instant.now();

  /** Stable display code derived from the existing database ID. */
  public String getCode() { return id == null ? "" : String.format("SP%06d", id); }

  public BigDecimal getSalePrice() {
    return price
        .multiply(BigDecimal.valueOf(100 - discountPercent))
        .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
  }
}
