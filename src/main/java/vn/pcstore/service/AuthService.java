package vn.pcstore.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
  private final UserAccountRepository users;
  private final OtpTokenRepository tokens;
  private final PasswordEncoder passwords;
  private final OtpMailService otpMail;

  @Value("${app.mail-mode}")
  String mailMode;

  @Value("${app.demo}")
  boolean demo;

  private final SecureRandom random = new SecureRandom();

  public void validatePassword(String raw) {
    Rule.require(
        raw != null
            && raw.length() >= 8
            && raw.length() <= 64
            && raw.matches(".*[A-Z].*")
            && raw.matches(".*[a-z].*")
            && raw.matches(".*[0-9].*"),
        "Mật khẩu cần 8–64 ký tự, có chữ hoa, chữ thường và số.");
    Rule.require(
        raw.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72,
        "Mật khẩu tối đa 72 byte UTF-8.");
  }

  public String normalize(String email) {
    String e = Rule.text(email, 5, 180, "Email").toLowerCase(Locale.ROOT);
    Rule.require(e.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"), "Email không hợp lệ");
    return e;
  }

  @Transactional
  public void register(String email, String name, String password) {
    email = normalize(email);
    validatePassword(password);
    Rule.require(
        users.findByEmailIgnoreCase(email).isEmpty(),
        "Email đã được đăng ký. Hãy đăng nhập hoặc gửi lại OTP.");
    var u = new UserAccount();
    u.email = email;
    u.name = Rule.text(name, 2, 100, "Họ tên");
    u.password = passwords.encode(password);
    users.save(u);
    issue(u, "ACTIVATE");
  }

  @Transactional
  public void request(String email, String purpose) {
    Rule.require(
        purpose.equals("ACTIVATE") || purpose.equals("RESET"), "Mục đích OTP không hợp lệ");
    var found = users.findByEmailIgnoreCase(normalize(email));
    if (found.isEmpty()) return;
    var u = users.lock(found.get().id).orElseThrow();
    if (u.locked
        || purpose.equals("ACTIVATE") && u.enabled
        || purpose.equals("RESET") && !u.enabled) return;
    issue(u, purpose);
  }

  private void issue(UserAccount u, String purpose) {
    var t = tokens.findByOwnerIdAndPurpose(u.id, purpose).orElseGet(OtpToken::new);
    var now = Instant.now();
    Rule.require(
        t.sentAt == null || t.sentAt.plusSeconds(60).isBefore(now),
        "Vui lòng đợi 60 giây trước khi gửi lại OTP.");
    String code = String.format("%06d", random.nextInt(1000000));
    t.owner = u;
    t.purpose = purpose;
    t.codeHash = passwords.encode(code);
    t.expiresAt = now.plusSeconds(600);
    t.sentAt = now;
    t.attempts = 0;
    t.consumed = false;
    tokens.save(t);
    if ("console".equals(mailMode)) {
      Rule.require(demo, "Chế độ console chỉ dùng với profile demo.");
      log.warn("DEMO OTP {} {} = {} (10 minutes)", u.email, purpose, code);
    } else {
      otpMail.send(u.email, purpose, code);
    }
  }

  @Transactional(noRollbackFor = IllegalArgumentException.class)
  public void verify(String email, String purpose, String code, String newPassword) {
    Rule.require(
        purpose.equals("ACTIVATE") || purpose.equals("RESET"), "Mục đích OTP không hợp lệ");
    if (purpose.equals("RESET")) validatePassword(newPassword);
    var found = users.findByEmailIgnoreCase(normalize(email));
    Rule.require(found.isPresent(), "OTP không hợp lệ hoặc hết hạn");
    var u = users.lock(found.get().id).orElseThrow();
    var t =
        tokens
            .findByOwnerIdAndPurpose(u.id, purpose)
            .orElseThrow(() -> new IllegalArgumentException("OTP không hợp lệ hoặc hết hạn"));
    Rule.require(
        !u.locked && !t.consumed && t.expiresAt.isAfter(Instant.now()) && t.attempts < 5,
        "OTP không hợp lệ, hết hạn hoặc đã thử quá 5 lần");
    t.attempts++;
    tokens.saveAndFlush(t);
    Rule.require(
        code != null && code.matches("[0-9]{6}") && passwords.matches(code, t.codeHash),
        "OTP không đúng");
    t.consumed = true;
    if (purpose.equals("ACTIVATE")) u.enabled = true;
    else {
      u.password = passwords.encode(newPassword);
      u.tokenVersion++;
    }
    users.save(u);
  }
}
