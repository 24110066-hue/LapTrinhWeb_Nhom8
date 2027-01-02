# PCStore – Website bán phụ kiện công nghệ và máy tính

**Đồ án Lập trình Web – Nhóm 8**  
Trường Đại học Sư phạm Kỹ thuật TP. Hồ Chí Minh – Khoa Công nghệ thông tin  
Lớp học phần: WEBR330479 · Giảng viên hướng dẫn: Nguyễn Thanh Tuấn

PCStore là website bán linh kiện, máy tính và phụ kiện công nghệ theo mô hình nhiều cửa hàng. Người mua có thể tìm kiếm, so sánh, đặt hàng và theo dõi đơn; người bán quản lý sản phẩm, khuyến mãi, đơn hàng và doanh thu. Hệ thống phân quyền giữa khách hàng, người bán, quản lý, quản trị viên và nhân viên giao hàng.

## 1. Thành viên và phân công

| Thành viên | MSSV | Vai trò | Đóng góp |
|---|---|---|---|
| Nguyễn Hồng Thành Khương | 24110029 | Vendor, Manager | 33,33% |
| Phạm Trung Kiên | 24110030 | Guest, User | 33,33% |
| Nguyễn Hữu Vinh | 24110066 | Admin, Shipper | 33,33% |

Tỷ lệ phân công được chia đều, làm tròn đến hai chữ số thập phân. Xem chi tiết tại [PHAN_CONG.md](docs/PHAN_CONG.md).

