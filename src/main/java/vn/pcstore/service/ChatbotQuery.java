package vn.pcstore.service;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/** Small, deterministic intent parser shared by AI and offline catalog search. */
public record ChatbotQuery(String category, BigDecimal budget, List<String> models, String brand) {
  private static final Pattern MONEY = Pattern.compile(
      "(?<![a-z0-9])(\\d{1,3}(?:[.,]\\d{1,2})?)\\s*(?:trieu|tr)(?![a-z])(?:\\s*([0-9]))?"
          + "|(?<![a-z0-9])(\\d{1,3}(?:[.,]\\d{3}){1,}|\\d{6,10})(?:\\s*(?:vnd|dong|d))?(?![a-z0-9])"
          + "|(?<![a-z0-9])(\\d{1,3}(?:[.,]\\d{1,2})?)\\s*(?:nghin|ngan|k)(?![a-z])");
  private static final Pattern MODEL = Pattern.compile("(?<![a-z0-9])(?:[abhxz]\\d{3,4}[a-z]{0,3}|\\d{3,5}[a-z]{0,4})(?![a-z0-9])");

  public static String normalize(String s) {
    return Normalizer.normalize(Objects.toString(s, ""), Normalizer.Form.NFD)
        .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).replace('đ', 'd');
  }

  private static boolean word(String s, String value) {
    return Pattern.compile("(?<![a-z0-9])" + Pattern.quote(value) + "(?![a-z0-9])").matcher(s).find();
  }

  public static String withoutMoney(String question) {
    return MONEY.matcher(normalize(question)).replaceAll(" ");
  }

  public static ChatbotQuery parse(String question) {
    String q = normalize(question).replaceAll("\\b(rtx|gtx|rx)(?=\\d)", "$1 ");
    BigDecimal budget = null;
    var money = MONEY.matcher(q);
    while (money.find()) {
      BigDecimal amount;
      if (money.group(1) != null) {
        amount = new BigDecimal(money.group(1).replace(',', '.'));
        if (money.group(2) != null && money.group(1).indexOf('.') < 0 && money.group(1).indexOf(',') < 0)
          amount = amount.add(new BigDecimal("0." + money.group(2)));
        amount = amount.multiply(BigDecimal.valueOf(1_000_000));
      } else if (money.group(3) != null) {
        amount = new BigDecimal(money.group(3).replaceAll("[.,]", ""));
      } else {
        amount = new BigDecimal(money.group(4).replace(',', '.')).multiply(BigDecimal.valueOf(1000));
      }
      if (budget == null || amount.compareTo(budget) > 0) budget = amount;
    }
    String cleaned = MONEY.matcher(q).replaceAll(" ");
    String category = "";
    if (word(cleaned, "pc") || word(cleaned, "may tinh") || word(cleaned, "cau hinh")
        || word(cleaned, "build pc")) category = "PC Gaming";
    else if (word(cleaned, "vga") || word(cleaned, "gpu") || word(cleaned, "card do hoa")
        || word(cleaned, "rtx") || word(cleaned, "gtx") || word(cleaned, "rx") || word(cleaned, "geforce")
        || word(cleaned, "radeon")) category = "Card đồ họa";
    else if (word(cleaned, "mainboard") || word(cleaned, "main") || word(cleaned, "bo mach chu"))
      category = "Mainboard";
    else if (word(cleaned, "ram") || word(cleaned, "ddr4") || word(cleaned, "ddr5")) category = "RAM";
    else if (word(cleaned, "ssd") || word(cleaned, "nvme") || word(cleaned, "o cung")) category = "SSD";
    else if (word(cleaned, "cpu") || word(cleaned, "ryzen") || word(cleaned, "core i3")
        || word(cleaned, "core i5") || word(cleaned, "core i7") || word(cleaned, "core i9"))
      category = "CPU";
    String modelText = cleaned.replaceAll("(?<=\\d)\\s+(ti|super|xt|xtx|x3d|kf|f)\\b", "$1");
    var models = new ArrayList<String>();
    var matcher = MODEL.matcher(modelText);
    while (matcher.find() && models.size() < 4) models.add(matcher.group());
    String brand = List.of("intel", "amd", "nvidia", "asus", "msi", "kingston", "corsair",
            "samsung", "gigabyte", "asrock", "crucial", "lexar", "geforce", "radeon", "ryzen")
        .stream().filter(x -> word(cleaned, x)).findFirst().orElse("");
    return new ChatbotQuery(category, budget, List.copyOf(models), brand);
  }

  /** Follow-up with an explicit new budget can reuse the preceding product category. */
  public ChatbotQuery withPrevious(ChatbotQuery previous) {
    if (!category.isEmpty() || previous == null || (budget == null && models.isEmpty())) return this;
    return new ChatbotQuery(previous.category, budget, models, brand);
  }

  public boolean asksProducts() {
    return !category.isBlank() || budget != null || !models.isEmpty() || !brand.isBlank();
  }

  public boolean matches(String name, String productBrand, String sku) {
    String content = normalize(name + " " + productBrand + " " + sku)
        .replaceAll("(?<=\\d)\\s+(ti|super|xt|xtx|x3d|kf|f)\\b", "$1");
    if (!brand.isBlank() && !content.contains(brand)) return false;
    if (models.isEmpty()) return true;
    return models.stream().anyMatch(model -> Pattern.compile(
        "(?<![0-9])" + Pattern.quote(model) + "(?![0-9])").matcher(content).find());
  }
}
