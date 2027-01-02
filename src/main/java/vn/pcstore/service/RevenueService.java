package vn.pcstore.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.*;

@Service
public class RevenueService {
  private final ManagementService management;

  public RevenueService(ManagementService management) {
    this.management = management;
  }
  private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

  public record Row(LocalDate day, long count, BigDecimal goods, BigDecimal discount,
                    BigDecimal fee, BigDecimal net) {}

  public record Totals(long count, BigDecimal goods, BigDecimal discount, BigDecimal shipping,
                       BigDecimal fee, BigDecimal net) {
    public BigDecimal getAfterDiscount() { return goods.subtract(discount); }
    public BigDecimal getAverageOrder() {
      return count == 0 ? BigDecimal.ZERO
          : getAfterDiscount().divide(BigDecimal.valueOf(count), 0, RoundingMode.HALF_UP);
    }
  }

  public record Report(LocalDate from, LocalDate to, List<Row> rows, BigDecimal net,
                       Totals totals, List<Row> daily) {}

  public record TopProduct(Long id, String name, String shop, long quantity) {}
  public record Analytics(Report report, Report previous, BigDecimal growthPercent,
                          List<TopProduct> topProducts, LocalDate today) {}

  public static boolean recognized(PurchaseOrder o) {
    return o.status == OrderStatus.DELIVERED && o.deliveredAt != null
        && "PAID".equals(o.paymentState);
  }

  private static LocalDate deliveryDay(PurchaseOrder o) {
    return o.deliveredAt.atZone(ZONE).toLocalDate();
  }

  private static final class Sum {
    long count;
    BigDecimal goods = BigDecimal.ZERO, discount = BigDecimal.ZERO,
        shipping = BigDecimal.ZERO, fee = BigDecimal.ZERO, net = BigDecimal.ZERO;
    void add(PurchaseOrder o) {
      count++;
      goods = goods.add(o.subtotal);
      discount = discount.add(o.discount);
      shipping = shipping.add(o.shipping);
      // The snapshot rate and per-order HALF_UP rounding are authoritative.
      fee = fee.add(o.getPlatformFee());
      net = net.add(o.getShopRevenue());
    }
    Row row(LocalDate date) { return new Row(date, count, goods, discount, fee, net); }
    Totals totals() { return new Totals(count, goods, discount, shipping, fee, net); }
  }

  @Transactional(readOnly = true)
  public Report report(UserAccount user, LocalDate from, LocalDate to) {
    if (!Set.of(Role.VENDOR, Role.MANAGER, Role.ADMIN).contains(user.role))
      throw new AccessDeniedException("Chỉ Vendor, Manager hoặc Admin được xem doanh thu");
    var range = range(from, to);
    return summarize(management.scopeOrders(user).stream().filter(RevenueService::recognized).toList(),
        range.start(), range.end());
  }

  private record Range(LocalDate start, LocalDate end, LocalDate today) {}

  private Range range(LocalDate from, LocalDate to) {
    LocalDate today = LocalDate.now(ZONE);
    LocalDate end = to == null ? today : to;
    LocalDate start = from == null ? end.withDayOfMonth(1) : from;
    Rule.require(!start.isAfter(end) && !start.plusDays(365).isBefore(end),
        "Khoảng báo cáo từ 1 đến 366 ngày");

    return new Range(start, end, today);
  }

  // Package-private: caller supplies the already-authorized snapshot from ManagementService.
  Analytics analyze(List<PurchaseOrder> scoped, LocalDate from, LocalDate to) {
    var range = range(from, to);
    LocalDate start = range.start(), end = range.end(), today = range.today();
    var recognized = scoped.stream().filter(RevenueService::recognized).toList();
    Report current = summarize(recognized, start, end);
    long length = ChronoUnit.DAYS.between(start, end) + 1;
    Report previous = summarize(recognized, start.minusDays(length), start.minusDays(1));
    BigDecimal growth = previous.net().signum() == 0 ? null
        : current.net().subtract(previous.net()).multiply(BigDecimal.valueOf(100))
            .divide(previous.net(), 1, RoundingMode.HALF_UP);

    // Product.sold can include seed data and pending returns. Rank only recognized order lines.
    var top = new HashMap<Long, TopProduct>();
    for (var o : recognized) {
      LocalDate day = deliveryDay(o);
      if (day.isBefore(start) || day.isAfter(end)) continue;
      for (var line : o.lines) {
        if (line.product == null || line.product.id == null || line.quantity <= 0) continue;
        top.merge(line.product.id,
            new TopProduct(line.product.id, line.product.name, o.shop.name, line.quantity),
            (a, b) -> new TopProduct(a.id(), a.name(), a.shop(), a.quantity() + b.quantity()));
      }
    }
    var ranking = top.values().stream()
        .sorted(Comparator.comparingLong(TopProduct::quantity).reversed()
            .thenComparing(TopProduct::id)).limit(5).toList();
    return new Analytics(current, previous, growth, ranking, today);
  }

  private Report summarize(List<PurchaseOrder> recognized, LocalDate start, LocalDate end) {
    var days = new TreeMap<LocalDate, Sum>();
    var total = new Sum();
    for (var o : recognized) {
      LocalDate day = deliveryDay(o);
      if (day.isBefore(start) || day.isAfter(end)) continue;
      days.computeIfAbsent(day, k -> new Sum()).add(o);
      total.add(o);
    }
    var rows = days.entrySet().stream().map(e -> e.getValue().row(e.getKey())).toList();
    var daily = new ArrayList<Row>();
    for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1))
      daily.add(days.getOrDefault(date, new Sum()).row(date));
    return new Report(start, end, rows, total.net, total.totals(), List.copyOf(daily));
  }

  public String csv(Report report) {
    var result = new StringBuilder("\uFEFFNgay,So_don,Tien_hang,Giam_gia,Chiet_khau,Doanh_thu_shop\r\n");
    for (var r : report.rows()) result.append(r.day()).append(',').append(r.count())
        .append(',').append(r.goods().toPlainString()).append(',').append(r.discount().toPlainString())
        .append(',').append(r.fee().toPlainString()).append(',').append(r.net().toPlainString()).append("\r\n");
    return result.toString();
  }
}