Repository của nhóm: [LapTrinhWeb_Nhom8](https://github.com/24110066-hue/LapTrinhWeb_Nhom8). Mỗi thành viên quản lý phần việc trên nhánh riêng, kiểm thử rồi tạo Pull Request hợp nhất vào main; xem [hướng dẫn GitHub](docs/GITHUB.md).

## 2. Các chức năng chính

| Vai trò | Chức năng |
|---|---|
| Guest | Trang chủ sản phẩm đã bán trên 10, sắp xếp giảm dần theo số bán; duyệt danh mục/gian hàng, tìm kiếm theo tên, hãng, SKU, mã sản phẩm; lọc giá và xem chi tiết; đăng ký tài khoản. |
| User | Đăng nhập/đăng xuất, khôi phục mật khẩu; hồ sơ, nhiều địa chỉ; top 20 mới/bán chạy/đánh giá/yêu thích có phân trang, giỏ lưu DB, mua ngay, voucher, COD/VNPAY, lịch sử đơn, yêu thích/đã xem; nhận hàng, đánh giá 1–5 sao, bình luận tối thiểu 50 ký tự và media với sản phẩm đủ điều kiện. |
| Vendor | Quyền mua hàng của User; đăng ký shop, chỉnh thông tin shop, quản lý sản phẩm/giá/tồn kho, đơn hàng, voucher/khuyến mãi, doanh thu shop. |
| Manager | Quản lý các shop được phân công; sản phẩm, đơn hàng và người mua từng giao dịch tại shop; danh mục, nhà vận chuyển, chiết khấu và khuyến mãi theo phạm vi được cấp. |
| Admin | Quản lý tài khoản, phân quyền, duyệt shop, gán Manager, sản phẩm/danh mục, chiết khấu, coupon toàn hệ thống, đơn vị vận chuyển và hoàn tiền theo nghiệp vụ. |
| Shipper | Xem đơn được phân công; cập nhật lấy hàng, đang giao và đã giao; thống kê đơn theo trạng thái. |

Đăng ký và quên mật khẩu sử dụng OTP email; mật khẩu được băm BCrypt. Các quyền truy cập được kiểm tra ở backend, không chỉ ẩn nút trên giao diện. User/Vendor có thể mua hàng theo luồng dùng chung. Đơn hủy, trả hàng và hoàn tiền được xử lý theo trạng thái và quyền; hoàn tiền ghi nhận thủ công, không tự chuyển tiền qua API.

### Chức năng mở rộng

- **Build PC** (`/build-pc`): chọn 7 nhóm linh kiện, gợi ý theo ngân sách, kiểm tồn kho và xung đột socket/DDR nếu đủ thông tin; thêm cấu hình vào giỏ. Không bảo đảm tương thích toàn bộ khi thiếu thông số.
- **So sánh sản phẩm** (`/compare`): đối chiếu 2–4 sản phẩm cùng danh mục theo giá, thương hiệu, shop, tồn kho, đánh giá và thông số.
- **Chatbot AI** (`/chatbot`): tra cứu catalog công khai trực tiếp từ DB, kể cả sản phẩm mới được Vendor thêm; hỗ trợ gợi ý Build PC và kiến thức chung qua Ollama.
- **Dashboard** (`/work`): KPI, biểu đồ doanh thu theo ngày, trạng thái đơn, kỳ so sánh, top 5 sản phẩm theo số lượng bán trong đơn đủ điều kiện, cảnh báo tồn kho và CSV. Vendor/Manager chỉ xem phạm vi shop, Admin toàn hệ thống; Shipper chỉ xem đơn được phân công.
- **Phiếu đơn hàng PDF** (`/orders/{id}/invoice.pdf`): sử dụng dữ liệu đơn hàng đã lưu; kiểm quyền người mua hoặc người quản lý shop. Đây là chứng từ minh họa, không phải hóa đơn điện tử GTGT.
- **JWT, WebSocket, Cloudinary**: xác thực API, thông báo trạng thái đơn sau commit và lưu ảnh khi cấu hình dịch vụ; có phương án lưu ảnh local.

Dashboard chỉ ghi nhận doanh thu cho đơn DELIVERED, PAID và có ngày giao; lấy giá, giảm giá và tỷ lệ chiết khấu được lưu tại thời điểm đặt. Xem [quy ước và ví dụ đối soát](docs/KIEM_THU_DASHBOARD.md).

## 3. Công nghệ và kiến trúc

| Thành phần | Công nghệ |
|---|---|
| Backend | Java 17, Spring Boot 3.5.7, Spring MVC |
| Giao diện | Thymeleaf, HTML/CSS/JavaScript, Bootstrap 5 |
| Dữ liệu | MySQL, Spring Data JPA, Hibernate |
| Bảo mật | Spring Security, BCrypt, CSRF, JWT |
| Tích hợp | Gmail SMTP, VNPAY Sandbox, Ollama, WebSocket, Cloudinary |
| Kiểm thử | JUnit, Spring Boot Test, MockMvc, H2 |
| Môi trường | IntelliJ IDEA hoặc VS Code, Maven Wrapper, Git/GitHub |

Kiến trúc 3 tầng: trình duyệt → Controller (nhận HTTP, điều hướng) → Service (validation, nghiệp vụ, phân quyền, transaction) → Repository (JPA, truy xuất dữ liệu). Domain chứa entity và mô hình dữ liệu; config chứa cấu hình Spring Security và các tích hợp.

![Kiến trúc PCStore](docs/diagrams/architecture_current.png)

```text
pcstore/
├── src/
│   ├── main/
│   │   ├── java/vn/pcstore/
│   │   │   ├── config/
│   │   │   ├── domain/
│   │   │   ├── repository/
│   │   │   ├── service/
│   │   │   └── web/
│   │   └── resources/
│   │       ├── static/
│   │       ├── templates/
│   │       └── application*.yml
│   └── test/
├── database/
├── docs/
├── uploads/
├── pom.xml
├── mvnw.cmd
├── pcstore-local.properties.example
└── README.md
```

## 4. Cài đặt và chạy trên Windows

### Chuẩn bị

JDK 17 (hoặc JDK 21), MySQL Server + Workbench, IntelliJ IDEA, Internet để tải thư viện Maven lần đầu. Có thể dùng VS Code theo [hướng dẫn riêng](docs/CHAY_VSCODE_MYSQL.md).

Giải nén vào đường dẫn không dấu, ví dụ `D:\LapTrinhWeb_Nhom8`. Mở thư mục chứa `pom.xml`.

### Cơ sở dữ liệu

Nếu cài mới, mở MySQL Workbench và chạy `database/01-vscode-mysql.sql`. Nếu đang dùng DB PCStore, giữ nguyên schema và thư mục uploads; không chạy lại script xóa/khởi tạo DB chỉ để cập nhật mã nguồn.

### Cấu hình local

File `pcstore-local.properties` được cấu hình riêng trên mỗi máy, không lưu trong repository. Nếu đã có file đang chạy tốt, hãy giữ nguyên; chỉ tạo file khi chưa có:

```powershell
if (!(Test-Path pcstore-local.properties)) {
    Copy-Item pcstore-local.properties.example pcstore-local.properties
}
```

Ví dụ các trường cấu hình DB (điền theo máy):

```properties
DB_URL=jdbc:mysql://127.0.0.1:3306/pcstore_vscode?sslMode=DISABLED&allowPublicKeyRetrieval=true&connectionTimeZone=UTC
DB_USERNAME=pcstore_vscode
DB_PASSWORD=<mat_khau_DB>
BASE_URL=http://pcstore.vn:8080
```

Nếu file hiện tại đã chạy tốt thì không ghi đè mật khẩu hoặc khóa dịch vụ bằng giá trị mẫu. Không commit file local, `.env` hoặc khóa bí mật lên GitHub.

### Khởi động

IntelliJ: chọn Project SDK/JDK 17 hoặc 21, language level và bytecode target 17; Reload All Maven Projects. Chạy `vn.pcstore.PcStoreApplication` bằng nút Run hoặc dùng Terminal PowerShell:

```powershell
java -version
.\mvnw.cmd -version
.\mvnw.cmd "-Dmaven.compiler.proc=full" spring-boot:run
```

Chờ log Started PcStoreApplication rồi mở:

- [http://localhost:8080](http://localhost:8080)
- [http://pcstore.vn:8080](http://pcstore.vn:8080) (sau khi cấu hình hosts; xem [TEN_MIEN_LOCAL.md](docs/TEN_MIEN_LOCAL.md)).

Nếu chỉ cần demo độc lập, dừng server hiện tại rồi chạy `run-demo.bat` (profile demo H2 và dữ liệu mẫu). Không dùng tài khoản demo qua tunnel công khai. Các tài khoản MySQL thực tế phụ thuộc DB của nhóm.

## 5. Tích hợp dịch vụ

### Email OTP

Bật xác minh hai bước cho Gmail và tạo mật khẩu ứng dụng tại https://myaccount.google.com/apppasswords. Cấu hình `pcstore-local.properties` (không cần đổi nếu đang gửi thư được):

```properties
MAIL_MODE=smtp
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_AUTH=true
MAIL_TLS=true
MAIL_USERNAME=your_email@gmail.com
MAIL_PASSWORD=your_app_password
MAIL_FROM=your_email@gmail.com
```

Khởi động lại ứng dụng. Đăng ký email nhận thử, kiểm inbox/spam và nhập OTP. Mã 6 chữ số, hiệu lực 10 phút, dùng một lần; thử quên mật khẩu và OTP sai/hết hạn. Profile demo chỉ ghi OTP vào console, không phải gửi email thật.

### VNPAY Sandbox

Điền merchant test trong file local (COD vẫn sử dụng được nếu chưa cấu hình VNPAY).

```properties
VNPAY_TMN_CODE=<merchant_test>
VNPAY_HASH_SECRET=<secret_test>
VNPAY_URL=https://sandbox.vnpaytest.vn/paymentv2/vpcpay.html
```

Khi cần demo thanh toán, chạy server và mở thêm PowerShell:

```powershell
ngrok http 8080
```

Copy địa chỉ Forwarding HTTPS vào BASE_URL, cập nhật Return URL `/payments/vnpay/return` và IPN URL `/payments/vnpay/ipn` theo origin HTTPS của tunnel. Restart PCStore, truy cập qua cùng origin ngrok để đăng nhập, thanh toán và đăng xuất. Return chỉ hiển thị kết quả; IPN hợp lệ mới cập nhật trạng thái đã thanh toán. Chỉ dùng thông tin và thẻ test; không dùng tiền thật. Chi tiết tại [HUONG_DAN_SETUP.md](docs/HUONG_DAN_SETUP.md).

### Chatbot Ollama

Cài Ollama tại https://ollama.com/download rồi chạy:

```powershell
ollama pull qwen2.5:3b
ollama list
```

```properties
CHATBOT_MODE=auto
CHATBOT_MODEL=qwen2.5:3b
```

Nếu đã tải model, không cần tải lại. Khi Ollama chưa chạy, phần tra cứu catalog và gợi ý cấu hình theo quy tắc vẫn có thể sử dụng; tư vấn kiến thức chung phụ thuộc model. Thử hỏi tên/SKU sản phẩm, ngân sách Build PC hoặc hỏi sản phẩm Vendor mới thêm để đối chiếu giá/tồn kho. Xem [HUONG_DAN_CHATBOT.md](docs/HUONG_DAN_CHATBOT.md).

## 6. Kiểm thử và kịch bản nghiệm thu

Chạy tại thư mục có `pom.xml`:

```powershell
.\mvnw.cmd "-Dmaven.compiler.proc=full" "-DforkCount=1" "-DreuseForks=false" clean test
```

Phiên bản nâng cấp có 111 khai báo `@Test` trong 16 lớp kiểm thử. Bản hợp nhất trước nâng cấp được nhóm báo đã chạy 94 test thành công; đây là kết quả lịch sử, không thay thế kết quả kiểm thử phiên bản hiện tại.

| Thành viên | Kiểm thử trọng tâm |
|---|---|
| Kiên | GuestUserCatalogTests, EmailOtpTests, BuyNowTests, ShoppingToolsTests; tìm kiếm, đăng ký, giỏ, giao diện khách hàng |
| Khương | VendorManagerTests, CompletionTests, DashboardRevenueTests; CRUD, phạm vi shop, coupon, thống kê và đối soát |
| Vinh | MarketplaceTests, PaymentCheckoutTests, TransportTests, ChatbotTests; phân quyền, thanh toán, shipper, WebSocket và chatbot |

Kịch bản demo: Guest tìm sản phẩm → đăng ký/OTP → User mua COD/VNPAY và áp voucher → Vendor xác nhận → phân công Shipper → cập nhật giao → User xác nhận nhận hàng và đánh giá → Vendor/Admin xem doanh thu và CSV. Kiểm tra thử tài khoản sai quyền không truy cập được dữ liệu shop/đơn người khác. Demo Build PC, so sánh, chatbot và phiếu PDF. Kiểm tra responsive trên điện thoại.

Lưu log Maven và ảnh thử nghiệm thực tế; không ghi PASS nếu chưa chạy. Xem [CHECKLIST_KIEM_THU.csv](docs/CHECKLIST_KIEM_THU.csv).

## 7. Tài liệu

| Nội dung | Tệp |
|---|---|
| Báo cáo chung | [BAO_CAO.md](docs/BAO_CAO.md) |
| Báo cáo Kiên – Guest/User | [BAO_CAO_TV1.md](docs/BAO_CAO_TV1.md) |
| Báo cáo Khương – Vendor/Manager | [BAO_CAO_TV2.md](docs/BAO_CAO_TV2.md) |
| Báo cáo Vinh – Admin/Shipper | [BAO_CAO_TV3.md](docs/BAO_CAO_TV3.md) |
| Phân công và GitHub | [PHAN_CONG.md](docs/PHAN_CONG.md), [GITHUB.md](docs/GITHUB.md) |
| Khảo sát, phân tích, thiết kế | [KHAO_SAT_PHAN_TICH_THIET_KE.md](docs/KHAO_SAT_PHAN_TICH_THIET_KE.md) |
| Kiến trúc, ERD, sơ đồ hoạt động | [KIEN_TRUC.md](docs/KIEN_TRUC.md) |
| Cài đặt, chatbot, nâng cấp | [HUONG_DAN_SETUP.md](docs/HUONG_DAN_SETUP.md), [NANG_CAP_PCSTORE.md](docs/NANG_CAP_PCSTORE.md) |
| Đối chiếu yêu cầu và kiểm thử | [DOI_CHIEU_YEU_CAU.md](docs/DOI_CHIEU_YEU_CAU.md), [HUONG_DAN_KIEM_THU.md](docs/HUONG_DAN_KIEM_THU.md), [KET_QUA_CAP_NHAT.md](docs/KET_QUA_CAP_NHAT.md) |
| Nhật ký sử dụng AI | [PROMPT_AI.md](docs/PROMPT_AI.md) |

## 8. Phạm vi và lưu ý

Dự án nhằm vận dụng kiến thức Lập trình Web về kiến trúc 3 tầng, cơ sở dữ liệu, bảo mật, giao diện responsive, tích hợp dịch vụ, kiểm thử và quản lý mã nguồn. VNPAY chỉ chạy Sandbox, chưa tích hợp MOMO; việc hoàn tiền ghi nhận thủ công. Không công khai cấu hình bí mật hoặc dữ liệu khách hàng. Kết quả nghiệm thu được xác định bằng chạy thử trên môi trường thực tế và vấn đáp của nhóm.
