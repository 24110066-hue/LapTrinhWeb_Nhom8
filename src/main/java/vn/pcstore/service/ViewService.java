package vn.pcstore.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;

@Service
@RequiredArgsConstructor
public class ViewService {
  private final AccessService access;
  private final RevenueService revenue;
  private final ManagementService management;
  private final ShopRepository shops;
  private final CategoryRepository categories;
  private final ProductRepository products;
  private final AddressRepository addresses;
  private final CartLineRepository carts;
  private final FavoriteRepository favorites;
  private final ViewedRepository viewed;
  private final CouponRepository coupons;
  private final CarrierRepository carriers;
  private final PurchaseOrderRepository orders;
  private final ReviewRepository reviews;
  private final OrderEventRepository events;
  private final UserAccountRepository users;

  public List<Category> categories() {
    return categories.findByActiveTrueOrderByNameAsc();
  }

  public List<Shop> shops() {
    return shops.findByActiveTrue();
  }

  public Shop shop(Long id) {
    var s =
        shops.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy shop"));
    Rule.require(s.active, "Shop đang chờ duyệt hoặc bị tạm ngưng");
    return s;
  }

  public Shop ownedShop(UserAccount u) {
    return shops.findByOwnerId(u.id).orElse(null);
  }

  public Map<String, Object> profile(UserAccount u) {
    var m = new HashMap<String, Object>();
    m.put("addresses", addresses.findByOwnerIdOrderByPrimaryAddressDescIdDesc(u.id));
    m.put("ownedShop", ownedShop(u));
    return m;
  }

  public Map<String, Object> cart(UserAccount u) {
    var m = new HashMap<String, Object>(profile(u));
    var lines = carts.findByOwnerIdOrderByIdAsc(u.id);
    m.put("lines", lines);
    m.put(
        "subtotal",
        lines.stream().map(CartLine::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add));
    m.put("carriers", carriers.findByActiveTrueOrderByFeeAsc());
    m.put("coupons", eligibleCoupons(lines));
    return m;
  }

  public Map<String, Object> buyNow(UserAccount u, Long productId, int quantity) {
    Rule.require(quantity >= 1 && quantity <= 99, "Số lượng từ 1 đến 99");
    var p = products.findById(productId).orElseThrow();
    Rule.require(p.active && p.shop.active && p.category.active, "Sản phẩm đang tạm ẩn");
    Rule.require(quantity <= p.stock, "Sản phẩm đã hết hàng hoặc số lượng vượt tồn kho");
    var line = new CartLine();
    line.product = p;
    line.quantity = quantity;
    var m = new HashMap<String, Object>(profile(u));
    m.put("lines", List.of(line));
    m.put("subtotal", line.getTotal());
    m.put("carriers", carriers.findByActiveTrueOrderByFeeAsc());
    m.put("coupons", eligibleCoupons(List.of(line)));
    m.put("buyNow", true);
    m.put("buyProductId", productId);
    m.put("buyQuantity", quantity);
    return m;
  }

  private List<Coupon> eligibleCoupons(List<CartLine> lines) {
    var totals = new java.util.HashMap<Long, BigDecimal>();
    for (var line : lines) totals.merge(line.product.shop.id, line.getTotal(), BigDecimal::add);
    return availableCoupons().stream().filter(c -> c.shop == null
        ? !totals.isEmpty() && totals.values().stream().allMatch(t -> t.compareTo(c.minOrder) >= 0)
        : totals.containsKey(c.shop.id) && totals.get(c.shop.id).compareTo(c.minOrder) >= 0).toList();
  }

  public List<Coupon> availableCoupons() {
    var now = Instant.now();
    return coupons.findAll().stream()
        .filter(
            c ->
                c.active
                    && !c.startsAt.isAfter(now)
                    && c.endsAt.isAfter(now)
                    && c.used < c.usageLimit
                    && (c.shop == null || c.shop.active))
        .toList();
  }

  public List<Product> saved(UserAccount u, String kind) {
    return kind.equals("viewed")
        ? viewed.findTop20ByOwnerIdOrderByViewedAtDesc(u.id).stream()
            .map(v -> v.product)
            .filter(p -> p.active && p.shop.active && p.category.active)
            .toList()
        : favorites.findByOwnerIdOrderByIdDesc(u.id).stream()
            .map(v -> v.product)
            .filter(p -> p.active && p.shop.active && p.category.active)
            .toList();
  }

