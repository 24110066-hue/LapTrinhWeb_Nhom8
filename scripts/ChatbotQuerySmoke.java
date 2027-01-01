import java.math.BigDecimal;
import vn.pcstore.service.ChatbotQuery;

public final class ChatbotQuerySmoke {
  private static int count;
  static void check(boolean value, String label) {
    if (!value) throw new AssertionError(label);
    System.out.println("PASS " + label);
    count++;
  }
  static boolean budget(String message, String amount) {
    var q = ChatbotQuery.parse(message);
    return q.budget() != null && q.budget().compareTo(new BigDecimal(amount)) == 0;
  }
  public static void main(String[] args) {
    check(budget("VGA dưới 8 triệu", "8000000"), "Vietnamese million budget");
    check(budget("PC 15.5 triệu", "15500000"), "decimal million");
    check(budget("GPU 8tr5", "8500000"), "compact million");
    check(budget("PC 20.000.000 đồng", "20000000"), "grouped VND");
    check(budget("SSD dưới 500k", "500000"), "thousand budget");
    check(ChatbotQuery.parse("RTX4060 Ti").models().contains("4060ti"), "compact GPU model");
    check(ChatbotQuery.parse("RTX 4060 Ti").matches("GeForce RTX 4060 Ti", "", ""), "exact Ti match");
    check(!ChatbotQuery.parse("RTX 4060 Ti").matches("GeForce RTX 4060", "", ""), "no false Ti match");
    check(!ChatbotQuery.parse("RTX 9999").matches("GeForce RTX 4060", "", ""), "no fake product");
    check(ChatbotQuery.parse("PC gaming dưới 20 triệu").category().equals("PC Gaming"), "PC intent");
    check(ChatbotQuery.parse("mainboard B650M").models().contains("b650m"), "board model");
    check(ChatbotQuery.parse("Dưới 8 triệu").withPrevious(ChatbotQuery.parse("Card đồ họa"))
        .category().equals("Card đồ họa"), "follow-up intent");
    check(!ChatbotQuery.parse("Xin chào").asksProducts(), "clarify generic intent");
    System.out.println("PASS " + count + "/" + count + " parser checks");
  }
}
