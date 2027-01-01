package vn.pcstore.web;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.pcstore.service.AuthService;

@Controller
@RequiredArgsConstructor
public class AuthController {
  private final AuthService auth;

  @GetMapping("/login")
  public String login() {
    return "auth/login";
  }

  @GetMapping("/auth/register")
  public String register() {
    return "auth/register";
  }

  @GetMapping("/auth/otp")
  public String otp() {
    return "auth/otp";
  }

  @GetMapping("/auth/forgot")
  public String forgot() {
    return "auth/forgot";
  }

  @PostMapping("/auth/register")
  public String register(
      @RequestParam String email,
      @RequestParam String name,
      @RequestParam String password,
      RedirectAttributes ra) {
    auth.register(email, name, password);
    ra.addAttribute("email", email);
    ra.addAttribute("purpose", "ACTIVATE");
    ra.addFlashAttribute(
        "success", "Đã gửi OTP kích hoạt. Kiểm tra hộp thư đến hoặc thư rác của bạn.");
    return "redirect:/auth/otp";
  }

  @PostMapping("/auth/request")
  public String request(
      @RequestParam String email, @RequestParam String purpose, RedirectAttributes ra) {
    auth.request(email, purpose);
    ra.addAttribute("email", email);
    ra.addAttribute("purpose", purpose);
    ra.addFlashAttribute(
        "success", "Nếu tài khoản phù hợp, OTP đã được gửi. Mã có hiệu lực 10 phút.");
    return "redirect:/auth/otp";
  }

  @PostMapping("/auth/verify")
  public String verify(
      @RequestParam String email,
      @RequestParam String purpose,
      @RequestParam String code,
      @RequestParam(defaultValue = "") String password,
      RedirectAttributes ra) {
    auth.verify(email, purpose, code, password);
    ra.addFlashAttribute("success", "Xác nhận thành công. Bạn có thể đăng nhập.");
    return "redirect:/login";
  }
}
