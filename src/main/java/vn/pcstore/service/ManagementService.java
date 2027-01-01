package vn.pcstore.service;

import java.math.*;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;

@Service
@RequiredArgsConstructor
public class ManagementService {
  private final AccessService access;
  private final UserAccountRepository users;
  private final ShopRepository shops;
  private final ProductRepository products;
  private final CategoryRepository categories;
  private final CarrierRepository carriers;
  private final CouponRepository coupons;
  private final PurchaseOrderRepository orders;
  private final MediaService media;

  @Transactional
  public void registerShop(String email, String name, String description) {
    var u = users.lock(access.user(email).id).orElseThrow();
    Rule.require(
        (u.role == Role.USER || u.role == Role.VENDOR) && shops.findByOwnerId(u.id).isEmpty(),
        "Chỉ User hoặc Vendor chưa có shop được đăng ký shop");
    var s = new Shop();
    s.owner = u;
    s.name = Rule.text(name, 3, 100, "Tên shop");
    s.description = Rule.text(description, 10, 3000, "Giới thiệu shop");
    shops.save(s);
    u.role = Role.VENDOR;
    users.save(u);
  }

  @Transactional
  public void shopProfile(
      String email, Long id, String name, String description, MultipartFile banner) {
    var u = access.user(email);
    var s = shops.findById(id).orElseThrow();
    access.shop(u, s);
    s.name = Rule.text(name, 3, 100, "Tên shop");
    s.description = Rule.text(description, 10, 3000, "Giới thiệu shop");
    var upload = media.upload(banner, true);
    if (!upload.url().isEmpty()) s.banner = upload.url();
    shops.save(s);
  }

  @Transactional
  public void product(
      String email,
      Long id,
      Long shopId,
      Long categoryId,
      String name,
      String brand,
      String description,
      String specs,
      BigDecimal price,
      int stock,
      int percent,
      boolean active,
      MultipartFile image) {
    productWithSku(email, id, shopId, categoryId, name, brand, description, specs,
        price, stock, percent, active, image, null);
  }

