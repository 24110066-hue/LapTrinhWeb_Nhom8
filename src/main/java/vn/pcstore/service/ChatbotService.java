package vn.pcstore.service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vn.pcstore.repository.ProductRepository;

@Service
@RequiredArgsConstructor
public class ChatbotService {
  private final ProductRepository products;
  private final OllamaChatClient ollama;
  private final ShoppingToolsService tools;

  // DTOs are explicitly allowlisted: never serialize an entity, shop owner, user, or order.
  public record Suggestion(Long id, String name, String shop, BigDecimal price, int stock) {}
  public record Reply(String mode, String answer, List<Suggestion> products, BigDecimal buildBudget, String buildPurpose) {
    public Reply(String mode, String answer, List<Suggestion> products) {
      this(mode, answer, products, null, null);
    }
  }

  public Reply reply(String message, String previousMessage) {
    String q = Rule.text(message, 1, 500, "Câu hỏi");
    String previous = Objects.toString(previousMessage, "").strip();
    Rule.require(previous.length() <= 500, "Ngữ cảnh tối đa 500 ký tự");
    String n = ChatbotQuery.normalize(q);
    String faq = faq(n);
    if (faq != null) return new Reply("faq", faq, List.of());

    String prior = ChatbotQuery.normalize(previous);
    if (asksBuild(n) || (asksBuild(prior) && buildBudgetFollowUp(q))) {
      var amount = ChatbotQuery.parse(q).budget();
      if (amount == null) return new Reply("build", "Bạn dự định chi bao nhiêu cho bộ PC? Ví dụ: Build PC gaming 20 triệu. Hoặc mở trang Build PC để tự chọn.", List.of());
      return buildReply(amount, n + " " + ChatbotQuery.normalize(previous));
    }

    // Product lookup is authoritative Java/DB output. Do not ask a small LLM to
    // decide prices, inventory, or whether the matching product actually exists.
    var request = CatalogChatSearch.request(q, previous);
    if (isGeneralAdvice(n)) {
      String instructions = """
          Bạn là trợ lý kiến thức chung về máy tính, phụ kiện và linh kiện PC.
          Trả lời ngắn gọn bằng tiếng Việt. Chỉ nói kiến thức kỹ thuật chung.
          Bạn KHÔNG được biết dữ liệu cửa hàng: không khẳng định có/hết hàng,
          không đưa giá, khuyến mãi, SKU, shop, bảo hành hay đơn hàng của PCStore.
          Nếu khách muốn tra cứu sản phẩm thực tế, mời họ hỏi tên sản phẩm/danh mục.
          Không yêu cầu thông tin cá nhân, mật khẩu hoặc OTP.
          """;
      var ai = ollama.answer(instructions, q);
      return new Reply(ai.isPresent() ? "ai" : "offline",
          ai.orElse("Bạn muốn tư vấn cách chọn sản phẩm nào? Hãy nhập tên linh kiện hoặc phụ kiện để tra cứu giá và tồn kho thực tế."),
          List.of());
    }
    if (!request.hasCriteria()) {
      return new Reply("catalog", "Chào bạn! Bạn có thể hỏi tên sản phẩm, hãng, mã sản phẩm hoặc danh mục bất kỳ đang bán tại PCStore, ví dụ chuột Razer, ghế gaming, màn hình dưới 3 triệu, tai nghe. Giá và tồn kho được tra cứu từ hệ thống mỗi lần hỏi.", List.of());
    }
    // A fresh DB query for every product question, including after a vendor commits a change.
    // Scan lightweight rows without a pre-limit: normalize Vietnamese and rank before taking 5.
    var catalog = products.chatbotCatalog().stream().map(p -> new CatalogChatSearch.Item(
        p.getId(), p.getName(), p.getBrand(), p.getSku(), p.getCategoryName(),
        p.getShopName(), p.getPrice(), p.getDiscountPercent(), p.getStock(),
        p.getSold(), p.getRating())).toList();
    var found = CatalogChatSearch.find(request, catalog);
    var result = found.items().stream()
        .map(p -> new Suggestion(p.id(), p.name(), p.shop(), p.salePrice(), p.stock())).toList();
    return new Reply("catalog", catalogAnswer(request, found, result), result);
  }

  private boolean asksBuild(String q) {
    return q.matches(".*\\b(build pc|lap pc|rap pc|lap may tinh|tu lap pc|xay dung cau hinh|lap cau hinh|cau hinh pc|goi y cau hinh|tu van cau hinh)\\b.*");
  }

  private boolean buildBudgetFollowUp(String q) {
    if (ChatbotQuery.parse(q).budget() == null) return false;
    String remaining = ChatbotQuery.withoutMoney(q)
        .replaceAll("\\b(toi co|ngan sach|duoi|toi da|khoang|tang len|giam con|thi sao|thoi|dong|vnd)\\b", "")
        .replaceAll("[\\s.,!?]+", "");
    return remaining.isEmpty();
  }

