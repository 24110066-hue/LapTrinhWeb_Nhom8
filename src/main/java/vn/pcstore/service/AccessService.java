package vn.pcstore.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;

@Service
@RequiredArgsConstructor
public class AccessService {
  private final UserAccountRepository users;
  private final ShopRepository shops;

  public UserAccount user(String email) {
    var u =
        users
            .findByEmailIgnoreCase(email)
            .orElseThrow(() -> new AccessDeniedException("Chưa đăng nhập"));
    if (!u.enabled || u.locked) throw new AccessDeniedException("Tài khoản không hoạt động");
    return u;
  }

  public boolean canShop(UserAccount u, Shop s) {
    return u.role == Role.ADMIN
        || (u.role == Role.VENDOR && s.owner.id.equals(u.id))
        || (u.role == Role.MANAGER && s.manager != null && s.manager.id.equals(u.id));
  }

  public void shop(UserAccount u, Shop s) {
    if (!canShop(u, s)) throw new AccessDeniedException("Bạn không được quản lý shop này");
  }

  public void admin(UserAccount u) {
    if (u.role != Role.ADMIN) throw new AccessDeniedException("Chỉ Admin được thực hiện");
  }

  public void staff(UserAccount u) {
    if (u.role != Role.ADMIN && u.role != Role.MANAGER)
      throw new AccessDeniedException("Chỉ Admin/Manager được thực hiện");
  }

  public Shop ownShop(UserAccount u) {
    return shops
        .findByOwnerId(u.id)
        .orElseThrow(() -> new IllegalArgumentException("Bạn chưa đăng ký shop"));
  }

  public boolean canOrder(UserAccount u, PurchaseOrder o) {
    return o.buyer.id.equals(u.id)
        || canShop(u, o.shop)
        || (u.role == Role.SHIPPER && o.shipper != null && o.shipper.id.equals(u.id));
  }
}
