package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(
    name = "pc_review",
    uniqueConstraints = @UniqueConstraint(columnNames = {"owner_id", "product_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Review extends BaseEntity {
  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public UserAccount owner;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public Product product;

  public int stars;

  @Column(length = 3000)
  public String content;

  public String media = "";
  public String mediaType = "";
  public Instant createdAt = Instant.now();
}
