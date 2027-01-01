package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "pc_address")
@Getter
@Setter
@NoArgsConstructor
public class Address extends BaseEntity {
  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public UserAccount owner;

  public String recipient;
  public String phone;
  public String street;
  public String city;
  public boolean primaryAddress;

  public String getFull() {
    return recipient + " | " + phone + " | " + street + ", " + city;
  }
}
