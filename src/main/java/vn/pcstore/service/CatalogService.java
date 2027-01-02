package vn.pcstore.service;

import jakarta.persistence.criteria.*;
import java.math.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;

@Service
@RequiredArgsConstructor
public class CatalogService {
  private final ProductRepository products;

  public Page<Product> search(
      String q,
      Long category,
      Long shop,
      BigDecimal min,
      BigDecimal max,
      String sort,
      String kind,
      int page,
      boolean guestHome) {
    Rule.require(page >= 0 && page <= 10000, "Trang không hợp lệ");
    Rule.require(q == null || q.length() <= 100, "Tìm kiếm tối đa 100 ký tự");
    Rule.require(min == null || min.signum() >= 0, "Giá tối thiểu không hợp lệ");
    Rule.require(max == null || max.signum() >= 0, "Giá tối đa không hợp lệ");
    Rule.require(
        min == null || max == null || max.compareTo(min) >= 0,
        "Giá tối đa phải lớn hơn giá tối thiểu");
    Specification<Product> spec =
        (root, query, cb) -> {
          var ps = new ArrayList<Predicate>();
          ps.add(cb.isTrue(root.get("active")));
          ps.add(cb.isTrue(root.get("shop").get("active")));
          ps.add(cb.isTrue(root.get("category").get("active")));
          if (q != null && !q.isBlank()) {
            String term = q.strip().toLowerCase(Locale.ROOT);
            String pattern = "%" + term.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            var matches = new ArrayList<Predicate>();
            matches.add(cb.like(cb.lower(root.<String>get("name")), pattern, '!'));
            matches.add(cb.like(cb.lower(root.<String>get("brand")), pattern, '!'));
            matches.add(cb.like(cb.lower(root.<String>get("sku")), pattern, '!'));
            // SPxxxxxx is the public display code derived from Product.id.
            // Keep the existing text search for names, brands and SKUs.
            Long displayId = publicDisplayId(term);
            if (displayId != null) matches.add(cb.equal(root.get("id"), displayId));
            ps.add(cb.or(matches.toArray(Predicate[]::new)));
          }
          if (category != null) ps.add(cb.equal(root.get("category").get("id"), category));
          if (shop != null) ps.add(cb.equal(root.get("shop").get("id"), shop));
          Expression<BigDecimal> price =
              cb.quot(
                      cb.prod(
                          root.<BigDecimal>get("price"),
                          cb.diff(cb.literal(100), root.<Integer>get("discountPercent"))),
                      100)
                  .as(BigDecimal.class);
          if (min != null) ps.add(cb.ge(price, min));
          if (max != null) ps.add(cb.le(price, max));
          if (guestHome) ps.add(cb.gt(root.get("sold"), 10));
          // Price sorting uses the effective discounted price, matching displayed prices.
          if ("price-asc".equals(sort) || "price-desc".equals(sort))
            query.orderBy(
                "price-asc".equals(sort) ? cb.asc(price) : cb.desc(price), cb.desc(root.get("id")));
          return cb.and(ps.toArray(Predicate[]::new));
        };
    String field =
        switch (kind == null ? "" : kind) {
          case "best" -> "sold";
          case "rating" -> "rating";
          case "favorites" -> "favoriteCount";
          default -> "createdAt";
        };
    if (guestHome) field = "sold";
    Sort order =
        ("price-asc".equals(sort) || "price-desc".equals(sort))
            ? Sort.unsorted()
            : Sort.by(Sort.Direction.DESC, field, "id");
    boolean top = Set.of("new", "best", "rating", "favorites").contains(kind == null ? "" : kind);
    if (top && !guestHome) {
      var first = products.findAll(spec, PageRequest.of(0, 20, order)).getContent();
      int from = Math.min(page * 8, first.size());
      return new PageImpl<>(
          first.subList(from, Math.min(from + 8, first.size())),
          PageRequest.of(page, 8),
          first.size());
    }
    return products.findAll(spec, PageRequest.of(page, 12, order));
  }

  private Long publicDisplayId(String term) {
    // An exact SP code may have leading zeroes; do not treat a bare number as an ID.
    if (!term.matches("sp[0-9]+")) return null;
    try {
      long id = Long.parseLong(term.substring(2));
      return id > 0 ? id : null;
    } catch (NumberFormatException ignored) {
      // Very long digit strings remain ordinary text searches.
      return null;
    }
  }

  public List<Product> stockedBranches(Product p) {
    return p.sku == null || p.sku.isBlank()
        ? (p.stock > 0 ? List.of(p) : List.of()) : products.stockedBranches(p.sku);
  }

  public Product visible(Long id) {
    var p =
        products
            .findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm"));
    Rule.require(p.active && p.shop.active && p.category.active, "Sản phẩm đang tạm ẩn");
    return p;
  }
}
