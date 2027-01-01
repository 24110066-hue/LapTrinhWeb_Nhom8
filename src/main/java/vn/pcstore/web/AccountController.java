package vn.pcstore.web;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.pcstore.service.*;

@Controller
@RequiredArgsConstructor
public class AccountController {
  private final AccessService access;
  private final ViewService views;
  private final AccountService account;
  private final CartService carts;
  private final OrderService orders;
  private final ManagementService management;
  private final PaymentService payments;

  @GetMapping("/account")
  public String profile(Authentication a, Model m) {
    m.addAllAttributes(views.profile(access.user(a.getName())));
    return "account";
  }

  @PostMapping("/account/profile")
  public String profile(
      Authentication a,
      @RequestParam String name,
      @RequestParam String phone,
      RedirectAttributes ra) {
    account.profile(a.getName(), name, phone);
    ra.addFlashAttribute("success", "Đã lưu hồ sơ");
    return "redirect:/account";
  }

  @PostMapping("/account/addresses")
  public String address(
      Authentication a,
      @RequestParam(required = false) Long id,
      @RequestParam String recipient,
      @RequestParam String phone,
      @RequestParam String street,
      @RequestParam String city,
      @RequestParam(defaultValue = "false") boolean primaryAddress,
      RedirectAttributes ra) {
    account.address(a.getName(), id, recipient, phone, street, city, primaryAddress);
    ra.addFlashAttribute("success", "Đã lưu địa chỉ");
    return "redirect:/account";
  }

  @PostMapping("/account/addresses/{id}/delete")
  public String deleteAddress(Authentication a, @PathVariable Long id) {
    account.deleteAddress(a.getName(), id);
    return "redirect:/account";
  }

  @PostMapping("/account/favorites/{id}")
  public String favorite(Authentication a, @PathVariable Long id) {
    account.favorite(a.getName(), id);
    return "redirect:/products/" + id;
  }

  @GetMapping("/account/saved")
  public String saved(
      Authentication a, @RequestParam(defaultValue = "favorites") String kind, Model m) {
    m.addAttribute("products", views.saved(access.user(a.getName()), kind));
    m.addAttribute("kind", kind);
    return "saved";
  }

  @PostMapping("/account/reviews/{id}")
  public String review(
      Authentication a,
      @PathVariable Long id,
      @RequestParam int stars,
      @RequestParam String content,
      @RequestParam(required = false) MultipartFile media,
      RedirectAttributes ra) {
    account.review(a.getName(), id, stars, content, media);
    ra.addFlashAttribute("success", "Đã đăng đánh giá");
    return "redirect:/products/" + id;
  }

  @GetMapping("/buy/{id}")
  public String buyNow(Authentication a, @PathVariable Long id,
      @RequestParam(defaultValue = "1") int quantity, Model m, HttpSession session) {
    m.addAllAttributes(views.buyNow(access.user(a.getName()), id, quantity));
    // Reading this page never writes the cart, creates an order or reserves inventory.
    if (!id.equals(session.getAttribute("buyProductId"))
        || !Integer.valueOf(quantity).equals(session.getAttribute("buyQuantity"))) {
      session.setAttribute("buyCheckoutKey", UUID.randomUUID().toString());
      session.setAttribute("buyProductId", id);
      session.setAttribute("buyQuantity", quantity);
    }
    m.addAttribute("checkoutKey", session.getAttribute("buyCheckoutKey"));
    m.addAttribute("vnpayEnabled", payments.enabled());
    return "cart";
  }

