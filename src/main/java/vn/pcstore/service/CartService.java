package vn.pcstore.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pcstore.domain.*;
import vn.pcstore.repository.*;

@Service
@RequiredArgsConstructor
public class CartService {
  private final AccessService access;
  private final UserAccountRepository users;
  private final ProductRepository products;
  private final CartLineRepository carts;

  @Transactional
  public void add(String email, Long product, int quantity) {
    Rule.require(quantity >= 1 && quantity <= 99, "Số lượng từ 1 đến 99");
    var u = users.lock(access.user(email).id).orElseThrow();
    var p = products.findById(product).orElseThrow();
    Rule.require(p.active && p.shop.active && p.category.active, "Sản phẩm đang tạm ẩn");
    var c = carts.findByOwnerIdAndProductId(u.id, p.id).orElseGet(CartLine::new);
    int n = c.quantity + quantity;
    Rule.require(n <= 99 && n <= p.stock, "Số lượng vượt tồn kho hoặc giới hạn 99");
    c.owner = u;
    c.product = p;
    c.quantity = n;
    carts.save(c);
  }

  @Transactional
  public void update(String email, Long id, int quantity) {
    var u = users.lock(access.user(email).id).orElseThrow();
    var c = carts.findById(id).orElseThrow();
    if (!c.owner.id.equals(u.id)) throw new AccessDeniedException("Giỏ hàng không thuộc tài khoản");
    Rule.require(quantity >= 0 && quantity <= 99, "Số lượng không hợp lệ");
    if (quantity == 0) carts.delete(c);
    else {
      Rule.require(c.product.active && c.product.shop.active && c.product.category.active, "Sản phẩm đang tạm ẩn");
      Rule.require(quantity <= c.product.stock, "Số lượng vượt tồn kho");
      c.quantity = quantity;
      carts.save(c);
    }
  }
}
