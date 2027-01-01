# Chạy PC Store bằng VS Code và MySQL Workbench

**Học phần: Lập trình Web – Nhóm 8**

Bản này dùng mặc định MySQL tại `127.0.0.1:3306` với schema `pcstore_vscode`. Workbench dùng để kết nối và thao tác trên MySQL Server. VS Code chạy ứng dụng Spring Boot.

## 1. Tạo database trong Workbench

1. Mở **Local instance MySQL80**. Nhập mật khẩu `root` bạn đã đặt lúc cài MySQL nếu Workbench hỏi.
2. Chọn **File → Open SQL Script** và mở `database/01-vscode-mysql.sql` trong thư mục vừa giải nén.
3. Bấm **tia sét chạy toàn bộ script**. Kết quả cuối hiện `pcstore_vscode`.
4. Bấm Refresh ở khu vực **Schemas** nếu chưa thấy `pcstore_vscode`. Bảng xuất hiện sau lần đầu Spring Boot chạy thành công.

Script tạo tài khoản database `pcstore_vscode` dành cho ứng dụng. Kết nối Workbench có thể tiếp tục dùng `root`. Nếu bạn đã đổi mật khẩu của tài khoản ứng dụng hoặc chạy MySQL trên cổng khác, sao chép `pcstore-local.properties.example` thành `pcstore-local.properties`, bỏ dấu `#` trước dòng cần sửa rồi điền `DB_URL`, `DB_USERNAME` hoặc `DB_PASSWORD` tương ứng. Chạy lại script tạo database giữ nguyên mật khẩu của tài khoản đã tồn tại.

## 2. Mở đúng thư mục trong VS Code

1. Giải nén ZIP. Chọn **File → Open Folder** rồi mở thư mục `pcstore` chứa `pom.xml`, `src`, `.vscode` và `mvnw.cmd`.
2. Cài **Extension Pack for Java** và **Spring Boot Extension Pack** ở tab Extensions. Project đã có danh sách extension đề xuất.
3. Chọn **Terminal → New Terminal**, kiểm tra `java -version`. Project biên dịch đích Java 17 và có thể chạy với JDK 17 hoặc 21. Nếu VS Code chưa nhận JDK, mở **Ctrl+Shift+P → Java: Configure Java Runtime** và chọn JDK đã cài. Với VS Code dùng bản extension Java không kèm runtime, dùng JDK 21 cho Java Language Server.
4. Chờ VS Code nhập Maven project và tải dependency. Lần đầu cần Internet. Project có Maven Wrapper và Tomcat nhúng nên hai phần này đã có đường chạy từ project.

## 3. Khởi động website

Trước lần đầu sử dụng tên miền local, bấm chuột phải `Cai_Dat_PCStore.bat` → **Run as administrator**. Xem [TEN_MIEN_LOCAL.md](TEN_MIEN_LOCAL.md).

Cách chính: mở **Run and Debug** bằng `Ctrl+Shift+D`, chọn **PC Store - MySQL** rồi bấm **F5**. Bạn cũng có thể mở **Spring Boot Dashboard → Apps** và bấm Start trên `pcstore`. Hai cách đều chạy `vn.pcstore.PcStoreApplication` với cấu hình MySQL mặc định.

Cách chạy từ PowerShell trong thư mục chứa `pom.xml`:

```powershell
.\mvnw.cmd spring-boot:run
```