  @PostMapping("/checkout/buy-now")
  public String buyNowCheckout(Authentication a, @RequestParam Long productId,
      @RequestParam int quantity, @RequestParam Long addressId, @RequestParam Long carrierId,
      @RequestParam String paymentMethod, @RequestParam(defaultValue = "") String coupon,
      @RequestParam String checkoutKey, HttpSession session, HttpServletRequest request, RedirectAttributes ra) {
    Rule.require(checkoutKey.equals(session.getAttribute("buyCheckoutKey"))
        && productId.equals(session.getAttribute("buyProductId"))
        && Integer.valueOf(quantity).equals(session.getAttribute("buyQuantity")),
        "Phiên mua ngay đã thay đổi. Hãy mở lại trang sản phẩm.");
    var result = orders.buyNow(a.getName(), productId, quantity, addressId, carrierId,
        paymentMethod, coupon, checkoutKey);
    if (canOpenGateway(result))
      return "redirect:" + payments.link(a.getName(), result.get(0).id, request.getRemoteAddr());
    ra.addFlashAttribute("success", "Đã đặt hàng. Bạn có thể theo dõi trạng thái trong Đơn mua của tôi.");
    return "redirect:/orders";
  }

  @GetMapping("/cart")
  public String cart(Authentication a, Model m, HttpSession session) {
    m.addAllAttributes(views.cart(access.user(a.getName())));
    if (session.getAttribute("checkoutKey") == null)
      session.setAttribute("checkoutKey", UUID.randomUUID().toString());
    m.addAttribute("checkoutKey", session.getAttribute("checkoutKey"));
    m.addAttribute("vnpayEnabled", payments.enabled());
    return "cart";
  }

  @PostMapping("/cart/add")
  public String add(
      Authentication a,
      @RequestParam Long productId,
      @RequestParam(defaultValue = "1") int quantity,
      HttpSession session,
      RedirectAttributes ra) {
    carts.add(a.getName(), productId, quantity);
    session.removeAttribute("checkoutKey");
    ra.addFlashAttribute("success", "Đã thêm vào giỏ hàng");
    return "redirect:/cart";
  }

  @PostMapping("/cart/{id}")
  public String quantity(
      Authentication a, @PathVariable Long id, @RequestParam int quantity, HttpSession session) {
    carts.update(a.getName(), id, quantity);
    session.removeAttribute("checkoutKey");
    return "redirect:/cart";
  }

  @PostMapping("/checkout")
  public String checkout(
      Authentication a,
      @RequestParam Long addressId,
      @RequestParam Long carrierId,
      @RequestParam String paymentMethod,
      @RequestParam(defaultValue = "") String coupon,
      @RequestParam String checkoutKey,
      HttpSession session,
      HttpServletRequest request,
      RedirectAttributes ra) {
    Rule.require(
        checkoutKey.equals(session.getAttribute("checkoutKey")),
        "Phiên checkout đã thay đổi. Hãy tải lại giỏ hàng.");
    var result =
        orders.checkout(a.getName(), addressId, carrierId, paymentMethod, coupon, checkoutKey);
    if (canOpenGateway(result))
      return "redirect:" + payments.link(a.getName(), result.get(0).id, request.getRemoteAddr());
    ra.addFlashAttribute(
        "success",
        "Đã tạo " + result.size() + " đơn hàng. Với đơn VNPAY, bấm Thanh toán VNPAY cho từng đơn.");
    return "redirect:/orders";
  }

  private boolean canOpenGateway(java.util.List<vn.pcstore.domain.PurchaseOrder> result) {
    if (result.size() != 1) return false;
    var order = result.get(0);
    return "VNPAY".equals(order.paymentMethod) && order.status == vn.pcstore.domain.OrderStatus.NEW
        && java.util.Set.of("PENDING", "FAILED").contains(order.paymentState);
  }

  @GetMapping("/account/shop")
  public String shop(Authentication a) {
    var u = access.user(a.getName());
    if (views.ownedShop(u) != null) return "redirect:/seller/shops";
    Rule.require(u.role == vn.pcstore.domain.Role.USER || u.role == vn.pcstore.domain.Role.VENDOR,
        "Chỉ User hoặc Vendor chưa có shop được đăng ký cửa hàng.");
    return "register-shop";
  }

  @PostMapping("/account/shop")
  public String shop(
      Authentication a,
      @RequestParam String name,
      @RequestParam String description,
      RedirectAttributes ra) {
    management.registerShop(a.getName(), name, description);
    ra.addFlashAttribute(
        "success", "Đã gửi đăng ký shop. Admin cần duyệt trước khi sản phẩm xuất hiện công khai.");
    return "redirect:/seller/products/edit";
  }
}
