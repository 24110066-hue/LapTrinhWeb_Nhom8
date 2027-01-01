package vn.pcstore.web;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.pcstore.domain.*;
import vn.pcstore.service.*;

@Controller
@RequiredArgsConstructor
public class OrderController {
  private final AccessService access;
  private final ViewService views;
  private final OrderService orders;
  private final PaymentService payments;
  private final AccountService account;

  @GetMapping("/orders")
  public String orders(Authentication a, @RequestParam(defaultValue = "") String status, Model m) {
    m.addAttribute("orders", views.buyerOrders(access.user(a.getName()), status));
    m.addAttribute("status", status);
    m.addAttribute("work", false);
    addOrderTabs(m, views.buyerOrders(access.user(a.getName()), ""));
    return "orders";
  }

  @GetMapping("/work/orders")
  public String work(Authentication a, @RequestParam(defaultValue = "") String status, Model m) {
    m.addAttribute("orders", views.workOrders(access.user(a.getName()), status));
    m.addAttribute("status", status);
    m.addAttribute("work", true);
    addOrderTabs(m, views.workOrders(access.user(a.getName()), ""));
    return "orders";
  }

  private void addOrderTabs(Model model, java.util.List<PurchaseOrder> list) {
    var counts = new java.util.LinkedHashMap<String, Long>();
    counts.put("", (long) list.size());
    for (var st : OrderStatus.values()) counts.put(st.name(), list.stream().filter(o -> o.status == st).count());
    model.addAttribute("orderCounts", counts);
  }

  @GetMapping("/orders/{id}")
  public String order(Authentication a, @PathVariable Long id, Model m) {
    var o = orders.read(a.getName(), id);
    var u = access.user(a.getName());
    m.addAttribute("order", o);
    m.addAttribute("history", views.history(id));
    m.addAttribute("manageShop", access.canShop(u, o.shop));
    m.addAttribute("buyer", o.buyer.id.equals(u.id));
    m.addAttribute(
        "assigned",
        u.role == Role.ADMIN
            || (u.role == Role.SHIPPER && o.shipper != null && o.shipper.id.equals(u.id)));
    var reviewable = new java.util.HashMap<Long, Boolean>();
    for (var line : o.lines) reviewable.put(line.product.id,
        o.buyer.id.equals(u.id) && o.receivedAt != null && views.canReview(u, line.product.id));
    m.addAttribute("reviewable", reviewable);
    m.addAttribute("shippers", views.shippers());
    return "order-detail";
  }

  @PostMapping("/orders/{id}/received")
  public String received(Authentication a, @PathVariable Long id, RedirectAttributes ra) {
    orders.confirmReceived(a.getName(), id);
    ra.addFlashAttribute("success", "Đã xác nhận nhận hàng. Bạn có thể đánh giá từng sản phẩm bên dưới.");
    return "redirect:/orders/" + id + "#reviews";
  }

  @PostMapping("/orders/{id}/reviews/{productId}")
  public String review(Authentication a, @PathVariable Long id, @PathVariable Long productId,
      @RequestParam int stars, @RequestParam String content,
      @RequestParam(required=false) org.springframework.web.multipart.MultipartFile media,
      RedirectAttributes ra) {
    var order = orders.read(a.getName(), id);
    Rule.require(order.buyer.email.equalsIgnoreCase(a.getName())
        && order.status == OrderStatus.DELIVERED && order.receivedAt != null,
        "Bạn cần xác nhận đã nhận đơn này trước khi đánh giá");
    Rule.require(order.lines.stream().anyMatch(l -> l.product.id.equals(productId)),
        "Sản phẩm không thuộc đơn hàng");
    account.review(a.getName(), productId, stars, content, media);
    ra.addFlashAttribute("success", "Đã đăng đánh giá sản phẩm");
    return "redirect:/orders/" + id + "#reviews";
  }

  @PostMapping("/orders/{id}/status")
  public String status(
      Authentication a,
      @PathVariable Long id,
      @RequestParam OrderStatus status,
      @RequestParam(defaultValue = "") String note,
      RedirectAttributes ra) {
    orders.transition(a.getName(), id, status, note);
    ra.addFlashAttribute("success", "Đã cập nhật trạng thái");
    return "redirect:/orders/" + id;
  }

  @PostMapping("/orders/{id}/assign")
  public String assign(Authentication a, @PathVariable Long id, @RequestParam Long shipperId) {
    orders.assign(a.getName(), id, shipperId);
    return "redirect:/orders/" + id;
  }

  @PostMapping("/orders/{id}/refund")
  public String refund(Authentication a, @PathVariable Long id, @RequestParam String reference) {
    orders.refund(a.getName(), id, reference);
    return "redirect:/orders/" + id;
  }

  @PostMapping("/orders/{id}/pay")
  public String pay(Authentication a, @PathVariable Long id, HttpServletRequest request) {
    return "redirect:" + payments.link(a.getName(), id, request.getRemoteAddr());
  }

  @GetMapping("/payments/vnpay/return")
  public String returned(@RequestParam java.util.Map<String, String> params, Model m) {
    String message;
    if (!payments.signatureValid(params))
      message = "Không xác minh được kết quả thanh toán. Hãy mở đơn để kiểm tra trạng thái.";
    else if ("00".equals(params.get("vnp_ResponseCode")) && "00".equals(params.get("vnp_TransactionStatus")))
      message = "VNPAY thông báo giao dịch thành công. Trạng thái chính thức được cập nhật khi máy chủ nhận IPN từ VNPAY. Hãy mở đơn để kiểm tra.";
    else if ("24".equals(params.get("vnp_ResponseCode")))
      message = "Bạn đã hủy thanh toán trên VNPAY. Nếu đơn vẫn chưa thanh toán, bạn có thể mở đơn và thanh toán lại.";
    else
      message = "Thanh toán VNPAY chưa thành công. Hãy mở đơn để kiểm tra và thử lại nếu đơn vẫn chờ thanh toán.";
    m.addAttribute("message", message);
    return "payment-result";
  }

  @GetMapping("/payments/vnpay/ipn")
  @ResponseBody
  public java.util.Map<String, String> ipn(@RequestParam java.util.Map<String, String> params) {
    return payments.ipn(params);
  }
}
