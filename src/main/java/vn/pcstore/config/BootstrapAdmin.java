package vn.pcstore.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.*;
import vn.pcstore.repository.UserAccountRepository;
import vn.pcstore.service.AuthService;

/** Tạo Admin đầu tiên từ biến môi trường trên một database trống. */
@Component
@Order(2)
@RequiredArgsConstructor
public class BootstrapAdmin implements CommandLineRunner {
  private final UserAccountRepository users;
  private final PasswordEncoder passwords;
  private final AuthService auth;

  @Value("${app.seed:false}")
  boolean seed;

  @Value("${ADMIN_EMAIL:}")
  String email;

  @Value("${ADMIN_PASSWORD:}")
  String password;

  @Transactional
  public void run(String... args) {
    if (seed || users.count() > 0 || email.isBlank()) return;
    auth.validatePassword(password);
    var u = new UserAccount();
    u.email = auth.normalize(email);
    u.name = "Quản trị hệ thống";
    u.password = passwords.encode(password);
    u.role = Role.ADMIN;
    u.enabled = true;
    users.save(u);
  }
}
