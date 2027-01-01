package vn.pcstore.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OtpMailService {
  private final JavaMailSender mail;
  @Value("${spring.mail.properties.mail.smtp.auth:false}") boolean auth;
  @Value("${spring.mail.username:}") String username;
  @Value("${spring.mail.password:}") String password;
  @Value("${app.mail-from:}") String from;

  public static class DeliveryException extends RuntimeException {
    public DeliveryException(String message) { super(message); }
  }

  public void send(String recipient, String purpose, String code) {
    if (auth && (username.isBlank() || password.isBlank())) {
      throw new DeliveryException("Chưa cấu hình email gửi OTP. Điền MAIL_USERNAME và MAIL_PASSWORD trong pcstore-local.properties rồi khởi động lại ứng dụng.");
    }
    String sender = from.isBlank() || from.endsWith("@pcstore.local") ? username : from;
    if (sender.isBlank()) {
      throw new DeliveryException("Chưa cấu hình MAIL_FROM cho email gửi OTP.");
    }
    boolean reset = purpose.equals("RESET");
    var message = new SimpleMailMessage();
    message.setFrom(sender);
    message.setTo(recipient);
    message.setSubject(reset ? "PCStore - OTP đặt lại mật khẩu" : "PCStore - OTP kích hoạt tài khoản");
    message.setText("Xin chào,\n\nMã OTP " + (reset ? "đặt lại mật khẩu" : "kích hoạt tài khoản")
        + " của bạn là: " + code
        + "\nMã có hiệu lực 10 phút, dùng một lần. Không chia sẻ mã này."
        + "\n\nNếu bạn không yêu cầu, hãy bỏ qua thư này.\nPCStore");
    try {
      mail.send(message);
    } catch (MailException ex) {
      throw new DeliveryException("Gửi OTP chưa thành công. Kiểm tra email gửi, mật khẩu ứng dụng và kết nối SMTP trong pcstore-local.properties. Với Gmail, dùng mật khẩu ứng dụng sau khi bật xác minh 2 bước.");
    }
  }
}
