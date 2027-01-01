package vn.pcstore.domain;

public enum OrderStatus {
  NEW("Chờ shop xác nhận"),
  CONFIRMED("Đã xác nhận"),
  PICKED_UP("Đã lấy hàng"),
  SHIPPING("Đang giao"),
  DELIVERED("Đã giao"),
  CANCELED("Đã hủy"),
  RETURN_REQUESTED("Yêu cầu trả hàng"),
  RETURNED("Đã nhận hàng trả"),
  REFUNDED("Đã hoàn tiền");
  public final String label;

  OrderStatus(String label) {
    this.label = label;
  }

  public String getLabel() {
    return label;
  }
}
