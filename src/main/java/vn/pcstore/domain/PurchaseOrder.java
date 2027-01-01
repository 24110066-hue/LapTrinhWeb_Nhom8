package vn.pcstore.domain;

import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "pc_purchase_order")
@Getter
@Setter
@NoArgsConstructor
public class PurchaseOrder extends BaseEntity {
  @Column(nullable = false, unique = true)
  public String checkoutKey;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public UserAccount buyer;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  public Shop shop;

  @ManyToOne(fetch = FetchType.EAGER)
  public UserAccount shipper;

  @ManyToOne(fetch = FetchType.EAGER)
  public Carrier carrier;

  @Column(length = 1000)
  public String addressSnapshot;

  @Enumerated(EnumType.STRING)
  public OrderStatus status = OrderStatus.NEW;

  public String paymentMethod = "COD";
  public String paymentState = "PENDING";
  public String paymentReference = "";
  public String refundReference = "";
  public String couponCode = "";



  @Column(precision = 15, scale = 0)
  public BigDecimal subtotal = BigDecimal.ZERO;

  @Column(precision = 15, scale = 0)
  public BigDecimal discount = BigDecimal.ZERO;

  @Column(precision = 15, scale = 0)
  public BigDecimal shipping = BigDecimal.ZERO;

  @Column(precision = 15, scale = 0)
  public BigDecimal total = BigDecimal.ZERO;

  @Column(precision = 5, scale = 2)
  public BigDecimal commissionRate = BigDecimal.ZERO;

  public Instant createdAt = Instant.now();
  public Instant deliveredAt;
  public Instant receivedAt;

  @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
  @OrderBy("id ASC")
  public List<OrderLine> lines = new ArrayList<>();

  public String getPaymentMethodLabel() {
    return switch (paymentMethod) {
      case "COD" -> "COD — thanh toán khi nhận hàng";
      case "VNPAY" -> "VNPAY";
      default -> "Phương thức cũ (đã ngừng hỗ trợ)";
    };
  }

  public String getPaymentStateLabel() {
    return switch (paymentState) {
      case "PENDING" -> "Chờ thanh toán";
      case "PAID" -> "Đã thanh toán";
      case "FAILED" -> "Thanh toán thất bại";
      case "CANCELED" -> "Đã hủy";
      case "REFUND_PENDING" -> "Chờ hoàn tiền";
      case "REFUNDED" -> "Đã hoàn tiền";
      default -> "Cần kiểm tra thanh toán";
    };
  }

  public BigDecimal getPlatformFee() {
    return subtotal
        .subtract(discount)
        .max(BigDecimal.ZERO)
        .multiply(commissionRate)
        .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
  }

  public BigDecimal getShopRevenue() {
    return subtotal.subtract(discount).subtract(getPlatformFee());
  }
}
