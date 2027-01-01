package vn.pcstore.service;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import vn.pcstore.domain.*;

@Service
@RequiredArgsConstructor
public class RevenueService {
  private final ManagementService management;
  private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

  public record Row(LocalDate day, long count, BigDecimal goods, BigDecimal discount,
                    BigDecimal fee, BigDecimal net) {}

  public record Report(LocalDate from, LocalDate to, List<Row> rows, BigDecimal net) {}

  public Report report(UserAccount user, LocalDate from, LocalDate to) {
    if (!Set.of(Role.VENDOR, Role.MANAGER, Role.ADMIN).contains(user.role))
      throw new AccessDeniedException("Chỉ Vendor, Manager hoặc Admin được xem doanh thu");
    LocalDate end = to == null ? LocalDate.now(ZONE) : to;
    LocalDate start = from == null ? end.withDayOfMonth(1) : from;
    Rule.require(!start.isAfter(end) && !start.plusDays(365).isBefore(end),
        "Khoảng báo cáo từ 1 đến 366 ngày");
    var days = new TreeMap<LocalDate, List<PurchaseOrder>>();
    for (var o : management.scopeOrders(user)) {
      if (o.status != OrderStatus.DELIVERED || o.deliveredAt == null) continue;
      LocalDate day = o.deliveredAt.atZone(ZONE).toLocalDate();
      if (!day.isBefore(start) && !day.isAfter(end))
        days.computeIfAbsent(day, k -> new ArrayList<>()).add(o);
    }
    var rows = new ArrayList<Row>();
    for (var entry : days.entrySet()) {
      BigDecimal goods = BigDecimal.ZERO, discount = BigDecimal.ZERO;
      BigDecimal fee = BigDecimal.ZERO, net = BigDecimal.ZERO;
      for (var o : entry.getValue()) {
        goods = goods.add(o.subtotal);
        discount = discount.add(o.discount);
        fee = fee.add(o.getPlatformFee());
        net = net.add(o.getShopRevenue());
      }
      rows.add(new Row(entry.getKey(), entry.getValue().size(), goods, discount, fee, net));
    }
    return new Report(start, end, List.copyOf(rows),
        rows.stream().map(Row::net).reduce(BigDecimal.ZERO, BigDecimal::add));
  }

  public String csv(Report report) {
    var result = new StringBuilder("\uFEFFNgay,So_don,Tien_hang,Giam_gia,Chiet_khau,Doanh_thu_shop\r\n");
    for (var r : report.rows()) result.append(r.day()).append(',').append(r.count())
        .append(',').append(r.goods().toPlainString()).append(',').append(r.discount().toPlainString())
        .append(',').append(r.fee().toPlainString()).append(',').append(r.net().toPlainString()).append("\r\n");
    return result.toString();
  }
}
