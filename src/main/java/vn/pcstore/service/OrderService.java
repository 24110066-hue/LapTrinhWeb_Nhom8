package vn.pcstore.service;

import java.math.*;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;

@Service
@RequiredArgsConstructor
public class OrderService {
  private final jakarta.persistence.EntityManager entityManager;
  private final AccessService access;
  private final UserAccountRepository users;
  private final ProductRepository products;
  private final CartLineRepository carts;
  private final AddressRepository addresses;
  private final CarrierRepository carriers;
  private final CouponRepository coupons;
  private final PurchaseOrderRepository orders;
  private final OrderEventRepository events;
  private final ApplicationEventPublisher publisher;
  private final PaymentService payments;

  @Transactional
  public List<PurchaseOrder> checkout(
      String email, Long addressId, Long carrierId, String method, String couponCode, String key) {
    return checkoutInternal(email, addressId, carrierId, method, couponCode, key, null, 0);
  }

  @Transactional
  public List<PurchaseOrder> buyNow(String email, Long productId, int quantity,
      Long addressId, Long carrierId, String method, String couponCode, String key) {
    Rule.require(productId != null && quantity >= 1 && quantity <= 99, "Số lượng từ 1 đến 99");
    return checkoutInternal(email, addressId, carrierId, method, couponCode, key, productId, quantity);
  }

  private List<PurchaseOrder> checkoutInternal(String email, Long addressId, Long carrierId,
      String method, String couponCode, String key, Long buyProductId, int quantity) {
    Rule.require(key != null && key.matches("[a-fA-F0-9-]{36}"), "Mã checkout không hợp lệ");
    var u = users.lock(access.user(email).id).orElseThrow();
    var old = orders.findByBuyerIdAndCheckoutKeyStartingWith(u.id, key + ":");
    if (!old.isEmpty()) return old;
    Rule.require(Set.of("COD", "VNPAY").contains(method), "Phương thức thanh toán không hợp lệ");
    Rule.require(
        !method.equals("VNPAY") || payments.enabled(),
        "Chưa cấu hình VNPAY. Hãy dùng COD hoặc cấu hình VNPAY sandbox.");
    var address =
        addresses
            .findById(addressId)
            .orElseThrow(() -> new IllegalArgumentException("Chọn địa chỉ nhận hàng"));
    if (!address.owner.id.equals(u.id))
      throw new AccessDeniedException("Địa chỉ không thuộc tài khoản");
    var carrier =
        carriers
            .findById(carrierId)
            .orElseThrow(() -> new IllegalArgumentException("Chọn nhà vận chuyển"));
    Rule.require(carrier.active, "Nhà vận chuyển tạm ngưng");
    List<CartLine> lines;
    if (buyProductId == null) lines = carts.findByOwnerIdOrderByIdAsc(u.id);
    else {
      var line = new CartLine();
      line.owner = u;
      line.product = products.findById(buyProductId).orElseThrow();
      line.quantity = quantity;
      lines = List.of(line);
    }
    Rule.require(!lines.isEmpty(), "Giỏ hàng trống");
    Rule.require(lines.size() <= 100, "Mỗi lần checkout tối đa 100 mặt hàng");
    // Consistent lock order prevents two checkouts from overselling the same products.
    Map<Long, Product> locked = new HashMap<>();
    lines.stream()
        .map(x -> x.product.id)
        .distinct()
        .sorted()
        .forEach(
            id -> {
              var p = lockProduct(id);
              locked.put(id, p);
            });
    Map<Long, List<CartLine>> groups = new TreeMap<>();
    for (var line : lines) {
      var p = locked.get(line.product.id);
      Rule.require(
          p.active && p.shop.active && p.category.active, "Sản phẩm " + p.name + " đã tạm ẩn");
      Rule.require(line.quantity > 0 && line.quantity <= p.stock, "Không đủ tồn kho cho " + p.name);
      groups.computeIfAbsent(p.shop.id, k -> new ArrayList<>()).add(line);
    }
    var result = new ArrayList<PurchaseOrder>();
    for (var group : groups.entrySet()) {
      var order = new PurchaseOrder();
      order.buyer = u;
      order.shop = locked.get(group.getValue().get(0).product.id).shop;
      order.carrier = carrier;
      order.shipping = carrier.fee;
      order.addressSnapshot = address.getFull();
      order.paymentMethod = method;
      order.commissionRate = order.shop.commission;
      order.checkoutKey = key + ":" + group.getKey();
      for (var c : group.getValue()) {
        var p = locked.get(c.product.id);
        var line = new OrderLine();
        line.purchaseOrder = order;
        line.product = p;
        line.productName = p.name;
        line.quantity = c.quantity;
        line.unitPrice = p.getSalePrice();
        order.lines.add(line);
        order.subtotal = order.subtotal.add(line.getTotal());
        p.stock -= c.quantity;
        products.save(p);
      }
      if (couponCode != null && !couponCode.isBlank()) {
        var coupon =
            coupons
                .lockCode(couponCode.strip())
                .orElseThrow(() -> new IllegalArgumentException("Mã giảm giá không tồn tại"));
        // A shop coupon only applies to that shop. Other shop orders keep their normal price.
        if (coupon.shop == null || coupon.shop.id.equals(order.shop.id)) {
          var now = Instant.now();
          Rule.require(
              coupon.active
                  && !coupon.startsAt.isAfter(now)
                  && coupon.endsAt.isAfter(now)
                  && coupon.used < coupon.usageLimit,
              "Mã giảm giá hết hạn hoặc hết lượt");
          Rule.require(
              order.subtotal.compareTo(coupon.minOrder) >= 0,
              "Đơn chưa đạt giá trị tối thiểu cho mã " + coupon.code);
          if (coupon.kind.equals("SHIPPING"))
            order.shipping = order.shipping.subtract(coupon.maxDiscount).max(BigDecimal.ZERO);
          else
            order.discount =
                order
                    .subtotal
                    .multiply(BigDecimal.valueOf(coupon.percent))
                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                    .min(coupon.maxDiscount);
          order.couponCode = coupon.code;
          coupon.used++;
          coupons.save(coupon);
        }
      }
      order.total = order.subtotal.subtract(order.discount).add(order.shipping);
      orders.saveAndFlush(order);
      event(order, u, "Tạo đơn hàng");
      result.add(order);
    }
    if (buyProductId == null) carts.deleteByOwnerId(u.id);
    return result;
  }