  public List<Review> reviews(Long id) {
    return reviews.findByProductIdOrderByIdDesc(id);
  }

  public boolean canReview(UserAccount u, Long id) {
    return u != null
        && orders.purchased(u.id, id) > 0
        && !reviews.existsByOwnerIdAndProductId(u.id, id);
  }

  public boolean liked(UserAccount u, Long id) {
    return u != null && favorites.findByOwnerIdAndProductId(u.id, id).isPresent();
  }

  public List<PurchaseOrder> buyerOrders(UserAccount u, String status) {
    return filter(orders.findByBuyerIdOrderByIdDesc(u.id), status);
  }

  public List<PurchaseOrder> workOrders(UserAccount u, String status) {
    return filter(management.scopeOrders(u), status);
  }

  private List<PurchaseOrder> filter(List<PurchaseOrder> list, String status) {
    return status == null || status.isBlank()
        ? list
        : list.stream().filter(o -> o.status.name().equals(status)).toList();
  }

  public List<OrderEvent> history(Long id) {
    return events.findByPurchaseOrderIdOrderByIdAsc(id);
  }

  public List<UserAccount> shippers() {
    return users.findByRole(Role.SHIPPER).stream().filter(u -> u.enabled && !u.locked).toList();
  }

  public Map<String, Object> dashboard(UserAccount u) {
    return dashboard(u, null, null);
  }

  @org.springframework.transaction.annotation.Transactional(readOnly = true)
  public Map<String, Object> dashboard(UserAccount u, java.time.LocalDate from, java.time.LocalDate to) {
    var m = new HashMap<String, Object>();
    var list = management.scopeOrders(u);
    m.put("orderCount", list.size());
    m.put("deliveredCount", list.stream().filter(o -> o.status == OrderStatus.DELIVERED).count());
    m.put("newCount", list.stream().filter(o -> o.status == OrderStatus.NEW).count());
    var stats = new LinkedHashMap<String, Long>();
    for (var s : OrderStatus.values())
      stats.put(s.label, list.stream().filter(o -> o.status == s).count());
    m.put("statusCounts", stats);
    m.put("scopeShops", management.scope(u));
    if (Set.of(Role.VENDOR, Role.MANAGER, Role.ADMIN).contains(u.role)) {
      var analytics = revenue.analyze(list, from, to);
      m.put("analytics", analytics);
      m.put("revenueReport", analytics.report());
      m.put("revenue", analytics.report().net());
      m.put("fees", analytics.report().totals().fee());
      m.put("topProducts", analytics.topProducts());
    }
    return m;
  }

  public List<Product> workProducts(UserAccount u) {
    return management.scope(u).stream()
        .flatMap(s -> products.findByShopIdOrderByIdDesc(s.id).stream())
        .toList();
  }

  public List<Shop> scope(UserAccount u) {
    return management.scope(u);
  }

  public Product editProduct(UserAccount u, Long id) {
    var p = products.findById(id).orElseThrow();
    access.shop(u, p.shop);
    return p;
  }

  public List<UserAccount> workUsers(UserAccount u, String q) {
    access.staff(u);
    String term = q == null ? "" : q.strip().toLowerCase(Locale.ROOT);
    return users.findAll().stream()
        .filter(x -> management.canManageUser(u, x))
        .filter(x -> (x.name + " " + x.email).toLowerCase(Locale.ROOT).contains(term))
        .toList();
  }

  public Map<String, Object> settings(UserAccount u) {
    access.staff(u);
    var m = new HashMap<String, Object>();
    m.put("allCategories", categories.findAll());
    m.put("allCarriers", carriers.findAll());
    m.put("scopeShops", management.scope(u));
    m.put("managers", users.findByRole(Role.MANAGER));
    return m;
  }

  public List<Coupon> workCoupons(UserAccount u) {
    return coupons.findAll().stream()
        .filter(
            c ->
                c.shop == null
                    ? (u.role == Role.ADMIN)
                    : access.canShop(u, c.shop))
        .toList();
  }

  public Coupon editCoupon(UserAccount u, Long id) {
    var c = coupons.findById(id).orElseThrow();
    if (c.shop == null) access.admin(u);
    else access.shop(u, c.shop);
    return c;
  }
}
