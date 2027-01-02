package vn.pcstore.web;

import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.pcstore.domain.*;
import vn.pcstore.service.*;

@Controller
@RequiredArgsConstructor
public class WorkController {
  private final AccessService access;
  private final ViewService views;
  private final ManagementService management;
  private final RevenueService revenue;

  @GetMapping({"/work", "/seller", "/shipper"})
  public String dashboard(Authentication a, Model m,
      @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate from,
      @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate to) {
    var u = access.user(a.getName());
    m.addAllAttributes(views.dashboard(u, from, to));
    if (u.role == Role.VENDOR || u.role == Role.MANAGER || u.role == Role.ADMIN) {
      var scoped = views.workProducts(u).stream().filter(p -> p.active && p.shop.active && p.category.active).toList();
      var low = scoped.stream().filter(p -> p.stock <= 5)
          .sorted(java.util.Comparator.comparingInt((Product p) -> p.stock).thenComparing(p -> p.id)).toList();
      m.addAttribute("lowStockCount", low.size());
      m.addAttribute("lowStockProducts", low.stream().limit(8).toList());
    }
    return "work/dashboard";
  }

  @GetMapping("/work/revenue.csv")
  public org.springframework.http.ResponseEntity<byte[]> revenueCsv(Authentication a,
      @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate from,
      @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate to) {
    var report = revenue.report(access.user(a.getName()), from, to);
    return org.springframework.http.ResponseEntity.ok()
        .header("Content-Type", "text/csv; charset=UTF-8")
        .header("Content-Disposition", "attachment; filename=pcstore-revenue.csv")
        .body(revenue.csv(report).getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }

  @GetMapping("/seller/products")
  public String products(Authentication a, Model m) {
    m.addAttribute("products", views.workProducts(access.user(a.getName())));
    return "work/products";
  }

  @GetMapping("/seller/products/edit")
  public String edit(Authentication a, @RequestParam(required = false) Long id, Model m) {
    var u = access.user(a.getName());
    m.addAttribute("product", id == null ? new Product() : views.editProduct(u, id));
    m.addAttribute("scopeShops", views.scope(u));
    return "work/product-form";
  }

  @PostMapping("/seller/products")
  public String product(
      Authentication a,
      @RequestParam(required = false) Long id,
      @RequestParam Long shopId,
      @RequestParam Long categoryId,
      @RequestParam String name,
      @RequestParam String brand,
      @RequestParam(defaultValue = "") String sku,
      @RequestParam String description,
      @RequestParam String specs,
      @RequestParam BigDecimal price,
      @RequestParam int stock,
      @RequestParam(defaultValue = "0") int discountPercent,
      @RequestParam(defaultValue = "false") boolean active,
      @RequestParam(required = false) MultipartFile image,
      RedirectAttributes ra) {
    management.productWithSku(
        a.getName(),
        id,
        shopId,
        categoryId,
        name,
        brand,
        description,
        specs,
        price,
        stock,
        discountPercent,
        active,
        image, sku);
    ra.addFlashAttribute("success", "Đã lưu sản phẩm");
    return "redirect:/seller/products";
  }

  @PostMapping("/seller/products/{id}/toggle")
  public String hide(Authentication a, @PathVariable Long id) {
    management.hideProduct(a.getName(), id);
    return "redirect:/seller/products";
  }

  @GetMapping("/seller/shops")
  public String shops(Authentication a, Model m) {
    m.addAttribute("scopeShops", views.scope(access.user(a.getName())));
    return "work/shops";
  }

  @PostMapping("/seller/shops/{id}")
  public String shop(
      Authentication a,
      @PathVariable Long id,
      @RequestParam String name,
      @RequestParam String description,
      @RequestParam(required = false) MultipartFile banner) {
    management.shopProfile(a.getName(), id, name, description, banner);
    return "redirect:/seller/shops";
  }

  @PostMapping("/seller/shops/{id}/contact")
  public String shopContact(Authentication a, @PathVariable Long id,
      @RequestParam String address, @RequestParam String phone) {
    management.shopContact(a.getName(), id, address, phone);
    return "redirect:/seller/shops";
  }

  @GetMapping("/seller/coupons")
  public String coupons(Authentication a, @RequestParam(required = false) Long id, Model m) {
    var u = access.user(a.getName());
    m.addAttribute("coupons", views.workCoupons(u));
    m.addAttribute("scopeShops", views.scope(u));
    m.addAttribute("coupon", id == null ? new Coupon() : views.editCoupon(u, id));
    return "work/coupons";
  }

  @PostMapping("/seller/coupons")
  public String coupon(
      Authentication a,
      @RequestParam(required = false) Long id,
      @RequestParam String code,
      @RequestParam(required = false) Long shopId,
      @RequestParam String kind,
      @RequestParam int percent,
      @RequestParam BigDecimal minOrder,
      @RequestParam BigDecimal maxDiscount,
      @RequestParam int usageLimit,
      @RequestParam int days,
      @RequestParam(defaultValue = "false") boolean active) {
    management.coupon(
        a.getName(),
        id,
        code,
        shopId,
        kind,
        percent,
        minOrder,
        maxDiscount,
        usageLimit,
        days,
        active);
    return "redirect:/seller/coupons";
  }

  @GetMapping("/manage/users")
  public String users(Authentication a, @RequestParam(defaultValue = "") String q, Model m) {
    m.addAttribute("users", views.workUsers(access.user(a.getName()), q));
    m.addAttribute("roles", Role.values());
    m.addAttribute("q", q);
    return "work/users";
  }

  @PostMapping("/manage/users/{id}")
  public String user(
      Authentication a,
      @PathVariable Long id,
      @RequestParam Role role,
      @RequestParam(defaultValue = "false") boolean locked) {
    management.user(a.getName(), id, role, locked);
    return "redirect:/manage/users";
  }

  @GetMapping("/manage/settings")
  public String settings(Authentication a, Model m) {
    m.addAllAttributes(views.settings(access.user(a.getName())));
    return "work/settings";
  }

  @PostMapping("/manage/shops/{id}")
  public String configure(
      Authentication a,
      @PathVariable Long id,
      @RequestParam BigDecimal commission,
      @RequestParam(required = false) Long managerId,
      @RequestParam(defaultValue = "false") boolean active) {
    management.configureShop(a.getName(), id, commission, managerId, active);
    return "redirect:/manage/settings";
  }

  @PostMapping("/manage/categories")
  public String category(
      Authentication a,
      @RequestParam(required = false) Long id,
      @RequestParam String name,
      @RequestParam(defaultValue = "false") boolean active) {
    management.category(a.getName(), id, name, active);
    return "redirect:/manage/settings";
  }

  @PostMapping("/manage/carriers")
  public String carrier(
      Authentication a,
      @RequestParam(required = false) Long id,
      @RequestParam String name,
      @RequestParam BigDecimal fee,
      @RequestParam(defaultValue = "false") boolean active) {
    management.carrier(a.getName(), id, name, fee, active);
    return "redirect:/manage/settings";
  }
}
