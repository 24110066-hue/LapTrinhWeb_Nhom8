# Kiểm tra và bàn giao Guest/User – Nhóm 8

**Người phụ trách theo phân công:** Phạm Trung Kiên (24110030).
**Bản đối chiếu:** LapTrinhWeb_Nhom8(1).zip; HEAD và origin/main lưu trong ZIP đều là 1aebf27593987c74c08771625bec5db1ac907b8f.

Tài liệu là kết quả rà mã nguồn với hỗ trợ AI và kế hoạch nghiệm thu, chưa xác nhận Kiên đã chạy các ca bên dưới. Kiên cần tự review diff, kiểm thử, ghi kết quả và commit bằng tài khoản của mình. Không sửa tác giả commit đã tồn tại của Vinh.

## 1. Phạm vi Guest/User

| Chức năng | File chính (dưới src/main/java/vn/pcstore hoặc src/main/resources/templates) | Tình trạng rà mã |
|---|---|---|
| Trang chủ, tìm, lọc, chi tiết, top 20 | web/CatalogController.java; service/CatalogService.java; catalog.html, product.html; domain/Product.java, repository/ProductRepository.java | Có lọc active, sold >10 cho Guest, sắp giảm, 12/trang; top 20 chia 8/8/4; cải thiện tìm SKU/mã SP ở bản vá |
| Đăng ký, OTP, quên mật khẩu | web/AuthController.java; service/AuthService.java, OtpMailService.java; domain/OtpToken.java; repository/OtpTokenRepository.java; auth/ | Có băm mật khẩu/kiểm OTP và gửi SMTP cấu hình, cần test inbox thật |
| Login/logout, bảo mật | config/SecurityConfig.java, AccountPrincipal.java, RateLimitFilter.java, SessionAccountFilter.java | Dùng chung mọi role; không chép đè config; kiểm session và CSRF |
| Profile/nhiều địa chỉ | web/AccountController.java; service/AccountService.java; domain/Address.java; repository/AddressRepository.java; account.html | Có cập nhật, mặc định, xóa và kiểm quyền sở hữu |
| Giỏ DB / mua ngay | service/CartService.java, web/AccountController.java; domain/CartLine.java, repository/CartLineRepository.java; cart.html | Có kiểm tồn, giới hạn số lượng, chủ giỏ; checkout gọi OrderService dùng chung |
| Lịch sử mua, voucher, COD/VNPAY | web/OrderController.java, service/OrderService.java, ViewService.java, PaymentService.java; orders.html, order-detail.html, cart.html | Giao diện buyer thuộc TV1; xử lý đơn/đối soát/ship dùng chung TV2, TV3; không thay nguyên file |
| Yêu thích, đã xem, review/media | service/AccountService.java; repository/FavoriteRepository.java, ViewedRepository.java, ReviewRepository.java; saved.html, product.html | Có lọc trạng thái công khai, chỉ review sau nhận hàng, 1–5 sao, bình luận tối thiểu 50 ký tự |
| Giao diện chatbot | templates/chatbot.html, fragments.html; static/assets/chatbot.js | TV1 phụ trách giao diện, TV3 tích hợp Ollama/backend, TV2 xác thực dữ liệu shop. Bản vá không đổi chatbot |

Nhận xét trên dựa trên mã nguồn, không đồng nghĩa nghiệm thu mọi chức năng. Vendor kế thừa quyền mua hàng User nên cải thiện tìm công khai có ích cho cả Vendor với tư cách người mua.

## 2. Thay đổi thực tế trong bản vá

Chỉ 4 tệp:
1. src/main/java/vn/pcstore/service/CatalogService.java: giữ tìm tên/hãng, bổ sung SKU và mã hiển thị SPxxxxxx. Không phân biệt hoa/thường; mã SP khớp ID, không biến số đơn thuần thành ID; chống tràn số; ký tự %, _, ! được tìm literal thay vì làm wildcard SQL LIKE. Vẫn giữ điều kiện product, shop, category hoạt động.
2. src/main/resources/templates/catalog.html: cập nhật gợi ý nhập tên, hãng, SKU hoặc mã SP.
3. src/test/java/vn/pcstore/GuestUserCatalogTests.java: 5 ca hồi quy (SKU và mã SP, wildcard literal, sản phẩm ẩn, mã quá dài, 4 danh sách top20 có phân trang không trùng).
4. Tài liệu này: phạm vi và kịch bản nghiệm thu, cập nhật kết quả thật.