  public PurchaseOrder read(String email, Long id) {
    var u = access.user(email);
    var o =
        orders.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn"));
    if (!access.canOrder(u, o))
      throw new AccessDeniedException("Đơn hàng không thuộc phạm vi của bạn");
    return o;
  }

  @Transactional
  public void assign(String email, Long id, Long shipperId) {
    var u = access.user(email);
    var o = orders.lock(id).orElseThrow();
    access.shop(u, o.shop);
    Rule.require(o.status == OrderStatus.CONFIRMED, "Chỉ phân công đơn đã xác nhận");
    var s = users.findById(shipperId).orElseThrow();
    Rule.require(s.role == Role.SHIPPER && s.enabled && !s.locked, "Shipper không hợp lệ");
    o.shipper = s;
    orders.save(o);
    event(o, u, "Phân công giao hàng cho " + s.name);
  }

  @Transactional
  public void transition(String email, Long id, OrderStatus target, String note) {
    var u = access.user(email);
    var o = orders.lock(id).orElseThrow();
    boolean buyer = o.buyer.id.equals(u.id);
    boolean manager = access.canShop(u, o.shop);
    boolean shipper = u.role == Role.SHIPPER && o.shipper != null && o.shipper.id.equals(u.id);
    boolean admin = u.role == Role.ADMIN;
    boolean allowed = false;
    switch (target) {
      case CONFIRMED -> {
        allowed = manager && o.status == OrderStatus.NEW;
        Rule.require(
            o.paymentMethod.equals("COD") || o.paymentState.equals("PAID"),
            "Cần xác nhận đã thanh toán trước khi xử lý đơn trả trước");
      }
      case PICKED_UP ->
          allowed = (shipper || admin) && o.status == OrderStatus.CONFIRMED && o.shipper != null;
      case SHIPPING -> allowed = (shipper || admin) && o.status == OrderStatus.PICKED_UP;
      case DELIVERED -> allowed = (shipper || admin) && o.status == OrderStatus.SHIPPING;
      case CANCELED -> {
        allowed =
            (buyer || manager)
                && (o.status == OrderStatus.NEW || o.status == OrderStatus.CONFIRMED);
        note = Rule.text(note, 5, 500, "Lý do hủy");
      }
      case RETURN_REQUESTED -> {
        allowed =
            buyer
                && o.status == OrderStatus.DELIVERED
                && o.deliveredAt != null
                && o.deliveredAt.plusSeconds(7 * 86400).isAfter(Instant.now());
        note = Rule.text(note, 10, 500, "Lý do trả hàng");
      }
      case RETURNED -> {
        allowed = manager && o.status == OrderStatus.RETURN_REQUESTED;
        note = Rule.text(note, 5, 500, "Xác nhận đã nhận lại hàng");
      }
      default -> allowed = false;
    }
    if (!allowed)
      throw new AccessDeniedException(
          "Bạn không có quyền chuyển trạng thái này hoặc trạng thái không hợp lệ");
    if (target == OrderStatus.CANCELED || target == OrderStatus.RETURNED) {
      for (var line : o.lines.stream().sorted(Comparator.comparing(x -> x.product.id)).toList()) {
        var p = lockProduct(line.product.id);
        p.stock += line.quantity;
        if (target == OrderStatus.RETURNED) p.sold = Math.max(0, p.sold - line.quantity);
        products.save(p);
      }
      if (o.paymentState.equals("PAID")) o.paymentState = "REFUND_PENDING";
      else if (!o.paymentState.equals("REFUNDED")) o.paymentState = "CANCELED";
    }
    if (target == OrderStatus.DELIVERED) {
      Rule.require(
          o.paymentMethod.equals("COD") || o.paymentState.equals("PAID"), "Đơn chưa thanh toán");
      o.deliveredAt = Instant.now();
      if (o.paymentMethod.equals("COD")) o.paymentState = "PAID";
      for (var line : o.lines.stream().sorted(Comparator.comparing(x -> x.product.id)).toList()) {
        var p = lockProduct(line.product.id);
        p.sold += line.quantity;
        products.save(p);
      }
    }
    o.status = target;
    orders.save(o);
    event(o, u, note == null || note.isBlank() ? target.label : Rule.text(note, 1, 500, "Ghi chú"));
  }

