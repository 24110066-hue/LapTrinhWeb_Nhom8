package vn.pcstore.service;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;

@Service
@RequiredArgsConstructor
public class PaymentService {
  private final AccessService access;
  private final PurchaseOrderRepository orders;
  private final OrderEventRepository events;
  private final ApplicationEventPublisher publisher;

  @Value("${app.vnpay.tmn-code}")
  String tmn;

  @Value("${app.vnpay.hash-secret}")
  String secret;

  @Value("${app.vnpay.url}")
  String url;

  @Value("${app.base-url}")
  String baseUrl;

  public boolean enabled() {
    return !tmn.isBlank() && !secret.isBlank();
  }

  @Transactional
  public String link(String email, Long id, String ip) {
    Rule.require(enabled(), "Chưa cấu hình VNPAY sandbox");
    var u = access.user(email);
    var o = orders.lock(id).orElseThrow();
    Rule.require(o.buyer.id.equals(u.id), "Chỉ người mua được thanh toán");
    Rule.require(
        o.status == OrderStatus.NEW
            && o.paymentMethod.equals("VNPAY")
            && (o.paymentState.equals("PENDING") || o.paymentState.equals("FAILED")),
        "Đơn không còn chờ thanh toán");
    // Keep one immutable transaction reference; old signed callbacks remain reconcilable.
    if (o.paymentReference.isBlank())
      o.paymentReference = o.id + "T" + UUID.randomUUID().toString().replace("-", "");
    orders.save(o);
    var p = new TreeMap<String, String>();
    p.put("vnp_Version", "2.1.0");
    p.put("vnp_Command", "pay");
    p.put("vnp_TmnCode", tmn);
    p.put("vnp_Amount", o.total.multiply(BigDecimal.valueOf(100)).toBigIntegerExact().toString());
    p.put("vnp_CurrCode", "VND");
    p.put("vnp_TxnRef", o.paymentReference);
    p.put("vnp_OrderInfo", "Thanh toan PCSTORE " + o.id);
    p.put("vnp_OrderType", "other");
    p.put("vnp_Locale", "vn");
    p.put("vnp_ReturnUrl", baseUrl + "/payments/vnpay/return");
    p.put("vnp_IpAddr", ip);
    var now = ZonedDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    var fmt = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    p.put("vnp_CreateDate", fmt.format(now));
    p.put("vnp_ExpireDate", fmt.format(now.plusMinutes(15)));
    String query = canonical(p);
    return url + "?" + query + "&vnp_SecureHash=" + sign(query);
  }

  public String canonical(Map<String, String> fields) {
    return new TreeMap<>(fields)
        .entrySet().stream()
            .filter(
                e ->
                    e.getKey().startsWith("vnp_")
                        && !e.getKey().equals("vnp_SecureHash")
                        && !e.getKey().equals("vnp_SecureHashType")
                        && e.getValue() != null
                        && !e.getValue().isEmpty())
            .map(
                e ->
                    URLEncoder.encode(e.getKey(), StandardCharsets.US_ASCII)
                        + "="
                        + URLEncoder.encode(e.getValue(), StandardCharsets.US_ASCII))
            .collect(java.util.stream.Collectors.joining("&"));
  }

  public String sign(String data) {
    try {
      var mac = Mac.getInstance("HmacSHA512");
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
      return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  public boolean signatureValid(Map<String, String> p) {
    String signature = p.getOrDefault("vnp_SecureHash", "");
    return enabled()
        && tmn.equals(p.get("vnp_TmnCode"))
        && MessageDigest.isEqual(
            sign(canonical(p)).getBytes(StandardCharsets.US_ASCII),
            signature.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII));
  }

  @Transactional
  public Map<String, String> ipn(Map<String, String> p) {
    if (!signatureValid(p)) return result("97", "Invalid signature");
    String ref = p.getOrDefault("vnp_TxnRef", "");
    Long id;
    try {
      // Accept existing references as well as the new alphanumeric VNPAY references.
      id = Long.valueOf(ref.split("[-T]", 2)[0]);
    } catch (Exception e) {
      return result("01", "Order not found");
    }
    var found = orders.lock(id);
    if (found.isEmpty()) return result("01", "Order not found");
    var o = found.get();
    if (!ref.equals(o.paymentReference) || !o.paymentMethod.equals("VNPAY"))
      return result("01", "Order not found");
    try {
      if (new BigDecimal(p.get("vnp_Amount")).compareTo(o.total.multiply(BigDecimal.valueOf(100)))
          != 0) return result("04", "Invalid amount");
    } catch (Exception e) {
      return result("04", "Invalid amount");
    }
    if (Set.of("PAID", "REFUND_PENDING", "REFUNDED").contains(o.paymentState))
      return result("02", "Already confirmed");
    boolean success =
        "00".equals(p.get("vnp_ResponseCode")) && "00".equals(p.get("vnp_TransactionStatus"));
    if (success) o.paymentState = o.status == OrderStatus.CANCELED ? "REFUND_PENDING" : "PAID";
    else if (o.status != OrderStatus.CANCELED) o.paymentState = "FAILED";
    orders.save(o);
    var e = new OrderEvent();
    e.purchaseOrder = o;
    e.actor = "VNPAY IPN";
    e.status = o.status;
    e.note =
        "Kết quả thanh toán: "
            + o.paymentState
            + "; giao dịch "
            + p.getOrDefault("vnp_TransactionNo", "");
    events.save(e);
    publisher.publishEvent(
        new OrderNotifications.Event(
            o.buyer.email, "Đơn #" + o.id + " · Thanh toán " + o.paymentState));
    publisher.publishEvent(new OrderNotifications.Event(
        o.shop.owner.email, "Đơn #" + o.id + " · Thanh toán " + o.paymentState));
    return result("00", "Confirm success");
  }

  private Map<String, String> result(String code, String msg) {
    return Map.of("RspCode", code, "Message", msg);
  }
}
