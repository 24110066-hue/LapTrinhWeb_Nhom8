package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "pc_order_event")
@Getter
@Setter
@NoArgsConstructor
public class OrderEvent extends BaseEntity {
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  public PurchaseOrder purchaseOrder;

  public String actor;
  public String note;

  @Enumerated(EnumType.STRING)
  public OrderStatus status;

  public Instant createdAt = Instant.now();
}
