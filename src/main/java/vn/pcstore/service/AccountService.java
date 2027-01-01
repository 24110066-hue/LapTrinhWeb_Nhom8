package vn.pcstore.service;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;

@Service
@RequiredArgsConstructor
public class AccountService {
  private final AccessService access;
  private final UserAccountRepository users;
  private final AddressRepository addresses;
  private final FavoriteRepository favorites;
  private final ViewedRepository views;
  private final ProductRepository products;
  private final ReviewRepository reviews;
  private final PurchaseOrderRepository orders;
  private final MediaService media;

  @Transactional
  public void profile(String email, String name, String phone) {
    var u = access.user(email);
    u.name = Rule.text(name, 2, 100, "Họ tên");
    u.phone = phone(phone);
    users.save(u);
  }

  private String phone(String s) {
    Rule.require(s != null && s.matches("[+]?[0-9]{9,15}"), "Số điện thoại cần 9–15 chữ số");
    return s;
  }

  @Transactional
  public void address(
      String email,
      Long id,
      String name,
      String phone,
      String street,
      String city,
      boolean primary) {
    var u = users.lock(access.user(email).id).orElseThrow();
    var a = id == null ? new Address() : addresses.findById(id).orElseThrow();
    if (a.id != null && !a.owner.id.equals(u.id))
      throw new AccessDeniedException("Địa chỉ không thuộc tài khoản");
    var list = addresses.findByOwnerIdOrderByPrimaryAddressDescIdDesc(u.id);
    a.owner = u;
    a.recipient = Rule.text(name, 2, 100, "Người nhận");
    a.phone = phone(phone);
    a.street = Rule.text(street, 5, 250, "Địa chỉ");
    a.city = Rule.text(city, 2, 100, "Tỉnh/thành phố");
    // Editing the existing default must not clear it through the managed entity in list.
    // Promote a different address explicitly; there is always exactly one default.
    boolean makePrimary = primary || a.primaryAddress || list.stream().noneMatch(x -> x.primaryAddress);
    if (makePrimary)
      for (var other : list) {
        if (java.util.Objects.equals(other.id, a.id)) continue;
        if (other.primaryAddress) {
          other.primaryAddress = false;
          addresses.save(other);
        }
      }
    a.primaryAddress = makePrimary;
    addresses.save(a);
  }

  @Transactional
  public void deleteAddress(String email, Long id) {
    var u = users.lock(access.user(email).id).orElseThrow();
    var a = addresses.findById(id).orElseThrow();
    if (!a.owner.id.equals(u.id)) throw new AccessDeniedException("Địa chỉ không thuộc tài khoản");
    boolean primary = a.primaryAddress;
    addresses.delete(a);
    addresses.flush();
    if (primary) {
      var list = addresses.findByOwnerIdOrderByPrimaryAddressDescIdDesc(u.id);
      if (!list.isEmpty()) {
        list.get(0).primaryAddress = true;
        addresses.save(list.get(0));
      }
    }
  }

  @Transactional
  public void favorite(String email, Long product) {
    var u = users.lock(access.user(email).id).orElseThrow();
    var p = products.lock(product).orElseThrow();
    Rule.require(p.active && p.shop.active && p.category.active, "Sản phẩm đã ẩn");
    var existing = favorites.findByOwnerIdAndProductId(u.id, p.id);
    if (existing.isPresent()) {
      favorites.delete(existing.get());
      p.favoriteCount = Math.max(0, p.favoriteCount - 1);
    } else {
      var f = new Favorite();
      f.owner = u;
      f.product = p;
      favorites.save(f);
      p.favoriteCount++;
    }
    products.save(p);
  }

  @Transactional
  public void viewed(String email, Long product) {
    var u = users.lock(access.user(email).id).orElseThrow();
    var p = products.findById(product).orElseThrow();
    var v = views.findByOwnerIdAndProductId(u.id, p.id).orElseGet(Viewed::new);
    v.owner = u;
    v.product = p;
    v.viewedAt = Instant.now();
    views.save(v);
  }

  @Transactional
  public void review(String email, Long product, int stars, String content, MultipartFile file) {
    var u = access.user(email);
    var p = products.lock(product).orElseThrow();
    Rule.require(
        orders.purchased(u.id, p.id) > 0, "Chỉ được đánh giá sau khi xác nhận đã nhận hàng");
    Rule.require(!reviews.existsByOwnerIdAndProductId(u.id, p.id), "Bạn đã đánh giá sản phẩm này");
    Rule.require(stars >= 1 && stars <= 5, "Điểm đánh giá từ 1 đến 5");
    var r = new Review();
    r.owner = u;
    r.product = p;
    r.stars = stars;
    r.content = Rule.text(content, 50, 3000, "Bình luận");
    var upload = media.upload(file, false);
    r.media = upload.url();
    r.mediaType = upload.type();
    reviews.saveAndFlush(r);
    p.rating =
        reviews.findByProductIdOrderByIdDesc(p.id).stream()
            .mapToInt(x -> x.stars)
            .average()
            .orElse(0);
    products.save(p);
  }
}
