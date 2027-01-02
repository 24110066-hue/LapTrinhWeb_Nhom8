package vn.pcstore.service;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;

/** Pure, deterministic build planner. It never infers a performance rating from price. */
public final class BuildPlanner {
  private BuildPlanner() {}
  public enum Slot {
    CPU("Vi xử lý"), BOARD("Mainboard"), RAM("RAM"), SSD("Ổ SSD"),
    GPU("Card đồ họa"), PSU("Nguồn máy tính"), CASE("Vỏ case");
    public final String label;
    Slot(String label) { this.label = label; }
    public String getLabel() { return label; }
  }
  public record Part(long id, Slot slot, String name, String specs, BigDecimal price, int stock) {}
  public record Check(List<String> conflicts, List<String> notes, int knownMatches) {}
  public record Plan(List<Part> parts, BigDecimal total, List<Slot> missing, Check check) {
    public boolean complete() { return missing.isEmpty(); }
  }
  private static final Pattern SOCKET = Pattern.compile("\\b(am[2345]|lga\\s*\\d{3,4}|tr4|strx4|str5)\\b");
  private static final Pattern DDR = Pattern.compile("\\bddr\\s*[345]\\b");
  public static Slot slot(String category) {
    String c = ChatbotQuery.normalize(category).strip().replaceAll("\\s+", " ");
    return switch (c) {
      case "cpu", "vi xu ly", "bo vi xu ly", "cpu - bo vi xu ly" -> Slot.CPU;
      case "mainboard", "main", "bo mach chu", "mainboard - bo mach chu", "mainboard (bo mach chu)" -> Slot.BOARD;
      case "ram", "bo nho ram", "ram may tinh" -> Slot.RAM;
      case "ssd", "o cung ssd", "o ssd", "ssd nvme" -> Slot.SSD;
      case "card do hoa", "vga", "gpu", "card man hinh", "vga - card do hoa" -> Slot.GPU;
      case "psu", "nguon", "nguon may tinh", "nguon pc", "nguon (psu)", "nguon - psu" -> Slot.PSU;
      case "case", "vo case", "vo may tinh", "case may tinh", "thung may", "case - vo may tinh", "case (vo may tinh)" -> Slot.CASE;
      default -> null;
    };
  }
  // Only explicit type tokens, not guessed from model numbers. A set supports boards
  // with several advertised variants; ambiguity is not evidence of compatibility.
  private static String singleToken(Pattern pattern, String value) {
    var m = pattern.matcher(ChatbotQuery.normalize(value));
    Set<String> matches = new HashSet<>();
    while (m.find()) matches.add(m.group().replaceAll("\\s+", ""));
    return matches.size() == 1 ? matches.iterator().next() : "";
  }
  private static String socket(Part p) {
    return singleToken(SOCKET, p.name() + "\n" + p.specs());
  }
  private static String ddr(Part p) {
    return singleToken(DDR, p.name() + "\n" + p.specs());
  }
  public static Check check(Collection<Part> parts) {
    Map<Slot, Part> map = new EnumMap<>(Slot.class);
    for (Part p : parts) map.put(p.slot(), p);
    var bad = new ArrayList<String>();
    var notes = new ArrayList<String>();
    int ok = 0;
    if (map.containsKey(Slot.CPU) && map.containsKey(Slot.BOARD)) {
      String a = socket(map.get(Slot.CPU)), b = socket(map.get(Slot.BOARD));
      if (a.isEmpty() || b.isEmpty()) notes.add("Chưa đủ dữ liệu socket CPU/mainboard.");
      else if (!a.equals(b)) bad.add("Socket CPU (" + a.toUpperCase(Locale.ROOT) + ") khác mainboard (" + b.toUpperCase(Locale.ROOT) + ").");
      else { ok++; notes.add("Socket CPU/mainboard khớp: " + a.toUpperCase(Locale.ROOT)); }
    }
    if (map.containsKey(Slot.BOARD) && map.containsKey(Slot.RAM)) {
      String a = ddr(map.get(Slot.BOARD)), b = ddr(map.get(Slot.RAM));
      if (a.isEmpty() || b.isEmpty()) notes.add("Chưa đủ dữ liệu chuẩn DDR của mainboard/RAM.");
      else if (!a.equals(b)) bad.add("Chuẩn RAM " + b.toUpperCase(Locale.ROOT) + " khác mainboard " + a.toUpperCase(Locale.ROOT) + ".");
      else { ok++; notes.add("Chuẩn DDR khớp: " + a.toUpperCase(Locale.ROOT)); }
    }
    if (!parts.isEmpty()) notes.add("Cần kiểm tra thêm BIOS, công suất nguồn, đầu cấp điện, kích thước case/GPU, tản nhiệt và khe SSD. Không phải xác nhận tương thích toàn bộ.");
    return new Check(List.copyOf(bad), List.copyOf(notes), ok);
  }
  public static Plan evaluate(Collection<Part> selected) {
    Map<Slot, Part> map = new EnumMap<>(Slot.class);
    for (Part p : selected) {
      Rule.require(map.putIfAbsent(p.slot(), p) == null, "Chỉ chọn một sản phẩm cho mỗi nhóm linh kiện");
    }
    var missing = Arrays.stream(Slot.values()).filter(s -> !map.containsKey(s)).toList();
    var parts = List.copyOf(map.values());
    var total = parts.stream().map(Part::price).reduce(BigDecimal.ZERO, BigDecimal::add);
    return new Plan(parts, total, missing, check(parts));
  }
  public static BigDecimal budget(BigDecimal value) {
    Rule.require(value != null && value.signum() > 0 && value.compareTo(new BigDecimal("1000000000")) <= 0
        && value.stripTrailingZeros().scale() <= 0, "Ngân sách từ 1 đến 1.000.000.000 đồng (số nguyên)");
    return value;
  }
  public static String purpose(String value) {
    return Set.of("gaming", "office", "creator").contains(Objects.toString(value, "")) ? value : "gaming";
  }
  /**
   * Search the cheapest representative for each explicit socket/DDR group; for
   * independent slots the cheapest item dominates any more expensive candidate.
   * Favor complete affordable plans, then core slots for the chosen purpose,
   * then more confirmed token matches and lowest total. No made-up benchmark.
   */
  public static Plan recommend(Collection<Part> catalog, BigDecimal amount, String purpose) {
    budget(amount);
    Comparator<Part> byPrice = Comparator.comparing(Part::price).thenComparingLong(Part::id);
    Map<Slot, Map<String, Part>> groups = new EnumMap<>(Slot.class);
    for (Slot s : Slot.values()) groups.put(s, new LinkedHashMap<>());
    for (Part p : catalog.stream().filter(x -> x.stock() > 0 && x.price().signum() > 0
        && x.price().compareTo(amount) <= 0).sorted(byPrice).toList()) {
      String key = switch (p.slot()) {
        case CPU -> socket(p);
        case BOARD -> socket(p) + "/" + ddr(p);
        case RAM -> ddr(p);
        default -> "";
      };
      groups.get(p.slot()).putIfAbsent(key, p);
    }
    Slot[] order = "office".equals(purpose(purpose))
        ? new Slot[]{Slot.CPU, Slot.BOARD, Slot.RAM, Slot.SSD, Slot.PSU, Slot.CASE, Slot.GPU}
        : new Slot[]{Slot.CPU, Slot.BOARD, Slot.RAM, Slot.GPU, Slot.SSD, Slot.PSU, Slot.CASE};
    var best = new Best(evaluate(List.of()), order);
    search(order, 0, groups, new ArrayList<>(), BigDecimal.ZERO, amount, best);
    return best.plan;
  }
  private static final class Best {
    Plan plan; final Slot[] priority;
    Best(Plan plan, Slot[] priority) { this.plan = plan; this.priority = priority; }
    int priorityMask(Plan p) {
      int mask = 0;
      for (int i = 0; i < priority.length; i++)
        if (!p.missing().contains(priority[i])) mask |= 1 << (priority.length - i - 1);
      return mask;
    }
    void consider(Plan p) {
      int count = Integer.compare(p.parts().size(), plan.parts().size());
      if (count == 0) count = Integer.compare(priorityMask(p), priorityMask(plan));
      if (count == 0) count = Integer.compare(p.check().knownMatches(), plan.check().knownMatches());
      if (count == 0) count = plan.total().compareTo(p.total());
      if (count > 0) plan = p;
    }
  }
  private static void search(Slot[] order, int i, Map<Slot, Map<String, Part>> groups,
      List<Part> selected, BigDecimal cost, BigDecimal max, Best best) {
    if (selected.size() + order.length - i < best.plan.parts().size()) return;
    if (i == order.length) { best.consider(evaluate(selected)); return; }
    for (Part p : groups.get(order[i]).values()) {
      BigDecimal next = cost.add(p.price());
      if (next.compareTo(max) > 0) continue;
      selected.add(p);
      if (check(selected).conflicts().isEmpty()) search(order, i+1, groups, selected, next, max, best);
      selected.remove(selected.size()-1);
    }
    search(order, i+1, groups, selected, cost, max, best);
  }
}
