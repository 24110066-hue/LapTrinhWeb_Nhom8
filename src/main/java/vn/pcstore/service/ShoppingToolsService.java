package vn.pcstore.service;

import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.Product;
import vn.pcstore.repository.ProductRepository;

@Service
@RequiredArgsConstructor
public class ShoppingToolsService {
  private final ProductRepository products;
  private final CatalogService catalog;
  private final CartService cart;

  public record SlotOptions(BuildPlanner.Slot slot, List<Product> products, Product selected) {}
  public record BuildView(BuildPlanner.Plan plan, List<SlotOptions> slots, List<Product> selected,
                          BigDecimal budget, String purpose) {
    public boolean withinBudget() { return budget == null || plan.total().compareTo(budget) <= 0; }
    public boolean addable() { return !selected.isEmpty() && withinBudget() && plan.check().conflicts().isEmpty()
        && selected.stream().allMatch(p -> p.stock > 0); }
  }
  static BuildPlanner.Part part(Product p) {
    var slot = BuildPlanner.slot(p.category.name);
    Rule.require(slot != null, "Sản phẩm không thuộc nhóm linh kiện Build PC");
    return new BuildPlanner.Part(p.id, slot, p.name, p.specs, p.getSalePrice(), p.stock);
  }
  private static List<Long> ids(List<Long> values, int max) {
    if (values == null) return List.of();
    var clean = values.stream().filter(Objects::nonNull).toList();
    Rule.require(clean.size() <= max && clean.stream().allMatch(x -> x > 0)
        && clean.stream().distinct().count() == clean.size(), "Danh sách sản phẩm không hợp lệ");
    return clean;
  }
  @Transactional(readOnly = true)
  public BuildView build(List<Long> ids, BigDecimal budget, String purpose, boolean recommend) {
    if (budget != null) BuildPlanner.budget(budget);
    purpose = BuildPlanner.purpose(purpose);
    var requested = ids(ids, 7);
    var all = products.publicProducts().stream()
        .filter(p -> BuildPlanner.slot(p.category.name) != null).toList();
    Map<Long, Product> byId = new HashMap<>();
    all.forEach(p -> byId.put(p.id, p));
    List<Product> selected;
    BuildPlanner.Plan plan;
    if (recommend) {
      Rule.require(budget != null, "Nhập ngân sách trước khi gợi ý cấu hình");
      plan = BuildPlanner.recommend(all.stream().map(ShoppingToolsService::part).toList(), budget, purpose);
      selected = plan.parts().stream().map(p -> byId.get(p.id())).toList();
    } else {
      selected = requested.stream().map(id -> {
        var p = byId.get(id);
        Rule.require(p != null, "Linh kiện đã ẩn hoặc không còn trong danh mục");
        return p;
      }).toList();
      plan = BuildPlanner.evaluate(selected.stream().map(ShoppingToolsService::part).toList());
    }
    Map<BuildPlanner.Slot, Product> chosen = new EnumMap<>(BuildPlanner.Slot.class);
    selected.forEach(p -> chosen.put(BuildPlanner.slot(p.category.name), p));
    var options = Arrays.stream(BuildPlanner.Slot.values()).map(slot -> new SlotOptions(slot,
        all.stream().filter(p -> BuildPlanner.slot(p.category.name) == slot && p.stock > 0)
          .sorted(Comparator.comparing(Product::getSalePrice).thenComparing(p -> p.id)).toList(),
        chosen.get(slot))).toList();
    return new BuildView(plan, options, List.copyOf(selected), budget, purpose);
  }

  /** Transaction boundary: an invalid second item rolls back the whole cart batch. */
  @Transactional
  public void addBuild(String email, List<Long> ids, BigDecimal budget) {
    var selected = build(ids, budget, "gaming", false);
    Rule.require(selected.addable(), "Cấu hình chưa thể thêm: kiểm tra giá, tồn kho và xung đột linh kiện");
    for (var p : selected.selected()) cart.add(email, p.id, 1);
  }

  @Transactional(readOnly = true)
  public List<Product> compare(Long category, List<Long> ids) {
    var chosen = ids(ids, 4).stream().map(catalog::visible).toList();
    if (!chosen.isEmpty()) {
      long cat = chosen.get(0).category.id;
      Rule.require((category == null || cat == category) && chosen.stream().allMatch(p -> p.category.id == cat),
          "Chỉ so sánh sản phẩm cùng danh mục");
    }
    return chosen;
  }

  @Transactional(readOnly = true)
  public List<Product> compareOptions(Long category) {
    return category == null ? List.of() : products.publicProductsInCategory(category);
  }
}