  @Transactional
  public void confirmReceived(String email, Long id) {
    var user = access.user(email);
    var order = orders.lock(id).orElseThrow();
    if (!order.buyer.id.equals(user.id))
      throw new AccessDeniedException("Chỉ người mua được xác nhận nhận hàng");
    Rule.require(order.status == OrderStatus.DELIVERED, "Shipper chưa xác nhận giao hàng thành công");
    if (order.receivedAt != null) return;
    order.receivedAt = Instant.now();
    orders.save(order);
    event(order, user, "Người mua xác nhận đã nhận hàng");
  }

  @Transactional
  public void refund(String email, Long id, String reference) {
    var u = access.user(email);
    access.admin(u);
    var o = orders.lock(id).orElseThrow();
    Rule.require(
        (o.status == OrderStatus.RETURNED || o.status == OrderStatus.CANCELED)
            && o.paymentState.equals("REFUND_PENDING"),
        "Đơn chưa đủ điều kiện hoàn tiền");
    o.refundReference = Rule.text(reference, 5, 180, "Mã chứng từ hoàn tiền");
    o.paymentState = "REFUNDED";
    o.status = OrderStatus.REFUNDED;
    orders.save(o);
    event(o, u, "Đã hoàn tiền thủ công. Chứng từ: " + o.refundReference);
  }

  private Product lockProduct(Long id) {
    var product = entityManager.find(Product.class, id);
    Rule.require(product != null, "Sản phẩm không tồn tại");
    // Refresh while acquiring the lock, avoiding a version check against the cart's old snapshot.
    entityManager.refresh(product, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
    return product;
  }

  private void event(PurchaseOrder order, UserAccount actor, String note) {
    var e = new OrderEvent();
    e.purchaseOrder = order;
    e.actor = actor.email;
    e.note = note;
    e.status = order.status;
    events.save(e);
    String message = "Đơn #" + order.id + " · " + order.status.label;
    publisher.publishEvent(new OrderNotifications.Event(order.buyer.email, message));
    publisher.publishEvent(new OrderNotifications.Event(order.shop.owner.email, message));
    if (order.shipper != null)
      publisher.publishEvent(new OrderNotifications.Event(order.shipper.email, message));
  }
}
