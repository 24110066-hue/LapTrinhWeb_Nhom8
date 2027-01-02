package vn.pcstore.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import vn.pcstore.domain.*;

class DashboardRevenueTests {
  private final ManagementService management = mock(ManagementService.class);
  private final RevenueService service = new RevenueService(management);
  private final LocalDate day = LocalDate.of(2026, 12, 20);

  private PurchaseOrder order(String goods, String discount, String shipping, String rate, Instant delivered) {
    var o = new PurchaseOrder();
    o.status = OrderStatus.DELIVERED;
    o.paymentState = "PAID";
    o.deliveredAt = delivered;
    o.subtotal = new BigDecimal(goods);
    o.discount = new BigDecimal(discount);
    o.shipping = new BigDecimal(shipping);
    o.commissionRate = new BigDecimal(rate);
    o.shop = new Shop();
    o.shop.name = "Test shop";
    return o;
  }
  private Instant at(LocalDate date) { return date.atStartOfDay(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant(); }
  private void amount(String expected, BigDecimal actual) {
    assertEquals(0, new BigDecimal(expected).compareTo(actual));
  }
  private void line(PurchaseOrder o, Product p, int qty) {
    var l = new OrderLine(); l.product = p; l.quantity = qty; o.lines.add(l);
  }

  @Test void exactMoneyAndPerOrderRounding() {
    var a = order("1000000","100000","30000","5",at(day));
    var b = order("10","0","0","5",at(day));
    var c = order("10","0","0","5",at(day));
    var d = order("500000","50000","0","7.5",at(day));
    var r = service.analyze(List.of(a,b,c,d), day, day).report();
    amount("1500020",r.totals().goods());
    amount("150000",r.totals().discount());
    amount("1350020",r.totals().getAfterDiscount());
    amount("30000",r.totals().shipping());
    amount("78752",r.totals().fee());
    amount("1271268",r.net());
    amount("337505",r.totals().getAverageOrder());
    assertEquals(4,r.totals().count());
    assertTrue(service.csv(r).contains("2026-12-20,4,1500020,150000,78752,1271268"));
    amount("1271268",r.rows().get(0).net());
  }

  @Test void vietnamDayBoundaryAndExcludedStates() {
    var good = order("100","0","0","0",at(day));
    var last = order("200","0","0","0",at(day.plusDays(1)).minusNanos(1));
    var before = order("300","0","0","0",at(day).minusSeconds(1));
    var after = order("400","0","0","0",at(day.plusDays(1)));
    var pending = order("500","0","0","0",at(day)); pending.paymentState = "PENDING";
    var missing = order("600","0","0","0",null);
    var list = new ArrayList<>(List.of(good,last,before,after,pending,missing));
    for (var status : OrderStatus.values()) {
      if (status == OrderStatus.DELIVERED) continue;
      var o = order("999","0","0","0",at(day)); o.status = status; list.add(o);
    }
    var a = service.analyze(list,day,day);
    amount("300",a.report().net()); assertEquals(2,a.report().totals().count());
    amount("300",a.previous().net()); amount("0",a.growthPercent());
    assertEquals(day,a.report().rows().get(0).day());
  }

  @Test void topUsesOrderLinesAndZeroDaysAndZeroBaseline() {
    var a = order("100","0","0","0",at(day));
    var b = order("200","0","0","0",at(day.plusDays(2)));
    var returned = order("1000","0","0","0",at(day)); returned.status=OrderStatus.RETURN_REQUESTED;
    var p = new Product(); p.id=1L; p.name="Mouse"; p.sold=999;
    var q = new Product(); q.id=2L; q.name="Monitor"; q.sold=0;
    line(a,p,1); line(b,q,3); line(b,p,1); line(returned,p,100);
    var result = service.analyze(List.of(a,b,returned),day,day.plusDays(2));
    assertNull(result.growthPercent());
    assertEquals(3,result.report().daily().size());
    amount("0",result.report().daily().get(1).net());
    assertEquals(List.of(2L,1L),result.topProducts().stream().map(RevenueService.TopProduct::id).toList());
    assertEquals(2,result.topProducts().get(1).quantity());
  }

  @Test void previousPeriodSameLengthAndGrowth() {
    var a = order("150","0","0","0",at(day));
    var b = order("100","0","0","0",at(day.minusDays(2)));
    var r = service.analyze(List.of(a,b),day,day.plusDays(1));
    assertEquals(day.minusDays(2),r.previous().from());
    assertEquals(day.minusDays(1),r.previous().to());
    amount("50.0",r.growthPercent());
  }

  @Test void reportScopesAndRejectsUnauthorizedAndInvalidRanges() {
    var vendor = new UserAccount(); vendor.role = Role.VENDOR;
    var user = new UserAccount(); user.role = Role.USER;
    when(management.scopeOrders(vendor)).thenReturn(List.of(order("100","0","0","0",at(day))));
    amount("100",service.report(vendor,day,day).net());
    verify(management).scopeOrders(vendor);
    assertThrows(AccessDeniedException.class,()->service.report(user,day,day));
    assertThrows(IllegalArgumentException.class,()->service.report(vendor,day,day.minusDays(1)));
    assertThrows(IllegalArgumentException.class,()->service.report(vendor,day,day.plusDays(366)));
    assertEquals(366,service.analyze(List.of(),day,day.plusDays(365)).report().daily().size());
  }
}
