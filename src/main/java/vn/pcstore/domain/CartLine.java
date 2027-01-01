package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(
    name = "pc_cart_line",
    uniqueConstraints = @UniqueConstraint(columnNames = {"owner_id", "product_id"}))
@Getter
@Setter
@NoArgsConstructor
public class CartLine extends BaseEntity {
  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public UserAccount owner;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public Product product;

  public int quantity;

  public BigDecimal getTotal() {
    return product.getSalePrice().multiply(BigDecimal.valueOf(quantity));
  }
}
