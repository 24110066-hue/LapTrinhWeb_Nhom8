package vn.pcstore.web;

import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import vn.pcstore.service.*;

@Controller
@RequiredArgsConstructor
public class CatalogController {
  private final CatalogService catalog;
  private final ViewService views;
  private final AccessService access;
  private final AccountService account;

  @GetMapping("/")
  public String home(Model m, Authentication auth, @RequestParam(defaultValue = "0") int page) {
    boolean guest = auth == null;
    m.addAttribute("page", catalog.search(null, null, null, null, null, "", "new", page, guest));
    m.addAttribute("home", true);
    m.addAttribute("guestHome", guest);
    m.addAttribute("shops", views.shops());
    return "catalog";
  }

  @GetMapping("/products")
  public String products(
      @RequestParam(defaultValue = "") String q,
      @RequestParam(required = false) Long category,
      @RequestParam(required = false) Long shop,
      @RequestParam(required = false) BigDecimal min,
      @RequestParam(required = false) BigDecimal max,
      @RequestParam(defaultValue = "") String sort,
      @RequestParam(defaultValue = "") String kind,
      @RequestParam(defaultValue = "0") int page,
      Model m) {
    m.addAttribute("page", catalog.search(q, category, shop, min, max, sort, kind, page, false));
    m.addAttribute("home", false);
    m.addAttribute("shops", views.shops());
    m.addAttribute("q", q);
    m.addAttribute("categoryId", category);
    m.addAttribute("shopId", shop);
    m.addAttribute("min", min);
    m.addAttribute("max", max);
    m.addAttribute("sort", sort);
    m.addAttribute("kind", kind);
    return "catalog";
  }

  @GetMapping("/products/{id}")
  public String detail(@PathVariable Long id, Model m, Authentication auth) {
    var p = catalog.visible(id);
    var u = auth == null ? null : access.user(auth.getName());
    if (u != null) account.viewed(u.email, id);
    m.addAttribute("product", p);
    m.addAttribute("stockedBranches", catalog.stockedBranches(p));
    m.addAttribute("reviews", views.reviews(id));
    m.addAttribute("canReview", views.canReview(u, id));
    m.addAttribute("liked", views.liked(u, id));
    return "product";
  }

  @GetMapping("/shops")
  public String shops(Model m) {
    m.addAttribute("shops", views.shops());
    return "shops";
  }

  @GetMapping("/shops/{id}")
  public String shop(@PathVariable Long id, @RequestParam(defaultValue = "0") int page, Model m) {
    m.addAttribute("shopProfile", views.shop(id));
    m.addAttribute("page", catalog.search(null, null, id, null, null, "", "", page, false));
    return "shop";
  }
}
