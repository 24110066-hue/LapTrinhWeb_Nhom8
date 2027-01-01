# Phân công PCStore – Nhóm 8

**Học phần: Lập trình Web – Nhóm 8**

Bảng phân công Nhóm 8 xác định trách nhiệm tiếp nhận, hoàn thiện, kiểm thử và báo cáo; lịch sử đóng góp đối chiếu bằng commit thật. Mỗi role của hệ thống là một nhóm quyền, không cần một người riêng cho mỗi role.

| Người | Vai trò phụ trách | Trách nhiệm chính | Mã nguồn cần nắm | Báo cáo và minh chứng |
|---|---|---|---|---|
| TV1 – Phạm Trung Kiên (24110030) | Guest + User + xác thực | Template chung, catalog/filter/top20; OTP đăng ký/reset, login/logout; profile/nhiều địa chỉ; giỏ DB, mua ngay; yêu thích/đã xem/review | CatalogController, AuthController, AccountController; CatalogService, AuthService, OtpMailService, AccountService, CartService; templates catalog/product/account/cart/auth; phần SecurityConfig login; widget chatbot, CSRF form, responsive | Báo cáo cá nhân 1; ảnh Guest, OTP inbox, profile, giỏ, review; test tài khoản/chức năng mua; commit thực của các thay đổi mình làm |
| TV2 – Nguyễn Hồng Thành Khương (24110029) | Vendor + Manager | Đăng ký/duyệt shop (phối hợp TV3), trang shop, sản phẩm/tồn/ảnh, đơn shop, chiết khấu, coupon và doanh thu; giới hạn Manager theo shop | ManagementService, AccessService, ViewService; WorkController; templates work/product-form/products/shops/coupons/settings/users; OrderService phần xử lý đơn shop | Báo cáo cá nhân 2; ảnh đăng ký shop, sửa sản phẩm, coupon, doanh thu, Manager đúng/sai phạm vi; kiểm dữ liệu gợi ý chatbot theo giá/tồn; commit thực |
| TV3 – Nguyễn Hữu Vinh (24110066) | Admin + Shipper + tích hợp | Quản trị user/role/shop; phân công giao hàng, trạng thái giao/hoàn tiền; COD/VNPAY; JWT API; WebSocket; kiểm thử tích hợp, DB/triển khai và tổng hợp báo cáo | SecurityConfig, TokenService, PaymentService, OrderService; OrderController, ApiController, SocketConfig, OrderNotifications; TransportTests, ConcurrencyTests | Báo cáo cá nhân 3; ảnh Admin/Shipper, đơn end-to-end, chứng từ hoàn thủ công, JWT và WebSocket; log test/CI và commit thực |

## Phối hợp để cân tải

- TV1 chịu giao diện và dữ liệu nhập checkout; TV3 chịu tạo đơn/khóa tồn/đối soát; TV2 chịu xử lý đơn shop. Không tách một OrderService thành ba bản copy.
- TV2 chịu upload ảnh sản phẩm; TV1 chịu upload review; TV3 hỗ trợ cấu hình Cloudinary và kiểm thử bảo mật.
- TV1 dựng layout Bootstrap chung; TV2/TV3 tái sử dụng fragments. Không chuyển từng role sang một template khác.
- Module dùng chung (AccessService, ViewService, OrderService, SecurityConfig) cần thống nhất người tích hợp, sửa theo phương thức, PR nhỏ.
- Mỗi người phải hiểu bảng dữ liệu, quyền và validation trong phần của mình; không chỉ chuẩn bị slide.

## Phân chia theo tiêu chí chấm

| Tiêu chí | Người chính | Người kiểm tra chéo |
|---|---|---|
| Phân công + GitHub | Cả 3, TV3 tổng hợp | Mỗi PR được người khác review |
| 3 tầng + ERD | TV3 | TV1, TV2 đối chiếu controller/service/repository |
| Logic/validation/security | TV1 xác thực/khách; TV2 shop/manager; TV3 đơn/admin/shipper | TV1 thử sai quyền TV2; TV2 thử sai quyền TV3; TV3 thử sai quyền TV1 |
| Giao diện/responsive | TV1 | TV2, TV3 kiểm tra trang quản trị/mobile |
| Sáng tạo | TV1 mua ngay; TV2 coupon; TV3 JWT/WebSocket/VNPAY, chatbot AI | Cả nhóm demo trên MySQL |
| Báo cáo/vấn đáp | Cả 3 | Tập demo chung và hỏi chéo |

## Quy trình GitHub từ bây giờ

1. TV3 tạo/kiểm tra repo của nhóm; đưa source sạch lên, bỏ target, .idea, .env, pcstore-local.properties, dữ liệu riêng và mật khẩu.
2. TV1 nhánh feature/customer-auth; TV2 feature/vendor-manager; TV3 feature/admin-shipping-integration. Mỗi người dùng tên/email Git và tài khoản của chính mình.
3. Tạo issue cho từng lỗi/hạng mục thực tế tìm được trong đợt kiểm tra; issue có người phụ trách và tiêu chí chấp nhận.
4. Commit theo công việc thực, ví dụ fix(auth): handle OTP delivery failure; test(manager): reject foreign shop edits; docs(analysis): align JPA schema and roles.
5. Chạy test, mở PR, review rồi merge. Lưu URL issue/commit/PR và ảnh CI vào báo cáo. Không tạo lịch sử giả hoặc đổi ngày commit để trông như đã làm trước đây.
6. Chỉ ghi số giờ thực tế sau khi làm; không điền sẵn lịch sử công việc không có bằng chứng.

## Ba báo cáo cá nhân cần nộp

Đã tạo BAO_CAO_TV1.md, BAO_CAO_TV2.md, BAO_CAO_TV3.md và BAO_CAO.docx trong thư mục docs; người phụ trách kiểm thử, bổ sung kết quả và minh chứng thật trước khi nộp.

Mỗi người viết theo khung: thông tin cá nhân → vai trò/phạm vi → use case và luồng ngoại lệ → controller/service/repository/entity liên quan → giao diện → validation/phân quyền → ca kiểm thử có kết quả thật → ảnh minh chứng và commit/PR → giới hạn/công việc còn lại.

- Báo cáo 1: OTP (hạn, dùng một lần, sai 5 lần, gửi lại); luồng Guest/login/User, nhiều địa chỉ, top20, giỏ, mua ngay, review đã mua ≥50 ký tự và media.
- Báo cáo 2: một Vendor một shop; duyệt shop; chống sửa shop khác; Manager theo shop, cấu hình chung cần chốt; coupon sản phẩm/ship; công thức doanh thu sau chiết khấu.
- Báo cáo 3: Admin phân quyền; trạng thái đơn; phân công Shipper; COD/VNPAY và IPN; hoàn thủ công; JWT stateless khác session web; WebSocket sau commit; kiểm thử đồng thời tồn kho.


- TV1 tích hợp giao diện chatbot; TV2 kiểm thử catalog, giá/tồn và scope dữ liệu; TV3 tích hợp Ollama, API, phân quyền và kiểm thử chatbot. Đây là phân công tiếp nhận, không phải tuyên bố ai đã commit bản bổ sung.
