package vn.pcstore.service;

import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import vn.pcstore.config.AccountPrincipal;

@Service
@RequiredArgsConstructor
public class TokenService {
  private final UserDetailsService details;
  private final PasswordEncoder passwords;
  private final JwtEncoder encoder;

  public Map<String, Object> token(String email, String password) {
    AccountPrincipal u;
    try {
      u = (AccountPrincipal) details.loadUserByUsername(email);
    } catch (Exception e) {
      throw new BadCredentialsException("Thông tin đăng nhập không đúng");
    }
    if (!u.isEnabled()
        || !u.isAccountNonLocked()
        || password == null
        || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
        || !passwords.matches(password, u.getPassword()))
      throw new BadCredentialsException("Thông tin đăng nhập không đúng");
    var now = Instant.now();
    var claims =
        JwtClaimsSet.builder()
            .issuer("pcstore")
            .audience(List.of("pcstore-api"))
            .subject(u.getUsername())
            .issuedAt(now)
            .expiresAt(now.plusSeconds(900))
            .claim("ver", String.valueOf(u.tokenVersion))
            .build();
    String token =
        encoder
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();
    return Map.of("access_token", token, "token_type", "Bearer", "expires_in", 900);
  }
}
