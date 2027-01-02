package vn.pcstore.service;

import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReceiptService {
  private final OrderService orders;
  private final AccessService access;

  @Transactional(readOnly=true)
  public byte[] pdf(String email, Long id) throws IOException {
    var o = orders.read(email, id);
    var u = access.user(email);
    // Shippers can view assigned orders, but do not need downloadable billing documents.
    if (!o.buyer.id.equals(u.id) && !access.canShop(u, o.shop))
      throw new AccessDeniedException("Chỉ người mua hoặc quản lý cửa hàng được tải phiếu");
    String date = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
        .withZone(ZoneId.of("Asia/Ho_Chi_Minh")).format(o.createdAt);
    return ReceiptPdf.render(new ReceiptPdf.Receipt(o.id, date, o.shop.name, o.addressSnapshot,
        o.status.label, o.getPaymentMethodLabel(), o.getPaymentStateLabel(),
        o.lines.stream().map(l -> new ReceiptPdf.Line(l.productName, l.quantity, l.unitPrice, l.getTotal())).toList(),
        o.subtotal, o.discount, o.shipping, o.total, o.couponCode));
  }
}
