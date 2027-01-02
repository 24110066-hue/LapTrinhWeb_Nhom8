# PCStore - Website bán máy tính và linh kiện

Đồ án môn Lập trình Web - Nhóm 8, Trường Đại học Sư phạm Kỹ thuật TP. Hồ Chí Minh.

PCStore là website bán máy tính, linh kiện và phụ kiện theo mô hình nhiều cửa hàng. Khách hàng có thể tìm kiếm sản phẩm, đặt hàng và theo dõi giao hàng. Hệ thống hỗ trợ quản lý cửa hàng, thanh toán trực tuyến và tư vấn sản phẩm qua chatbot.

## Thành viên nhóm

| Họ và tên | MSSV | Phân công |
| --- | --- | --- |
| Phạm Trung Kiên | 24110030 | Guest, User |
| Nguyễn Hồng Thành Khương | 24110029 | Vendor, Manager |
| Nguyễn Hữu Vinh | 24110066 | Admin, Shipper |

## Chức năng chính

- **Guest:** xem danh mục, tìm kiếm, lọc và xem chi tiết sản phẩm, đăng ký tài khoản.
- **User:** xác thực email, quản lý thông tin cá nhân, giỏ hàng, đặt hàng, thanh toán, theo dõi đơn và đánh giá sản phẩm.
- **Vendor:** đăng ký cửa hàng, quản lý sản phẩm, tồn kho, đơn hàng, khuyến mãi và doanh thu.
- **Manager:** quản lý sản phẩm, đơn hàng, khách hàng và khuyến mãi của cửa hàng được phân công.
- **Admin:** quản lý tài khoản, phân quyền, duyệt cửa hàng, danh mục, đơn vị vận chuyển và xử lý hoàn tiền.
- **Shipper:** nhận đơn được phân công và cập nhật trạng thái giao hàng.

Ngoài ra, website có thanh toán VNPAY Sandbox, xác thực OTP qua email, thông báo WebSocket và chatbot tra cứu sản phẩm, tư vấn linh kiện bằng Ollama.

## Công nghệ sử dụng

| Thành phần | Công nghệ |
| --- | --- |
| Backend | Java 17, Spring Boot 3.5.7, Spring MVC |
| Frontend | Thymeleaf, Bootstrap 5, HTML, CSS, JavaScript |
| Database | MySQL, Spring Data JPA, Hibernate |
| Bảo mật | Spring Security, BCrypt, JWT cho API |
| Tích hợp | Gmail SMTP, VNPAY Sandbox, WebSocket, Ollama |
| Kiểm thử | JUnit, Spring Boot Test, H2 |

Project được tổ chức theo mô hình ba tầng: Controller, Service và Repository.

```text
src/main/java/vn/pcstore/
  web/          Controller
  service/      Xử lý nghiệp vụ
  repository/   Truy xuất dữ liệu
  domain/       Entity
  config/       Cấu hình hệ thống
src/main/resources/
  templates/    Giao diện Thymeleaf
  static/       CSS, JavaScript và tài nguyên
src/test/       Kiểm thử
database/       Script MySQL
docs/           Báo cáo và tài liệu hướng dẫn
```

## Cài đặt và chạy project

Yêu cầu: JDK 17, MySQL Server, Git và IntelliJ IDEA hoặc VS Code. Project có sẵn Maven Wrapper.

**1. Clone repository**

```powershell
git clone https://github.com/24110066-hue/LapTrinhWeb_Nhom8.git
cd LapTrinhWeb_Nhom8
```

Mở thư mục chứa `pom.xml` trong IDE và chọn JDK 17.

**2. Cấu hình database**

Mở MySQL Workbench và chạy `database/01-vscode-mysql.sql` nếu cài đặt lần đầu. Nếu đã có database đang sử dụng thì không cần tạo lại.

Tạo file cấu hình riêng nếu chưa có:

