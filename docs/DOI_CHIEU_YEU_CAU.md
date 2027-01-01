# Đối chiếu yêu cầu

**Học phần: Lập trình Web – Nhóm 8**

Đối chiếu ngày 02/01/2027: các mục dưới đây được kiểm tra bằng mã nguồn, không phải xác nhận tất cả ca kiểm thử bản mới đã chạy thành công. Xem KET_QUA_CAP_NHAT.md.

| Vai trò | Yêu cầu | Triển khai | Ghi chú |
| --- | --- | --- | --- |
| Chung | Tìm kiếm và lọc | CatalogService; /products | Tên/thương hiệu, danh mục, shop, giá thực bán, giá tăng/giảm |
| Chung | Đăng ký Email OTP | AuthService; /auth/register, /auth/otp | SMTP khi cấu hình; profile demo dùng console và không được tính là đã gửi email |
| Chung | Đăng nhập, logout, quên mật khẩu | SecurityConfig; AuthService | Session web, CSRF, OTP RESET |
| Chung | Mã hóa mật khẩu, Spring Security | BCryptPasswordEncoder; SecurityFilterChain | BCrypt cost12; không lưu plaintext |
| Guest | Trang chủ bán trên 10, giảm dần | CatalogService guestHome; / | Điều kiện sold > 10, sort sold DESC, bổ sung điều hướng phân trang ngay trang chủ |
| User | Danh mục, top20 có phân trang | CatalogService; catalog.html | 4 danh sách, 8 mục/trang, tối đa20 mỗi danh sách |
| User | Profile và nhiều địa chỉ | AccountService; /account | Sửa/xóa/mặc định; chống IDOR; đã sửa lỗi edit địa chỉ mặc định |
| User | Chi tiết sản phẩm | CatalogController; product.html | Mã listing/SKU; giá/tồn riêng, chi nhánh cùng SKU, địa chỉ/điện thoại, review |
| User | Giỏ lưu database | CartService; CartLine; /cart | Không dùng localStorage; kiểm ownership |
| User | Checkout COD hoặc VNPAY | OrderService; PaymentService | Tách shop, khóa tồn; VNPAY cần merchant, URL và IPN hợp lệ; Return không ghi PAID |
| User | Lịch sử theo trạng thái | OrderService; /orders | Từ đơn mới tới hủy, trả, hoàn tiền |
| User | Yêu thích và đã xem | AccountService; /account/saved | Yêu thích DB; 20 sản phẩm xem gần đây |
| User | Đánh giá và bình luận media | AccountService.review | Đã giao và buyer xác nhận nhận hàng; 1–5 sao; text 50–3000; 10MB |
| User | Chọn mã giảm giá | Coupon; cart.html; checkout | Mã shop/hệ thống; phần trăm hoặc ship |
| Vendor | Tất cả quyền mua hàng User | /account, /cart, /orders | Các route cá nhân dùng chung cho tài khoản đã đăng nhập |
| Vendor | Đăng ký và trang shop | ManagementService; /account/shop, /seller/shops | Chờ Admin duyệt; tên/giới thiệu/banner/địa chỉ/điện thoại |
| Vendor | Quản lý sản phẩm của mình | /seller/products | Thêm/sửa/ẩn/hiện; kiểm shop trong service |
| Vendor | Đơn shop và phân công | /work/orders; /orders/{id} | Xác nhận/hủy/nhận trả; phân công Shipper |
| Vendor | Khuyến mãi và doanh thu | /seller/coupons; /work | Giảm% sản phẩm; coupon; doanh thu theo ngày giao, CSV sau chiết khấu |
| Manager | Tìm và quản lý User | /manage/users | Chỉ User đã đặt tại shop được giao; khóa/mở, không đổi role |
| Manager | Sản phẩm theo shop | AccessService.canShop | Giới hạn Shop.manager |
| Manager | Danh mục, chiết khấu, KM, vận chuyển | /manage/settings; /seller/coupons | Danh mục/nhà vận chuyển chung; chiết khấu/coupon shop trong scope; global coupon chỉ Admin |
| Admin | Tìm và quản lý user/sản phẩm | /manage/users; /seller/products | Toàn hệ thống; bảo vệ tài khoản Admin cuối |
| Admin | Danh mục, chiết khấu, KM, vận chuyển | /manage/settings; /seller/coupons | Thêm/sửa/tắt; duyệt shop, gán Manager |
| Shipper | Đơn được phân công và thống kê | /shipper; /work/orders | Lấy hàng → đang giao → đã giao; số đơn từng trạng thái |
| Bổ sung | JWT | /api/token, /api/me, /api/orders | 15phút; Bearer stateless; tài khoản bị khóa bị từ chối |
| Bổ sung | WebSocket | SocketConfig; OrderNotifications | Native WebSocket theo principal, sau commit |
| Bổ sung | Cloudinary | MediaService | Upload có chữ ký; cần thông tin cloud |
| Bổ sung | Chatbot AI + tìm sản phẩm | ChatbotController, ChatbotPageController, ChatbotService, CatalogChatSearch, ChatbotQuery, OllamaChatClient, ProductRepository, widget native và /chatbot | Catalog truy vấn mới ở mỗi câu, giá/tồn DB; Ollama chỉ tư vấn chung; FAQ/offline; CSRF, rate limit và DTO công khai |
| Báo cáo | Phân công, báo cáo theo vai trò | PHAN_CONG.md; BAO_CAO_TV1–TV3.md | BAO_CAO.docx giữ bìa, sơ đồ/source/UI, setup/prompt; 3 báo cáo Markdown; bổ sung ảnh chạy/commit thực tế |

## Điểm cần xác nhận với giảng viên

Manager và Admin được mô tả gần giống nhau trong đề. Bản này chọn Admin toàn cục, Manager theo shop được phân công; danh mục và nhà vận chuyển là dữ liệu dùng chung, Manager vẫn có quyền quản lý theo đề. Nếu giảng viên yêu cầu mô hình khác, chỉnh `AccessService` và `ManagementService.canManageUser` trước khi nộp.

COD và VNPAY sandbox đã có mã tích hợp; MOMO không triển khai. Hoàn tiền được ghi nhận thủ công có chứng từ, chưa có API chuyển tiền tự động. Có tài liệu phân công và CI, nhưng lịch sử commit Github phải do thành viên thực hiện.

| Tiêu chí | Minh chứng chuẩn bị | Điểm theo đề |
| --- | --- | --- |
| Quản lý nhiệm vụ và GitHub | PHAN_CONG, issue, commit, PR thật của nhóm | 1.0 |
| Mô hình 3 tầng | web → service → repository | 0.5 |
| Logic, validation, security từng role | Service, SecurityConfig, test và demo dịch vụ thật | 6.0 |
| UI đẹp, responsive | Template Bootstrap dùng chung, grid/menu/table mobile | 1.0 |
| Sáng tạo | JWT, WebSocket, VNPAY, coupon, chatbot AI | 1.0 |
| Báo cáo và trả lời | Báo cáo, kịch bản, câu hỏi vấn đáp | 0.5 |

Tổng các trọng số đã cho là 10. Nếu chấm theo thang100, nhân trọng số trên với10; điểm thang10 bằng điểm thang100 chia10. Không có bảo đảm điểm nếu nhóm chưa kiểm tra, chưa có commit thật hoặc không giải thích được code.