Giá, tồn, quyền công khai và phân trang giữ thuật toán cũ. Không đổi OrderService, PaymentService, WorkController, SecurityConfig, SQL, config local hay file quản trị.

## 3. Kiểm thử Kiên cần chạy

Terminal PowerShell tại thư mục pcstore (có pom.xml):
```powershell
.\mvnw.cmd "-Dtest=GuestUserCatalogTests" test
.\mvnw.cmd "-Dtest=EmailOtpTests,BuyNowTests,MarketplaceTests,GuestUserCatalogTests" test
```

| Mã | Thao tác thực tế | Kỳ vọng | Kết quả Kiên |
|---|---|---|---|
| GU01 | Guest mở trang chủ, chuyển trang | Sold >10, giảm dần | Chưa chạy |
| GU02 | Copy SKU từ chi tiết, tìm ở /products | Hiện sản phẩm công khai phù hợp | Chưa chạy |
| GU03 | Tìm đúng mã SP... từ chi tiết (hoa/thường) | Tìm đúng listing | Chưa chạy |
| GU04 | Tìm ký tự %, _; SKU hoặc mã SP ẩn | Không match toàn catalog; không lọt sản phẩm ẩn | Chưa chạy |
| GU05 | User mở từng top20 mới/bán chạy/đánh giá/yêu thích | Tối đa 20, trang không lặp | Chưa chạy |
| GU06 | Guest mở giỏ; đăng ký và nhập OTP qua Gmail thử | Guest được yêu cầu login, OTP đúng kích hoạt | Chưa chạy |
| GU07 | User đổi địa chỉ mặc định, đặt COD và voucher | Chủ sở hữu đúng, tổng tiền đúng, đơn chỉ thấy bởi người mua có quyền | Chưa chạy |
| GU08 | Thích, xem lại; thử review trước/sau nhận hàng | Yêu thích/đã xem lưu DB; review đúng điều kiện, 50 ký tự | Chưa chạy |

**Kiểm tra bằng AI:** đã parse Java source level 17: 84 file, 0 lỗi cú pháp. Maven wrapper không tải được Maven từ repo.maven.apache.org ở môi trường hỗ trợ (UnknownHostException), nên chưa chạy được 5 ca JPA/MockMvc. Không ghi PASS nếu chưa tự chạy. Test profile H2 để thử mà không sửa DB MySQL nhóm. OTP Gmail, VNPAY và UI cần kiểm trên máy thật.

## 4. GitHub và minh chứng

- Vinh cấp quyền collaborator cho đúng tài khoản GitHub Kiên, Kiên chấp nhận lời mời.
- Kiên clone main hiện tại vào thư mục mới, tạo nhánh feature/kien-guest-user. Nếu đã có clone sạch, pull --ff-only trước khi tạo branch.
- Dùng patch sau khi kiểm bằng git apply --check, đọc diff; hoặc copy đúng 4 file bản vá, không chép đè nếu đồng đội đã sửa file sau bản đối chiếu.
- Kiên tự chạy test, cập nhật cột kết quả thật; nếu fail thì sửa. Stage chỉ 4 file mục 2, không stage .git, target, pcstore-local.properties, .env, secret, data, uploads.
- Commit bằng tên và email GitHub đã xác minh của Kiên; message nêu đúng thay đổi: feat(guest-user): support SKU and product code search with regression tests.
- Push nhánh feature, mở PR vào main, Vinh/Khương review; chọn merge commit để giữ commit Kiên. Không force push main, không xóa commit Vinh.
- Bổ sung URL PR, mã commit, kết quả test/ảnh thật. Các file Guest/User ban đầu vẫn thuộc lịch sử baseline (Vinh push tập trung); nói rõ Kiên tiếp nhận và cải thiện sau đó, không dùng commit mới chứng minh Kiên đã viết toàn bộ phiên bản cũ.
