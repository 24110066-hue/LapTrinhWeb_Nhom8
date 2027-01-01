package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(
    name = "pc_favorite",
    uniqueConstraints = @UniqueConstraint(columnNames = {"owner_id", "product_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Favorite extends BaseEntity {
  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public UserAccount owner;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public Product product;
}
