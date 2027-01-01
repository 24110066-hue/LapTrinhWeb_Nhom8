package vn.pcstore.web;

import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import vn.pcstore.service.*;

@lombok.extern.slf4j.Slf4j
@ControllerAdvice
@RequiredArgsConstructor
public class PageAdvice {
  private final AccessService access;
  private final ViewService views;
  private final PaymentService payments;

  @Value("${app.demo}")
  boolean demo;

  @ModelAttribute
  public void common(Model model, Authentication auth) {
    model.addAttribute("categories", views.categories());
    model.addAttribute("vnpayEnabled", payments.enabled());
    model.addAttribute("demo", demo);
    model.addAttribute("orderStatuses", vn.pcstore.domain.OrderStatus.values());
    if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken))
      model.addAttribute("currentUser", access.user(auth.getName()));
  }

  @ExceptionHandler({
    IllegalArgumentException.class,
    java.util.NoSuchElementException.class,
    org.springframework.dao.DataIntegrityViolationException.class,
    org.springframework.dao.OptimisticLockingFailureException.class,
    org.springframework.web.multipart.MaxUploadSizeExceededException.class
  })
  public String error(Exception e, Model model, HttpServletResponse res) {
    res.setStatus(400);
    String msg =
        e instanceof IllegalArgumentException
            ? e.getMessage()
            : e instanceof org.springframework.dao.DataIntegrityViolationException
                ? "Dữ liệu bị trùng hoặc đang được sử dụng."
                : e instanceof org.springframework.web.multipart.MaxUploadSizeExceededException
                    ? "Tệp vượt giới hạn 10MB."
                    : "Dữ liệu vừa thay đổi hoặc không còn tồn tại. Vui lòng tải lại trang.";
    model.addAttribute("message", msg);
    return "error";
  }

  @ExceptionHandler(OtpMailService.DeliveryException.class)
  public String mailError(OtpMailService.DeliveryException e, Model model, HttpServletResponse res) {
    res.setStatus(503);
    log.warn("OTP delivery failed: {}", e.getMessage());
    model.addAttribute("message", "Không thể gửi mã xác nhận lúc này. Vui lòng thử lại sau.");
    return "error";
  }

  @ExceptionHandler(AccessDeniedException.class)
  public String denied(AccessDeniedException e, Model model, HttpServletResponse res) {
    res.setStatus(403);
    model.addAttribute("message", e.getMessage());
    return "error";
  }
}