  @Transactional
  public void productWithSku(String email, Long id, Long shopId, Long categoryId,
      String name, String brand, String description, String specs, BigDecimal price,
      int stock, int percent, boolean active, MultipartFile image, String rawSku) {
    var u = access.user(email);
    var s = shops.findById(shopId).orElseThrow();
    access.shop(u, s);
    var p = id == null ? new Product() : products.lock(id).orElseThrow();
    if (p.id != null) {
      access.shop(u, p.shop);
      Rule.require(p.shop.id.equals(s.id), "Không được chuyển sản phẩm sang shop khác");
    }
    var cat =
        categories
            .findById(categoryId)
            .orElseThrow(() -> new IllegalArgumentException("Danh mục không tồn tại"));
    Rule.require(cat.active, "Danh mục tạm ẩn");
    Rule.require(
        price != null
            && price.compareTo(BigDecimal.ONE) >= 0
            && price.compareTo(new BigDecimal("1000000000")) <= 0
            && price.stripTrailingZeros().scale() <= 0,
        "Giá từ 1 đến 1 tỷ VND, không có phần thập phân");
    Rule.require(stock >= 0 && stock <= 1000000, "Tồn kho từ 0 đến 1 triệu");
    Rule.require(percent >= 0 && percent <= 80, "Khuyến mãi từ 0 đến 80%");
    String sku = rawSku == null || rawSku.isBlank()
        ? (p.sku == null || p.sku.isBlank() ? "SKU-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(Locale.ROOT) : p.sku)
        : rawSku.strip().toUpperCase(Locale.ROOT);
    Rule.require(sku.matches("[A-Z0-9][A-Z0-9_-]{2,39}"), "SKU gồm 3–40 chữ hoa, số, _ hoặc -");
    var duplicate = products.findByShopIdAndSku(s.id, sku);
    Rule.require(duplicate.isEmpty() || duplicate.get().id.equals(p.id), "SKU đã tồn tại tại chi nhánh này");
    String normalizedBrand = Rule.text(brand, 1, 100, "Thương hiệu");
    for (var peer : products.findBySku(sku)) {
      if (!Objects.equals(peer.id, p.id))
        Rule.require(peer.category.id.equals(cat.id) && peer.brand.equalsIgnoreCase(normalizedBrand),
            "SKU dùng chung phải cùng danh mục và thương hiệu với chi nhánh khác");
    }
    p.sku = sku;
    p.shop = s;
    p.category = cat;
    p.name = Rule.text(name, 3, 180, "Tên sản phẩm");
    p.brand = Rule.text(brand, 1, 100, "Thương hiệu");
    p.description = Rule.text(description, 10, 6000, "Mô tả");
    p.specs = Rule.text(specs, 2, 3000, "Thông số");
    p.price = price;
    p.stock = stock;
    p.discountPercent = percent;
    p.active = active;
    var upload = media.upload(image, true);
    if (!upload.url().isEmpty()) p.image = upload.url();
    products.save(p);
  }

  @Transactional
  public void shopContact(String email, Long id, String address, String phone) {
    var u = access.user(email);
    var shop = shops.findById(id).orElseThrow();
    access.shop(u, shop);
    shop.address = Rule.text(address, 5, 300, "Địa chỉ chi nhánh");
    Rule.require(phone != null && phone.matches("[+]?[0-9]{9,15}"), "Số điện thoại từ 9–15 chữ số");
    shop.phone = phone;
    shops.save(shop);
  }

  @Transactional
  public void hideProduct(String email, Long id) {
    var u = access.user(email);
    var p = products.lock(id).orElseThrow();
    access.shop(u, p.shop);
    p.active = !p.active;
    products.save(p);
  }

  @Transactional
  public void configureShop(
      String email, Long id, BigDecimal commission, Long managerId, boolean active) {
    var u = access.user(email);
    var s = shops.findById(id).orElseThrow();
    access.shop(u, s);
    Rule.require(
        u.role == Role.MANAGER || u.role == Role.ADMIN, "Chỉ quản trị được sửa chiết khấu");
    Rule.require(
        commission != null
            && commission.signum() >= 0
            && commission.compareTo(new BigDecimal("30")) <= 0,
        "Chiết khấu từ 0 đến 30%");
    s.commission = commission;
    if (u.role == Role.ADMIN) {
      if (managerId == null) s.manager = null;
      else {
        var m = users.findById(managerId).orElseThrow();
        Rule.require(m.role == Role.MANAGER && m.enabled && !m.locked, "Manager không hợp lệ");
        s.manager = m;
      }
      s.active = active;
    }
    shops.save(s);
  }

  @Transactional
  public void category(String email, Long id, String name, boolean active) {
    access.staff(access.user(email));
    var c = id == null ? new Category() : categories.findById(id).orElseThrow();
    c.name = Rule.text(name, 2, 100, "Danh mục");
    c.active = active;
    categories.save(c);
  }

  @Transactional
  public void carrier(String email, Long id, String name, BigDecimal fee, boolean active) {
    access.staff(access.user(email));
    Rule.require(
        fee != null
            && fee.signum() >= 0
            && fee.compareTo(new BigDecimal("1000000")) <= 0
            && fee.stripTrailingZeros().scale() <= 0,
        "Phí giao hàng từ 0 đến 1 triệu VND");
    var c = id == null ? new Carrier() : carriers.findById(id).orElseThrow();
    c.name = Rule.text(name, 2, 100, "Nhà vận chuyển");
    c.fee = fee;
    c.active = active;
    carriers.save(c);
  }

  @Transactional
  public void coupon(
      String email,
      Long id,
      String code,
      Long shopId,
      String kind,
      int percent,
      BigDecimal min,
      BigDecimal max,
      int limit,
      int days,
      boolean active) {
    var u = access.user(email);
    Shop shop = null;
    if (shopId != null) {
      shop = shops.findById(shopId).orElseThrow();
      access.shop(u, shop);
    } else access.admin(u);
    Rule.require(
        u.role == Role.VENDOR || u.role == Role.MANAGER || u.role == Role.ADMIN,
        "Bạn không được tạo mã giảm giá");
    var c = id == null ? new Coupon() : coupons.findById(id).orElseThrow();
    if (c.id != null) {
      if (c.shop != null) access.shop(u, c.shop);
      else access.admin(u);
      Rule.require(
          Objects.equals(c.shop == null ? null : c.shop.id, shopId),
          "Không được chuyển phạm vi mã giảm giá");
    }
    Rule.require(
        code != null && code.matches("[A-Za-z0-9_-]{3,30}"), "Mã gồm 3–30 chữ, số, _ hoặc -");
    Rule.require(Set.of("PERCENT", "SHIPPING").contains(kind), "Loại khuyến mãi không hợp lệ");
    Rule.require(percent >= 1 && percent <= 80, "Phần trăm từ 1 đến 80");
    Rule.require(
        min != null
            && max != null
            && min.signum() >= 0
            && max.signum() > 0
            && min.compareTo(new BigDecimal("1000000000")) <= 0
            && max.compareTo(new BigDecimal("1000000000")) <= 0
            && min.stripTrailingZeros().scale() <= 0
            && max.stripTrailingZeros().scale() <= 0,
        "Số tiền khuyến mãi không hợp lệ");
    Rule.require(
        limit >= Math.max(1, c.used) && limit <= 1000000 && days >= 1 && days <= 365,
        "Số lượt hoặc thời hạn không hợp lệ");
    c.code = code.toUpperCase(Locale.ROOT);
    c.shop = shop;
    c.kind = kind;
    c.percent = percent;
    c.minOrder = min;
    c.maxDiscount = max;
    c.usageLimit = limit;
    c.endsAt = Instant.now().plusSeconds(days * 86400L);
    c.active = active;
    coupons.save(c);
  }

  public boolean canManageUser(UserAccount actor, UserAccount target) {
    if (actor.role == Role.ADMIN) return true;
    if (actor.role != Role.MANAGER || target.role != Role.USER) return false;
    return orders.findByBuyerIdOrderByIdDesc(target.id).stream()
        .anyMatch(o -> access.canShop(actor, o.shop));
  }

  @Transactional
  public void user(String email, Long id, Role role, boolean locked) {
    var actor = access.user(email);
    access.staff(actor);
    var target = users.lock(id).orElseThrow();
    if (!canManageUser(actor, target))
      throw new AccessDeniedException("Người dùng ngoài phạm vi quản lý");
    Rule.require(!actor.id.equals(target.id), "Không tự thay đổi quyền hoặc khóa chính mình");
    if (actor.role == Role.ADMIN) {
      if (target.role == Role.ADMIN && (role != Role.ADMIN || locked))
        Rule.require(
            users.findByRole(Role.ADMIN).stream().filter(x -> x.enabled && !x.locked).count() > 1,
            "Phải còn ít nhất một Admin hoạt động");
      if (shops.findByOwnerId(target.id).isPresent())
        Rule.require(
            role == Role.VENDOR, "Chủ shop phải giữ vai trò Vendor; dùng khóa tài khoản nếu cần");
      target.role = role;
    }
    target.locked = locked;
    target.tokenVersion++;
    users.save(target);
  }

  public List<Shop> scope(UserAccount u) {
    return shops.findAll().stream().filter(s -> access.canShop(u, s)).toList();
  }

  public List<PurchaseOrder> scopeOrders(UserAccount u) {
    if (u.role == Role.ADMIN)
      return orders.findAll(
          org.springframework.data.domain.Sort.by(
              org.springframework.data.domain.Sort.Direction.DESC, "id"));
    if (u.role == Role.SHIPPER) return orders.findByShipperIdOrderByIdDesc(u.id);
    if (u.role == Role.VENDOR || u.role == Role.MANAGER)
      return scope(u).stream()
          .flatMap(s -> orders.findByShopIdOrderByIdDesc(s.id).stream())
          .sorted(Comparator.comparing((PurchaseOrder o) -> o.id).reversed())
          .toList();
    return orders.findByBuyerIdOrderByIdDesc(u.id);
  }
}