  private Reply buildReply(BigDecimal amount, String question) {
    // Prices are determined by live catalog data and a deterministic budget/compatibility planner.
    // Ollama is not asked to fabricate parts, prices, compatibility or benchmarks.
    String purpose = question.matches(".*\\b(van phong|office)\\b.*") ? "office"
        : question.matches(".*\\b(do hoa|creator|render|edit video)\\b.*") ? "creator" : "gaming";
    amount = BuildPlanner.budget(amount);
    var view = tools.build(List.of(), amount, purpose, true);
    var plan = view.plan();
    var result = view.selected().stream()
        .map(p -> new Suggestion(p.id, p.name, p.shop.name, p.getSalePrice(), p.stock)).toList();
    var summary = new StringBuilder("Gợi ý tiết kiệm theo ngân sách ").append(money(amount))
        .append(": ").append(result.size()).append("/7 nhóm linh kiện, tổng ").append(money(plan.total()))
        .append(" (chưa gồm phí giao, voucher và phụ kiện bổ sung).");
    if (!plan.complete()) summary.append(" Còn thiếu: ").append(String.join(", ",
        plan.missing().stream().map(BuildPlanner.Slot::getLabel).toList())).append(". Chưa phải bộ PC hoàn chỉnh.");
    else summary.append(" Đã chọn đủ 7 nhóm cơ bản, cần xác minh thông số trước khi lắp.");
    summary.append(" ").append(String.join(" ", plan.check().notes()));
    if (result.isEmpty()) summary.append(" Chưa có linh kiện phù hợp với ngân sách.");
    return new Reply("build", summary.toString(), result, amount, purpose);
  }

  private boolean isGeneralAdvice(String q) {
    // A catalog question must never be delegated to the LLM, even when it contains "tư vấn".
    if (q.matches(".*\\b(gia|bao nhieu|con hang|co hang|het hang|ton kho|ngan sach|duoi|trieu|mua o dau)\\b.*"))
      return false;
    return q.matches(".*\\b(cach chon|la gi|giai thich|nguyen ly|cach ve sinh|cach bao quan|khac nhau)\\b.*");
  }

  private String catalogAnswer(CatalogChatSearch.Request request, CatalogChatSearch.Result found,
                               List<Suggestion> result) {
    String budget = request.budget() == null ? "" : " trong ngân sách " + money(request.budget());
    if (result.isEmpty()) {
      if (found.matchingOutOfStock())
        return "Có sản phẩm khớp yêu cầu" + budget + " nhưng hiện không còn hàng. Bạn có thể đổi model hoặc xem danh mục.";
      if (found.matchingOverBudget())
        return "Có sản phẩm khớp tên/danh mục nhưng chưa có sản phẩm còn hàng trong ngân sách này.";
      return "Chưa tìm thấy sản phẩm công khai khớp yêu cầu" + budget
          + ". Bạn thử tên chính xác, thương hiệu, mã sản phẩm hoặc danh mục nhé.";
    }
    if (result.size() == 1) {
      var p = result.get(0);
      return p.name() + " hiện còn " + p.stock() + " sản phẩm tại " + p.shop()
          + ", giá bán " + money(p.price()) + ". Xem chi tiết ở thẻ bên dưới.";
    }
    return "Mình tìm thấy " + result.size() + " gợi ý còn hàng" + budget
        + " (tối đa 5 kết quả mỗi lần). Giá bán và tồn kho lấy trực tiếp từ PCStore ở các thẻ bên dưới.";
  }

  private String money(BigDecimal amount) {
    return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(amount) + " ₫";
  }

  private String faq(String q) {
    if (q.contains("otp") || q.contains("quen mat khau") || q.contains("dang ky tai khoan"))
      return "Bạn có thể đăng ký hoặc chọn Quên mật khẩu ở trang đăng nhập. Mã OTP được gửi qua email khi SMTP đã cấu hình, có hiệu lực 10 phút. Không chia sẻ mã OTP hoặc mật khẩu trong chatbot.";
    if (q.contains("don hang") || q.contains("huy don") || q.contains("tra hang") || q.contains("hoan tien") || q.contains("giao hang"))
      return "Đăng nhập và mở Đơn mua của tôi để xem trạng thái đơn. Bạn có thể chọn đơn đã giao để xác nhận nhận hàng hoặc yêu cầu trả hàng theo điều kiện hệ thống. Chatbot không truy cập thông tin đơn hàng riêng tư.";
    if (q.contains("thanh toan") || q.matches(".*\\b(cod|vnpay)\\b.*"))
      return "PCStore hỗ trợ thanh toán khi nhận hàng (COD) và VNPAY sandbox khi đã cấu hình. Hãy thêm sản phẩm vào giỏ, chọn địa chỉ, nhà vận chuyển và phương thức thanh toán rồi đặt hàng.";
    if (q.contains("ma giam gia") || q.contains("voucher") || q.contains("coupon"))
      return "Ở giỏ hàng hoặc Mua ngay, bạn có thể chọn mã giảm giá đủ điều kiện. Mã có hạn sử dụng, số lượt, đơn tối thiểu và phạm vi shop; giá trị giảm được kiểm tra lại khi đặt đơn.";
    if (q.contains("bao hanh"))
      return "Chính sách bảo hành phụ thuộc sản phẩm và cửa hàng. Hãy mở chi tiết sản phẩm để kiểm tra thông tin liên hệ shop, xác nhận chính sách cụ thể trước khi mua.";
    return null;
  }
}
