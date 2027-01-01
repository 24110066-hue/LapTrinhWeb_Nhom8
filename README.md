# PCStore – Đồ án Lập trình Web, Nhóm 8

Website thương mại điện tử nhiều cửa hàng chuyên máy tính, linh kiện và phụ kiện. Bản tài liệu đồng bộ ngày **02/01/2027** từ `ProjectLapTrinhWeb_Nhom8.zip`. Mã ứng dụng, template, SQL và kiểm thử được giữ nguyên theo ZIP đầu vào; các thay đổi lần bàn giao này nằm trong README và docs.

## Thành viên và phân công

| Sinh viên | MSSV | Vai trò | Phạm vi |
|---|---|---|---|
| Phạm Trung Kiên | 24110030 | Guest / User | Catalog, OTP, đăng nhập, hồ sơ, giỏ, checkout, tương tác, giao diện chatbot |
| Nguyễn Hồng Thành Khương | 24110029 | Vendor / Manager | Shop, catalog, đơn shop, khuyến mãi, doanh thu, kiểm tra catalog chatbot |
| Nguyễn Hữu Vinh | 24110066 | Admin / Shipper | Quản trị, giao nhận, VNPAY, JWT, WebSocket, tích hợp chatbot, kiểm thử liên role |

Đây là phân công nhiệm vụ, không phải chứng nhận tác giả từng dòng mã/commit. Xem [phân công](docs/PHAN_CONG.md), [báo cáo Word](docs/BAO_CAO.docx) và [GitHub](docs/GITHUB.md).

## Công nghệ và kiến trúc

- Java 17 (JDK 17 hoặc 21), Spring Boot 3.5.7, Maven Wrapper, Spring MVC, Thymeleaf; Bootstrap 5, template Start Bootstrap Shop Homepage được tùy biến, fragment chung.
- Spring Security, BCrypt cost 12, CSRF, session web; API JWT stateless, validation và phân quyền tại service.
- Spring Data JPA/Hibernate, MySQL mặc định (H2 profile demo/test), transaction, khóa tồn kho, lịch sử trạng thái.
- SMTP Email OTP, COD/VNPAY Sandbox, Cloudinary khi có cấu hình, WebSocket thông báo đơn, Ollama tùy chọn.

![Kiến trúc ba tầng và tích hợp](docs/diagrams/architecture_current.png)

`web/` (Controller) → `service/` (nghiệp vụ, quyền, transaction) → `repository/` (JPA) → MySQL. `domain/` chứa entity; `config/` bảo mật và cấu hình; `resources/templates/` giao diện; `resources/static/` tài nguyên; `src/test/` kiểm thử. Chi tiết: [KIEN_TRUC](docs/KIEN_TRUC.md).

## Chức năng

| Role | Tính năng |
|---|---|
| Guest | Trang chủ sản phẩm đã bán >10, giảm dần theo sold, phân trang; tìm/lọc, chi tiết, shop, đăng ký, chatbot |
| User | Guest + top 20 mới/bán chạy/đánh giá/yêu thích có phân trang; profile, nhiều địa chỉ; giỏ DB, mua ngay; coupon, COD/VNPAY; lịch sử trạng thái, xác nhận nhận hàng, yêu thích/đã xem, review 1–5 sao, tối thiểu 50 ký tự, ảnh/video; trả hàng |
| Vendor | Quyền mua hàng User; đăng ký shop chờ duyệt, trang shop, sản phẩm riêng, đơn shop, chương trình khuyến mãi, doanh thu |
| Manager | Quản lý shop được gán, khách đã đặt tại shop, sản phẩm, đơn, coupon, chiết khấu; danh mục và nhà vận chuyển dùng chung |
| Admin | Toàn hệ thống: tài khoản/role, duyệt shop, gán Manager, sản phẩm, danh mục, chiết khấu, coupon global, nhà vận chuyển, xử lý hoàn tiền |
| Shipper | Đơn được phân công, thống kê, nhận hàng → đang giao → đã giao |

Luồng chính: NEW → CONFIRMED → PICKED_UP → SHIPPING → DELIVERED. Có CANCELED, RETURN_REQUESTED, RETURNED, REFUNDED theo điều kiện. VNPAY chỉ xác nhận thanh toán qua IPN hợp lệ; hoàn tiền ghi nhận thủ công có chứng từ, không phải API chuyển tiền. MOMO không triển khai; lựa chọn COD và VNPAY theo đề.

## Cài đặt nhanh trên Windows / IntelliJ IDEA

1. Giải nén, mở **thư mục pcstore chứa pom.xml**, chọn import Maven. JDK 17/21, Project SDK và language level 17; target bytecode 17, không đặt 5. Reload Maven.
2. Mở MySQL Workbench, kết nối MySQL Server; lần đầu chạy toàn bộ `database/01-vscode-mysql.sql`. Nếu đã có database, giữ dữ liệu và backup, không reset.
3. Nếu chưa có cấu hình riêng, tại PowerShell:
   ```powershell
   Copy-Item pcstore-local.properties.example pcstore-local.properties
   ```
   Điền DB_USERNAME, DB_PASSWORD, DB_URL theo máy. Không ghi đè cấu hình cũ.
4. Chạy `vn.pcstore.PcStoreApplication` bằng nút Run (Shift+F10 nếu run configuration đã chọn), hoặc:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   Đợi Started PcStoreApplication; mở http://localhost:8080. Muốn http://pcstore.vn:8080, chạy `Cai_Dat_PCStore.bat` bằng quyền Administrator một lần; xem [tên miền local](docs/TEN_MIEN_LOCAL.md). Không phải domain Internet thật.
5. Chưa có MySQL? Chạy `run-demo.bat` (H2 độc lập, OTP console). Không dùng H2 để chứng minh SMTP/MySQL thật.

