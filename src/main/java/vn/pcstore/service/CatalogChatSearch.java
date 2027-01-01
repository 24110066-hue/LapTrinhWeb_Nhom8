package vn.pcstore.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Catalog matching independent of Spring and the LLM. Every request supplies a fresh
 * public catalog snapshot. Unknown categories/brands are searchable by their actual names.
 */
public final class CatalogChatSearch {
  private CatalogChatSearch() {}

  public record Item(Long id, String name, String brand, String sku, String category,
                     String shop, BigDecimal price, int discount, int stock, long sold, double rating) {
    public BigDecimal salePrice() {
      return price.multiply(BigDecimal.valueOf(100 - discount))
          .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    }
    public String searchable() {
      return canonical(String.join(" ", safe(name), safe(brand), safe(sku), safe(category),
          safe(shop), String.format("SP%06d", id)));
    }
  }

  public record Request(List<String> terms, BigDecimal budget, boolean askAvailability) {
    public Request { terms = List.copyOf(terms); }
    public boolean hasCriteria() { return !terms.isEmpty() || budget != null; }
  }

  public record Result(List<Item> items, boolean matchingOutOfStock, boolean matchingOverBudget) {}

  // Synonyms only. These do not constrain which category names can be searched.
  private static final Map<String, String> ALIASES = Map.ofEntries(
      Map.entry("card do hoa", "gpu"), Map.entry("vga", "gpu"), Map.entry("graphics card", "gpu"),
      Map.entry("bo mach chu", "mainboard"), Map.entry("main", "mainboard"), Map.entry("motherboard", "mainboard"),
      Map.entry("man hinh", "monitor"), Map.entry("ma hinh", "monitor"), Map.entry("display", "monitor"),
      Map.entry("tai nghe", "headset"), Map.entry("headphone", "headset"), Map.entry("headphones", "headset"),
      Map.entry("chuot", "mouse"), Map.entry("ban phim", "keyboard"),
      Map.entry("ghe gaming", "chair gaming"), Map.entry("ghe", "chair"),
      Map.entry("tay cam", "gamepad"), Map.entry("controller", "gamepad"),
      Map.entry("may tinh", "pc"), Map.entry("build pc", "pc"),
      Map.entry("bo xu ly", "cpu"), Map.entry("bo nho ram", "ram"),
      Map.entry("o cung", "storage"), Map.entry("o dia", "storage")
  );
  private static final List<Map.Entry<String,String>> ALIAS_ORDER = ALIASES.entrySet().stream()
      .sorted(Comparator.<Map.Entry<String,String>>comparingInt(x -> x.getKey().length()).reversed()
          .thenComparing(Map.Entry::getKey)).toList();
  private static final Set<String> STOP = Set.of(
      "toi", "minh", "em", "anh", "chi", "ban", "ad", "shop", "pcstore", "hay", "giup", "cho",
      "xin", "chao", "hello", "hi", "cam", "on", "tu", "van", "goi", "y", "tim", "kiem",
      "mua", "can", "muon", "san", "pham", "loai", "hang", "con", "het", "co", "khong", "nao",
      "gi", "the", "nay", "do", "day", "kia", "gia", "nhieu", "bao", "tien", "ngan", "sach",
      "duoi", "tren", "tam", "khoang", "da", "den", "re", "nhat", "tot", "hon", "thi", "sao",
      "nhe", "nha", "a", "oi", "voi", "va", "mot", "chiec", "cai", "bo", "de", "ve",
      "dang", "hien", "tai", "ton", "kho", "moi", "them", "nhap", "duoc", "lam", "dung", "su",
      "nhu", "ra", "xem", "biet", "ma", "vnd", "dong", "trieu", "nghin", "k", "tr", "giam",
      "khuyen", "mai", "sale", "hanh", "tat", "ca", "danh", "muc", "khach", "cua", "trong", "phai",
      "lieu", "vay", "bay", "gio", "nhung", "cac", "ten", "mau", "chuyen", "khi"
  );

