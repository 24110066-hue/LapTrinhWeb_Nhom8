package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(
    name = "pc_otp_token",
    uniqueConstraints = @UniqueConstraint(columnNames = {"owner_id", "purpose"}))
@Getter
@Setter
@NoArgsConstructor
public class OtpToken extends BaseEntity {
  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public UserAccount owner;

  public String purpose;
  public String codeHash;
  public Instant expiresAt;
  public Instant sentAt;
  public int attempts;
  public boolean consumed = false;
}