Xem thiết lập đầy đủ, tài khoản demo, SMTP, VNPAY, IntelliJ, Ollama, xử lý lỗi: **[HUONG_DAN_SETUP.md](docs/HUONG_DAN_SETUP.md)**. Có thể dùng VS Code theo [CHAY_VSCODE_MYSQL.md](docs/CHAY_VSCODE_MYSQL.md).

## OTP, thanh toán và chatbot

### OTP email
Trong pcstore-local.properties, bật MAIL_MODE=smtp + thông tin SMTP, Gmail App Password. Restart, đăng ký bằng email nhận khác, nhập mã OTP, thử quên mật khẩu. Profile demo ghi OTP ra console, không gửi inbox.

### VNPAY Sandbox
Đặt VNPAY_TMN_CODE, VNPAY_HASH_SECRET, VNPAY_URL đúng email sandbox. Dùng ngrok HTTPS trỏ cổng 8080 khi cần IPN. BASE_URL là origin HTTPS của tunnel (không dấu / cuối). Return URL: `<BASE_URL>/payments/vnpay/return`; IPN: `<BASE_URL>/payments/vnpay/ipn`. Chạy backend và tunnel, truy cập **cùng origin HTTPS trong cả phiên thử**; localhost và ngrok có cookie khác nhau. Mã cấu hình đã có forward-headers-strategy: native và CSP form-action cho hai host sandbox. Không bỏ CSRF hoặc kiểm tra chữ ký. Xem [setup](docs/HUONG_DAN_SETUP.md) để kiểm PAID và xử lý lỗi đăng nhập/đăng xuất. Không dùng thẻ thật.

### Trợ lý PCStore
Widget **Trợ lý PC**, đường dẫn /chatbot, GET trang + POST /chatbot/ask hoặc /chatbot/message. Catalog trực tiếp MySQL: mỗi câu hỏi đọc dữ liệu đang công khai, lọc tên/brand/SKU/danh mục/giá/tồn, tối đa 5 thẻ sau xếp hạng. Vendor lưu sản phẩm mới hợp lệ thì có thể tra ngay, không huấn luyện lại AI. Hỏi “Chuột Razer còn hàng không?”, “Màn hình dưới 3 triệu”, “Tai nghe”, “Ghế gaming”.
 
Để bật AI kiến thức chung, cài Ollama, chạy `ollama pull qwen2.5:3b` và `ollama list`; hỏi **“Cách chọn tai nghe?”** để nhận nhãn AI · Ollama. Giá và tồn luôn do catalog, không phải LLM. Khi Ollama tắt, catalog vẫn hoạt động; tư vấn chung hiển thị nhãn không dùng AI. Xem [hướng dẫn chatbot](docs/HUONG_DAN_CHATBOT.md).

## Kiểm thử và trạng thái nghiệm thu

```powershell
.\mvnw.cmd test
.\mvnw.cmd "-Dtest=ChatbotTests,OllamaChatClientTests" test
```

- Log 69 ca ngày 30/12/2026 chỉ là kết quả lịch sử, không phải toàn bộ phiên bản mới.
- Lần sửa chatbot 02/01/2027: 13/13 parser + 25/25 catalog fixture, Java parse-only 83 tệp, JS mock/cú pháp PASS. Full Maven bị chặn tải dependency trong môi trường hỗ trợ; không tuyên bố bản này pass toàn bộ.
- Người dùng đã báo chatbot hoạt động, cổng sandbox và Return URL xuất hiện, nhưng cần xác nhận IPN/PAID, login/logout sau return, email thật và dữ liệu mới trên chính máy nhóm.
- Xem [kết quả](docs/KET_QUA_CAP_NHAT.md), [checklist CSV](docs/CHECKLIST_KIEM_THU.csv), [kiểm thử](docs/HUONG_DAN_KIEM_THU.md), [đối chiếu yêu cầu](docs/DOI_CHIEU_YEU_CAU.md).

## Tài liệu nộp

| File | Nội dung |
|---|---|
| docs/BAO_CAO.docx | Báo cáo chi tiết giữ bìa gốc, sơ đồ, source, giao diện, setup, nhật ký prompt |
| docs/BAO_CAO.md và BAO_CAO_TV1–TV3.md | Báo cáo cá nhân theo role |
| docs/KIEN_TRUC.md, diagrams/ | Kiến trúc, ERD, sơ đồ hoạt động có DOT/PNG, code và UI minh họa |
| docs/HUONG_DAN_SETUP.md | Hướng dẫn setup toàn bộ |
| docs/HUONG_DAN_CHATBOT.md | Test catalog động và Ollama |
| docs/PROMPT_AI.md | Prompt thực tế đã trích, không chứa secret |
| docs/PHAN_CONG.md, GITHUB.md | Phân công và quy trình commit thật |
| docs/DOI_CHIEU_YEU_CAU.md | Ma trận yêu cầu/triển khai và giới hạn |
| docs/test-results/ | Log lịch sử (không sửa để tạo kết quả giả) |

**Bảo mật:** không commit pcstore-local.properties, .env, token ngrok, secret VNPAY, SMTP App Password hoặc JWT secret. Nếu đã chia sẻ bí mật, thu hồi/đổi ngay. Không mở tunnel demo chứa dữ liệu người dùng/thông tin thật; tài khoản mẫu có mật khẩu công khai nên chỉ dùng data thử cô lập, tắt tunnel sau demo. Backup DB và uploads trước khi thay project. File ZIP tài liệu không mang cấu hình cá nhân, database runtime hay lịch sử Git.
