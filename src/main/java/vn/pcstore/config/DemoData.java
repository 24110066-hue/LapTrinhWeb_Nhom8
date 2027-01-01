package vn.pcstore.config;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;

@org.springframework.core.annotation.Order(1)
@Component
@RequiredArgsConstructor
public class DemoData implements CommandLineRunner {
  private final UserAccountRepository users;
  private final ShopRepository shops;
  private final CategoryRepository categories;
  private final ProductRepository products;
  private final AddressRepository addresses;
  private final CarrierRepository carriers;
  private final CouponRepository coupons;
  private final PurchaseOrderRepository orders;
  private final OrderEventRepository events;
  private final PasswordEncoder passwords;

  @Value("${app.seed:false}")
  boolean seed;

  @Value("${app.demo:false}")
  boolean demo;

  @Transactional
  public void run(String... args) {
    if (!seed || users.count() > 0) return;
    RuleGuard();
    String hash = passwords.encode("Demo@12345");
    var admin = user("admin", "Quản trị hệ thống", Role.ADMIN, hash);
    var manager = user("manager", "Quản lý cửa hàng", Role.MANAGER, hash);
    var shipper = user("shipper", "Nguyễn Giao Hàng", Role.SHIPPER, hash);
    var customer = user("user", "Nguyễn Xuân Linh", Role.USER, hash);
    user("user2", "Khách hàng thứ hai", Role.USER, hash);
    var allShops = new ArrayList<Shop>();
    String[] names = {"PC Store Quận 1", "PC Store Thủ Đức", "PC Store Hà Nội"};
    for (int i = 0; i < 3; i++) {
      var owner =
          user(i == 0 ? "vendor" : "vendor" + (i + 1), "Chủ shop " + (i + 1), Role.VENDOR, hash);
      var s = new Shop();
      s.name = names[i];
      s.description =
          "Linh kiện PC, cấu hình gaming và thiết bị dành cho học tập, sáng tạo. Dữ liệu, giá và"
              + " hình ảnh trong bản demo chỉ để minh họa đồ án.";
      s.owner = owner;
      s.active = true;
      if (i == 0) s.manager = manager;
      shops.save(s);
      allShops.add(s);
    }
    String[] catNames = {"PC Gaming", "CPU", "Card đồ họa", "RAM", "SSD", "Mainboard"};
    var cats = new ArrayList<Category>();
    for (String name : catNames) {
      var c = new Category();
      c.name = name;
      categories.save(c);
      cats.add(c);
    }
    String[][] productNames = {
      {
        "PC AMD Ryzen 5 / RTX 4060",
        "PC AMD Ryzen 7 / RTX 4070",
        "PC Intel Core i5 / RTX 4060",
        "PC AMD Ryzen 5 / RX 7600",
        "PC Intel Core i7 / RTX 4070",
        "PC Creator Ryzen 9"
      },
      {
        "AMD Ryzen 5 7600",
        "AMD Ryzen 7 7700",
        "Intel Core i5-14400F",
        "AMD Ryzen 5 5600",
        "Intel Core i7-14700F",
        "AMD Ryzen 7 7800X3D"
      },
      {
        "GeForce RTX 4060 8GB",
        "GeForce RTX 4070 12GB",
        "Radeon RX 7600 8GB",
        "GeForce RTX 3060 12GB",
        "Radeon RX 7700 XT",
        "GeForce RTX 4060 Ti"
      },
      {
        "Kingston Fury 16GB DDR5",
        "Corsair Vengeance 32GB",
        "G.Skill Ripjaws 16GB",
        "Kingston Fury 32GB DDR5",
        "TeamGroup T-Force 16GB",
        "Corsair Dominator 32GB"
      },
      {
        "Samsung 980 1TB NVMe",
        "WD Black SN770 1TB",
        "Kingston NV2 1TB",
        "Crucial P3 Plus 1TB",
        "Samsung 990 Pro 1TB",
        "Lexar NM790 1TB"
      },
      {
        "MSI B650M Gaming",
        "ASUS TUF B760M",
        "Gigabyte B550M DS3H",
        "ASRock B650M Pro RS",
        "MSI PRO B760M-A",
        "ASUS PRIME A620M"
      }
    };
    long[][] prices = {
      {18990000, 29990000, 21990000, 15990000, 34990000, 32990000},
      {4590000, 6990000, 4790000, 2790000, 9890000, 10290000},
      {7990000, 15990000, 6590000, 6990000, 11990000, 10990000},
      {1590000, 2790000, 1190000, 2990000, 1390000, 4590000},
      {1790000, 1990000, 1390000, 1690000, 2990000, 1890000},
      {3990000, 3590000, 2190000, 4290000, 3790000, 2390000}
    };
    String[] photos = {"ry57600_rtx4060", "ry77800x3d_rtx4070", "i512400F_rtx4060", "ry57500F_rx7600", "i712700KF_rtx4070", "ry97950x3d", "ry57600", "ry77700", "i514400f", "ry55600", "i714700f", "ry77800x3d", "rtx4060", "rtx4070", "rx7600", "rtx3060", "rx7700xt", "rtx4060ti", "kingston_fury16gb", "corsair_vengeance32gb", "gskill_ripjaws16gb", "kingston_fury32gb", "teamgroup_t-force16gb", "corsair_dominator32gb", "samsung980", "wd_black_sn770", "kingston_nv2", "crucial_p3", "samsung990", "lexar_nm790", "msib650m", "asusb760m", "gigabyteb550m", "asrockb650m", "msiprob760m", "asusprimea620m"};
    var allProducts = new ArrayList<Product>();
    for (int c = 0; c < 6; c++)
      for (int i = 0; i < 6; i++) {
        var p = new Product();
        p.name = productNames[c][i];
        p.brand =
            c == 1
                ? (productNames[c][i].startsWith("AMD") ? "AMD" : "Intel")
                : c == 2 ? "NVIDIA / AMD" : c == 3 ? "Memory" : c == 4 ? "Storage" : "PC Store";
        p.shop = allShops.get(i % 3);
        p.category = cats.get(c);
        p.price = BigDecimal.valueOf(prices[c][i]);
        p.stock = 15 + i * 3;
        p.sold = 12 + c * 20 + i * 7;
        p.createdAt = Instant.now().minusSeconds((c * 6 + i) * 3600L);
        p.discountPercent = i % 3 == 0 ? 5 : 0;
        p.sku = "SKU-" + String.format("%04d", c * 6 + i + 1);
        p.image = "/assets/products/" + photos[c * 6 + i] + ".jpg";
        p.description =
            "Sản phẩm minh họa dành cho đồ án PC Store. Phù hợp để thử tìm kiếm, lọc giá, đặt hàng"
                + " và quản lý tồn kho.\n"
                + "Thông số và giá cần được cập nhật từ nhà cung cấp trước khi sử dụng thương mại.";
        p.specs =
            "Danh mục: "
                + catNames[c]
                + "\nTên cấu hình: "
                + p.name
                + "\nBảo hành: dữ liệu minh họa\nTình trạng: mới";
        products.save(p);
        allProducts.add(p);
      }
    var a = new Address();
    a.owner = customer;
    a.recipient = customer.name;
    a.phone = "0901234567";
    a.street = "123 Đường Số 1, Phường Linh Trung";
    a.city = "TP. Hồ Chí Minh";
    a.primaryAddress = true;
    addresses.save(a);
    var carrier = new Carrier();
    carrier.name = "Giao hàng tiêu chuẩn";
    carrier.fee = BigDecimal.valueOf(30000);
    carriers.save(carrier);
    var fast = new Carrier();
    fast.name = "Giao hàng nhanh";
    fast.fee = BigDecimal.valueOf(45000);
    carriers.save(fast);
    var coupon = new Coupon();
    coupon.code = "PC10";
    coupon.percent = 10;
    coupon.minOrder = BigDecimal.valueOf(500000);
    coupon.maxDiscount = BigDecimal.valueOf(200000);
    coupons.save(coupon);
    var free = new Coupon();
    free.code = "FREESHIP";
    free.kind = "SHIPPING";
    free.maxDiscount = BigDecimal.valueOf(30000);
    coupons.save(free);
    OrderStatus[] states = {
      OrderStatus.NEW,
      OrderStatus.CONFIRMED,
      OrderStatus.SHIPPING,
      OrderStatus.DELIVERED,
      OrderStatus.CANCELED
    };
    for (int i = 0; i < states.length; i++) {
      var p = allProducts.get(i);
      var o = new PurchaseOrder();
      o.buyer = customer;
      o.shop = p.shop;
      o.carrier = carrier;
      if (i == 1 || i == 2 || i == 3) o.shipper = shipper;
      o.checkoutKey = "seed-" + UUID.randomUUID();
      o.addressSnapshot = a.getFull();
      o.status = states[i];
      o.subtotal = p.getSalePrice();
      o.shipping = carrier.fee;
      o.total = o.subtotal.add(o.shipping);
      o.commissionRate = p.shop.commission;
      o.createdAt = Instant.now().minusSeconds((i + 1) * 86400L);
      if (i == 3) {
        o.deliveredAt = Instant.now().minusSeconds(86400);
        o.paymentState = "PAID";
      }
      if (i == 4) o.paymentState = "CANCELED";
      else p.stock--;
      var line = new OrderLine();
      line.purchaseOrder = o;
      line.product = p;
      line.productName = p.name;
      line.unitPrice = p.getSalePrice();
      line.quantity = 1;
      o.lines.add(line);
      orders.save(o);
      var e = new OrderEvent();
      e.purchaseOrder = o;
      e.actor = "DEMO SEED";
      e.status = o.status;
      e.note = "Đơn dữ liệu mẫu để kiểm tra giao diện";
      events.save(e);
      products.save(p);
    }
  }

  private void RuleGuard() {
    if (!demo)
      throw new IllegalStateException(
          "Dữ liệu seed có mật khẩu công khai, chỉ bật APP_SEED với APP_DEMO=true trong môi trường"
              + " học tập.");
  }

  private UserAccount user(String local, String name, Role role, String hash) {
    var u = new UserAccount();
    u.email = local + "@pcstore.vn";
    u.name = name;
    u.role = role;
    u.password = hash;
    u.phone = "0901234567";
    u.enabled = true;
    return users.save(u);
  }
}
