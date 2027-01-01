# BÁO CÁO CÁ NHÂN – GUEST VÀ USER

**Đồ án Lập trình Web – PCStore, Nhóm 8**

**Sinh viên:** Phạm Trung Kiên  
**MSSV:** 24110030  
**Vai trò:** Guest + User, xác thực và giao diện mua hàng

## 1. Nhiệm vụ và mục tiêu

Phụ trách luồng truy cập công khai, tài khoản và mua hàng từ lúc khách tìm sản phẩm đến khi người mua đánh giá sản phẩm. Sử dụng chung template Start Bootstrap Shop Homepage (MIT) đã tùy biến, Bootstrap 5 và các fragment Thymeleaf, không tách riêng template cho từng trang. Phối hợp TV3 ở bước checkout, JWT và chatbot; TV2 cung cấp sản phẩm, khuyến mãi và tồn kho.

## 2. Chức năng và cách triển khai

| Chức năng | Luồng nghiệp vụ và mã nguồn |
|---|---|
| Guest | `CatalogController.home` → `CatalogService.search`: chỉ sản phẩm/shop/danh mục active, sold > 10, sắp xếp sold DESC; 12 món/trang. |
| Tìm kiếm, lọc | `/products`: tên/thương hiệu, shop, danh mục, khoảng giá thực bán, giá tăng/giảm. JPA Specification xây predicate và phân trang. |
| Top 20 | Bốn danh sách `new/best/rating/favorites` theo createdAt/sold/rating/favoriteCount; lấy tối đa 20, 8 món/trang. |
| Đăng ký/reset | AuthController → AuthService → UserAccountRepository/OtpTokenRepository. Email duy nhất; tài khoản chưa kích hoạt; OTP 6 chữ số có hạn 10 phút, gửi lại sau 60 giây, tối đa 5 lần sai, dùng một lần. |
| Login/logout | Spring Security dùng session, BCrypt cost 12 (băm một chiều), CSRF trên POST. Reset mật khẩu tăng tokenVersion để thu hồi token cũ. |
| Profile, địa chỉ | AccountController → AccountService → AddressRepository; CRUD địa chỉ theo owner. Chọn một mặc định, tự chọn địa chỉ khác khi xóa mặc định. Sửa lỗi giữ đúng địa chỉ mặc định khi edit. |
| Chi tiết, yêu thích, đã xem | `/products/{id}`, Saved; hiển thị giá, tồn, thông số, shop, rating, chi nhánh cùng SKU; Favorite và Viewed lưu DB; tối đa 20 lượt xem gần đây. |
| Giỏ/đặt hàng | CartService lưu CartLine theo owner/product, kiểm 1–99 và tồn kho. Mua ngay không sửa giỏ. Chọn địa chỉ, hãng vận chuyển, COD/VNPAY, mã giảm giá; OrderService kiểm lại và tách đơn theo shop. |
| Lịch sử và đánh giá | `/orders` lọc trạng thái. Người mua xác nhận đã nhận sau khi Shipper giao. Review một lần mỗi sản phẩm đã mua; 1–5 sao, nội dung 50–3000 ký tự, ảnh hoặc video tối đa 10MB. |
| Chatbot UI | Widget native ở `fragments.html`, JS/CSS và trang `/chatbot` dự phòng. Guest/User xem gợi ý sản phẩm thật, mở chi tiết; phân biệt AI/offline/FAQ. |

## 3. Dữ liệu và mô hình ba tầng

Controller nhận request và chuyển Model; Service kiểm nghiệp vụ và transaction; Repository dùng Spring Data JPA truy vấn H2/MySQL. Bảng chính: pc_user_account, pc_otp_token, pc_address, pc_product, pc_cart_line, pc_favorite, pc_viewed, pc_review, pc_purchase_order và pc_order_line. Tên bảng đối chiếu entity/ERD trong docs. Giá hiển thị bằng salePrice; server không tin tổng tiền từ browser.

## 4. Validation và bảo mật

- Không chấp nhận email trùng, mật khẩu yếu (8–64 ký tự, hoa/thường/số; giới hạn byte BCrypt), OTP hết hạn hoặc đã dùng.
- Giá tối thiểu/tối đa phải không âm và hợp lệ; tìm kiếm tối đa 100 ký tự. Sản phẩm ẩn không thể thêm giỏ hay yêu thích.
- Kiểm quyền sở hữu địa chỉ, cart line và đơn hàng ở service; không chỉ ẩn nút ở UI. Review bắt buộc đã mua và đã nhận.
- Chatbot giới hạn 500 ký tự; giữ token CSRF từ form, dùng textContent thay vì innerHTML; không cho chatbot xem đơn hàng hoặc thay đổi dữ liệu.

## 5. Kịch bản kiểm thử cá nhân

| Ca | Thao tác | Kỳ vọng |
|---|---|---|
| U01 | Mở trang chủ không login, chuyển trang 2 | Tất cả sold > 10, giảm dần, không trùng trang. |
| U02 | Mở 4 danh sách top20, lọc giá/danh mục | Tối đa 20 mỗi danh sách; giá đúng sau giảm. |
| U03 | Đăng ký/reset SMTP thật, thử sai OTP 5 lần | Email nhận OTP thật; mã sai/hết hạn/tái dùng bị chặn. |
| U04 | Sửa địa chỉ mặc định, đặt địa chỉ 2 mặc định, xóa | Chỉ một mặc định; không truy cập ID địa chỉ người khác. |
| U05 | Thêm giỏ, logout/login, mua ngay | Giỏ còn DB; mua ngay không thay đổi giỏ; chọn voucher và COD. |
| U06 | Thử review chưa mua, dưới 50 ký tự, sau nhận hàng | Hai trường hợp đầu bị chặn; trường hợp hợp lệ được lưu và cập nhật rating. |
| U07 | Mở chatbot với Guest, hỏi VGA dưới 8 triệu | Thẻ đúng danh mục, giá, tồn, link; không bịa khi hỏi RTX 9999. |





## Cập nhật 02/01/2027
Theo ZIP mới: catalog động không phụ thuộc Ollama; AI dùng cho kiến thức chung. VNPAY URL cấu hình được; IPN hợp lệ mới cập nhật thanh toán, phiên trình duyệt cần cùng origin. Dùng [báo cáo Word](BAO_CAO.docx), [setup](HUONG_DAN_SETUP.md) và [kết quả kiểm thử](KET_QUA_CAP_NHAT.md); bổ sung minh chứng thực tế và GitHub của từng thành viên.
