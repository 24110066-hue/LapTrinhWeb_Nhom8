package vn.pcstore.web;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component("fmt")
public class Format {
  public String money(BigDecimal n) {
    return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
            .format(n == null ? BigDecimal.ZERO : n)
        + " ₫";
  }

  public String date(Instant i) {
    return i == null
        ? "—"
        : DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"))
            .format(i);
  }

  public String rating(double r) {
    return String.format(Locale.ROOT, "%.1f", r);
  }
}
