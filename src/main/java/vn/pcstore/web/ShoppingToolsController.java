package vn.pcstore.web;

import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.pcstore.service.*;

@Controller
@RequiredArgsConstructor
public class ShoppingToolsController {
  private final ShoppingToolsService tools;
  private final ViewService views;

  @GetMapping("/build-pc")
  public String build(@RequestParam(required=false) List<Long> ids,
      @RequestParam(required=false) BigDecimal budget,
      @RequestParam(defaultValue="gaming") String purpose,
      @RequestParam(defaultValue="false") boolean recommend, Model model) {
    model.addAttribute("build", tools.build(ids, budget, purpose, recommend));
    return "build-pc";
  }

  @PostMapping("/build-pc/cart")
  public String cart(Authentication auth, @RequestParam List<Long> ids,
      @RequestParam(required=false) BigDecimal budget, RedirectAttributes flash) {
    tools.addBuild(auth.getName(), ids, budget);
    flash.addFlashAttribute("success", "Đã thêm các linh kiện đã chọn vào giỏ hàng. Phí vận chuyển và mã giảm giá được tính khi đặt hàng.");
    return "redirect:/cart";
  }

  @GetMapping("/compare")
  public String compare(@RequestParam(required=false) Long category,
      @RequestParam(required=false) List<Long> ids, Model model) {
    var chosen = tools.compare(category, ids);
    if (category == null && !chosen.isEmpty()) category = chosen.get(0).category.id;
    if (category == null) {
      var categories = views.categories();
      if (!categories.isEmpty()) category = categories.get(0).id;
    }
    model.addAttribute("compareCategory", category);
    model.addAttribute("chosen", chosen);
    model.addAttribute("chosenIds", chosen.stream().map(p -> p.id).toList());
    model.addAttribute("options", tools.compareOptions(category));
    return "compare";
  }
}
