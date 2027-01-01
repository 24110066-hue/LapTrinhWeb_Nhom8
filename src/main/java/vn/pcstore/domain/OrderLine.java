package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "pc_order_line")
@Getter
@Setter
@NoArgsConstructor
public class OrderLine extends BaseEntity {
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  public PurchaseOrder purchaseOrder;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public Product product;

  public String productName;

  @Column(precision = 15, scale = 0)
  public BigDecimal unitPrice;

  public int quantity;

  public BigDecimal getTotal() {
    return unitPrice.multiply(BigDecimal.valueOf(quantity));
  }
}