  private static String safe(String s) { return Objects.toString(s, ""); }
  static String canonical(String text) {
    String s = ChatbotQuery.normalize(text)
        .replaceAll("[^a-z0-9]+", " ").strip()
        .replaceAll("\\b(rtx|gtx|rx)(?=\\d)", "$1 ")
        .replaceAll("(?<=\\d)\\s+(ti|super|xtx|xt|x3d|kf|f|gb|tb|hz|inch)\\b", "$1");
    for (var alias : ALIAS_ORDER)
      s = s.replaceAll("\\b" + Pattern.quote(alias.getKey()) + "\\b", alias.getValue());
    return s;
  }

  public static Request request(String message, String previous) {
    Request current = parse(message);
    if (!current.terms().isEmpty() || previous == null || previous.isBlank()) return current;
    String n = ChatbotQuery.normalize(message);
    // Only inherit for genuine follow-ups, not greetings or an unrelated conversation.
    if (current.budget() != null || n.matches(".*\\b(gia|con hang|het hang|ton kho|bao nhieu|thi sao|re hon)\\b.*")) {
      Request prior = parse(previous);
      return new Request(prior.terms(), current.budget() != null ? current.budget() : prior.budget(),
          current.askAvailability());
    }
    return current;
  }

  private static Request parse(String message) {
    ChatbotQuery legacy = ChatbotQuery.parse(message);
    String n = ChatbotQuery.normalize(message);
    String clean = canonical(ChatbotQuery.withoutMoney(n))
        .replaceAll("\\b(?:choi game|gaming tot|lam viec|hoc tap)\\b", " ");
    List<String> terms = Arrays.stream(clean.split("\\s+"))
        .filter(t -> !t.isBlank() && !STOP.contains(t)).distinct().toList();
    boolean availability = n.matches(".*\\b(con hang|het hang|ton kho|co san|co hang)\\b.*");
    return new Request(terms, legacy.budget(), availability);
  }

  public static Result find(Request request, Collection<Item> catalog) {
    if (!request.hasCriteria()) return new Result(List.of(), false, false);
    List<Item> matched = catalog.stream().filter(item -> matches(request, item)).toList();
    boolean out = matched.stream().anyMatch(x -> x.stock() <= 0
        && (request.budget() == null || x.salePrice().compareTo(request.budget()) <= 0));
    boolean over = request.budget() != null && matched.stream().anyMatch(x ->
        x.stock() > 0 && x.salePrice().compareTo(request.budget()) > 0);
    List<Item> items = matched.stream().filter(x -> x.stock() > 0)
        .filter(x -> request.budget() == null || x.salePrice().compareTo(request.budget()) <= 0)
        .sorted(Comparator.<Item>comparingInt(x -> relevance(request, x)).reversed()
            .thenComparing(Comparator.comparingLong(Item::sold).reversed())
            .thenComparing(Comparator.comparingDouble(Item::rating).reversed())
            .thenComparing(Item::salePrice).thenComparing(Item::id))
        .limit(5).toList();
    return new Result(items, out, over);
  }

  private static boolean matches(Request q, Item item) {
    Set<String> words = new HashSet<>(Arrays.asList(item.searchable().split(" ")));
    if (words.contains("ssd") || words.contains("hdd") || words.contains("nvme")) words.add("storage");
    return q.terms().stream().allMatch(words::contains);
  }

  private static int relevance(Request q, Item item) {
    String name = canonical(item.name());
    String terms = String.join(" ", q.terms());
    if (terms.isEmpty()) return 0;
    if (name.equals(terms)) return 100;
    if ((" " + name + " ").contains(" " + terms + " ")) return 50;
    Set<String> words = new HashSet<>(Arrays.asList(name.split(" ")));
    return (int) q.terms().stream().filter(words::contains).count();
  }
}