```powershell
Copy-Item pcstore-local.properties.example pcstore-local.properties
```

Điền `DB_URL`, `DB_USERNAME` và `DB_PASSWORD` theo MySQL trên máy.

**3. Chạy ứng dụng**

```powershell
.\mvnw.cmd spring-boot:run
```

Truy cập [http://localhost:8080](http://localhost:8080). Nếu muốn dùng địa chỉ `http://pcstore.vn:8080`, chạy `Cai_Dat_PCStore.bat` bằng quyền Administrator để cấu hình tên miền local.

Có thể chạy `run-demo.bat` để thử nhanh với H2 khi chưa cài MySQL.

## Cấu hình các chức năng tích hợp

### Email OTP

Trong `pcstore-local.properties`, đặt `MAIL_MODE=smtp` và cấu hình `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` theo tài khoản gửi mail. Với Gmail, sử dụng mật khẩu ứng dụng và bật xác minh hai bước.

### VNPAY Sandbox

Điền thông tin merchant thử nghiệm vào `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET` và `VNPAY_URL`.

Khi demo thanh toán, mở thêm PowerShell và chạy:

```powershell
ngrok http 8080
```

Đặt `BASE_URL` bằng địa chỉ HTTPS ngrok đang cấp, không có dấu `/` ở cuối. Cấu hình Return URL và IPN tương ứng:

```text
<BASE_URL>/payments/vnpay/return
<BASE_URL>/payments/vnpay/ipn
```

Khởi động lại ứng dụng nếu thay đổi cấu hình. Truy cập website bằng cùng địa chỉ HTTPS trong suốt phiên thanh toán và giữ ngrok hoạt động. Chỉ sử dụng thẻ thử nghiệm Sandbox.

### Chatbot

Chatbot lấy thông tin sản phẩm, giá và tồn kho từ database. Ollama được dùng cho các câu hỏi tư vấn kiến thức chung về máy tính và linh kiện.

Sau khi cài Ollama, tải model:

```powershell
ollama pull qwen2.5:3b
```

Chạy `ollama serve` nếu dịch vụ chưa hoạt động. Cấu hình `CHATBOT_MODE=auto` và `CHATBOT_MODEL=qwen2.5:3b` trong file cấu hình local.

## Kiểm thử

```powershell
.\mvnw.cmd "-Dmaven.compiler.proc=full" "-DforkCount=1" "-DreuseForks=false" clean test
```

Kết quả ngày 02/01/2027 trên máy Vinh và Khương:

```text
Tests run: 94, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Các lớp test được chạy bằng JVM riêng để tránh lỗi timeout WebSocket đã gặp khi chạy chung. Kết quả trên không thay thế việc kiểm tra các dịch vụ thực tế như MySQL, SMTP và VNPAY.

## Tài liệu và đóng góp

- [Báo cáo đồ án](docs/BAO_CAO.docx)
- [Hướng dẫn cài đặt chi tiết](docs/HUONG_DAN_SETUP.md)
- [Kiến trúc hệ thống](docs/KIEN_TRUC.md)
- [Hướng dẫn chatbot](docs/HUONG_DAN_CHATBOT.md)
- [Kiểm thử Guest/User](docs/KIEM_TRA_GUEST_USER_KIEN.md)
- [Kiểm thử Vendor/Manager](docs/KIEM_TRA_VENDOR_MANAGER_KHUONG.md)
- [Lịch sử commit](https://github.com/24110066-hue/LapTrinhWeb_Nhom8/commits/main/)
- [Pull Request Guest/User](https://github.com/24110066-hue/LapTrinhWeb_Nhom8/pull/1) và [Pull Request Vendor/Manager](https://github.com/24110066-hue/LapTrinhWeb_Nhom8/pull/2)

Không đưa `pcstore-local.properties`, mật khẩu database, mật khẩu ứng dụng Gmail, khóa VNPAY hoặc token ngrok lên GitHub.
