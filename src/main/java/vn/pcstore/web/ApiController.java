package vn.pcstore.web;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import vn.pcstore.service.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {
  private final TokenService tokens;
  private final AccessService access;
  private final ViewService views;

  public record Login(String email, String password) {}

  @PostMapping("/token")
  public Map<String, Object> token(@RequestBody Login login) {
    return tokens.token(login.email(), login.password());
  }

  @GetMapping("/me")
  public Map<String, Object> me(Authentication auth) {
    var u = access.user(auth.getName());
    return Map.of("id", u.id, "email", u.email, "name", u.name, "role", u.role);
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> orders(Authentication auth) {
    return views.buyerOrders(access.user(auth.getName()), "").stream()
        .map(
            o ->
                Map.<String, Object>of(
                    "id",
                    o.id,
                    "status",
                    o.status,
                    "total",
                    o.total,
                    "paymentState",
                    o.paymentState))
        .toList();
  }

  @ExceptionHandler(BadCredentialsException.class)
  public ResponseEntity<Map<String, String>> invalid() {
    return ResponseEntity.status(401).body(Map.of("error", "Thông tin đăng nhập không đúng"));
  }
}
