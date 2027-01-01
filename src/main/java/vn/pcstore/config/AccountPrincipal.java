package vn.pcstore.config;

import org.springframework.security.core.userdetails.User;
import vn.pcstore.domain.UserAccount;

public class AccountPrincipal extends User {
  public final int tokenVersion;

  public AccountPrincipal(UserAccount u) {
    super(
        u.email,
        u.password,
        u.enabled,
        true,
        true,
        !u.locked,
        java.util.List.of(
            new org.springframework.security.core.authority.SimpleGrantedAuthority(
                "ROLE_" + u.role)));
    tokenVersion = u.tokenVersion;
  }
}
