package vn.pcstore.service;

public final class Rule {
  private Rule() {}

  public static void require(boolean ok, String message) {
    if (!ok) throw new IllegalArgumentException(message);
  }

  public static String text(String value, int min, int max, String label) {
    String s = value == null ? "" : value.strip();
    require(
        s.length() >= min && s.length() <= max, label + " phải có " + min + "–" + max + " ký tự.");
    return s;
  }
}
