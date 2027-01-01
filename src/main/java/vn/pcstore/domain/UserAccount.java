package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "pc_user_account")
@Getter
@Setter
@NoArgsConstructor
public class UserAccount extends BaseEntity {
  @Column(nullable = false, unique = true, length = 180)
  public String email;

  @Column(nullable = false)
  public String password;

  @Column(nullable = false, length = 100)
  public String name;

  public String phone = "";

  @Enumerated(EnumType.STRING)
  public Role role = Role.USER;

  public boolean enabled = false;
  public boolean locked = false;
  public int tokenVersion = 0;
}