Chờ log có `Started PcStoreApplication`. Mở [http://pcstore.vn:8080](http://pcstore.vn:8080). Lần đầu JPA tạo bảng và tự nạp 36 sản phẩm, 3 cửa hàng cùng tài khoản mẫu. Đăng nhập thử bằng `user@pcstore.vn` và `Demo@12345`. Xem cấu hình seed và tài liệu kiểm thử; không dùng tài khoản mẫu trong môi trường công khai.

Để xem dữ liệu đã được ghi vào MySQL, mở `database/02-kiem-tra-du-lieu.sql` trong Workbench và chạy toàn bộ. Sau khi thêm sản phẩm vào giỏ và đặt một đơn COD, chạy lại truy vấn đơn hàng để thấy đơn mới. Dừng và mở lại ứng dụng để kiểm tra dữ liệu vẫn còn.

Trong lúc sửa website, mở đường dẫn `pcstore.vn:8080` sau khi Spring Boot đã chạy. Thymeleaf cần server để đọc model, render dữ liệu và xử lý đăng nhập.

## 4. Thử OTP, Cloudinary và VNPAY

Sao chép file mẫu rồi điền các mục muốn bật:

```powershell
if (!(Test-Path pcstore-local.properties)) { Copy-Item pcstore-local.properties.example pcstore-local.properties }
```

| Tích hợp | Dùng ngay trên máy phát triển | Khi trình diễn dịch vụ thật |
| --- | --- | --- |
| Email OTP | Mặc định SMTP thật, cần email gửi và mật khẩu ứng dụng | Đặt cấu hình Gmail trong `pcstore-local.properties`, xem README.md, mục cấu hình email |
| Cloudinary | Ảnh và video tải lên được lưu trong `uploads/` | Đặt cloud name, API key và API secret |
| Thanh toán | Chọn COD | Điền merchant sandbox VNPAY và cấu hình Return/IPN trên địa chỉ HTTPS truy cập được |
| JWT | Gọi `/api/token`, sau đó gửi Bearer token | Điền `JWT_SECRET` tối thiểu 32 byte nếu cần giữ token qua các lần khởi động |
| WebSocket | Chạy cùng ứng dụng trên cổng 8080 | Dùng một phiên User và một phiên Vendor để kiểm tra thông báo khi trạng thái đơn thay đổi |

Khởi động lại ứng dụng sau khi sửa file local. `pcstore-local.properties` đã có trong `.gitignore`. Cấu hình `vscode-mysql` phục vụ chạy trên máy cá nhân. Khi triển khai ngoài phạm vi demo cần cấu hình riêng, tắt seed/demo và kiểm tra bảo mật; không công khai tài khoản mẫu.

## 5. Xử lý lỗi lúc khởi động

| Dấu hiệu | Kiểm tra |
| --- | --- |
| Workbench không mở được `Local instance MySQL80` | Trong Windows Services, kiểm tra dịch vụ MySQL80 đang chạy và kiểm tra cổng hiển thị trong Workbench. |
| `Unknown database 'pcstore_vscode'` | Chạy `database/01-vscode-mysql.sql` trên đúng kết nối MySQL80. |
| `Access denied for user 'pcstore_vscode'` | So lại mật khẩu tài khoản ứng dụng trong `pcstore-local.properties` với tài khoản được tạo trên MySQL. |
| `Communications link failure` | Kiểm tra MySQL Server và cổng 3306. Nếu dùng cổng khác, chỉnh `DB_URL`. |
| `Port 8080 was already in use` | Dừng phiên PC Store đang chạy trong Dashboard hoặc terminal. Nếu cần cổng khác, thêm `PORT=8081` vào file local rồi truy cập `http://pcstore.vn:8081`. |
| F5 không tìm thấy main class hoặc nút chạy Java chưa hiện | Mở đúng thư mục có `pom.xml`, đợi Maven import, kiểm tra Java Runtime. Có thể chạy lệnh Maven Wrapper ở mục 3. |
| Muốn thử giao diện khi MySQL chưa sẵn sàng | Chọn **PC Store - H2 demo** ở Run and Debug. H2 lưu dữ liệu thử riêng trong `data/`. |

Tài liệu chính thức: [Spring Boot trong VS Code](https://code.visualstudio.com/docs/java/java-spring-boot), [Cấu hình chạy Java](https://code.visualstudio.com/docs/java/java-debugging), [Yêu cầu JDK cho extension Java](https://github.com/redhat-developer/vscode-java/wiki/JDK-Requirements).


Bổ sung IntelliJ, VNPAY/ngrok và Ollama: [HUONG_DAN_SETUP.md](HUONG_DAN_SETUP.md). Khi test VNPAY dùng cùng origin HTTPS, không đổi BASE_URL về local nếu đang nhận IPN.
