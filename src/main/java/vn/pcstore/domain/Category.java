package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "pc_category")
@Getter
@Setter
@NoArgsConstructor
public class Category extends BaseEntity {
  @Column(nullable = false, unique = true, length = 100)
  public String name;

  public boolean active = true;
}
