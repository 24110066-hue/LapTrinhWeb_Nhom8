# Hướng dẫn setup PCStore trên Windows – cập nhật 02/01/2027

## 1. Chuẩn bị và mở dự án
- JDK 17 hoặc 21, IntelliJ IDEA hoặc VS Code, MySQL Server + Workbench, Internet lần đầu lấy Maven dependencies. Mở đúng thư mục `pcstore` chứa pom.xml.
- IntelliJ: File → Project Structure → Project SDK 17/21, Language level 17; Settings → Build, Execution, Deployment → Compiler → Java Compiler → target 17. Maven → Reload All Maven Projects. Nếu lỗi JVM target 5, sửa target về 17 rồi Rebuild.
- Chạy main class `vn.pcstore.PcStoreApplication` bằng mũi tên xanh hoặc Shift+F10 khi đúng run configuration. Terminal PowerShell: `java -version`, `.\mvnw.cmd -v`.
- VS Code: xem CHAY_VSCODE_MYSQL.md.

## 2. MySQL và cấu hình
1. Backup schema hiện có và uploads. Nếu cài mới, mở `database/01-vscode-mysql.sql` bằng Workbench, chạy toàn bộ; refresh schema pcstore_vscode. Không chạy câu lệnh xóa dữ liệu để update tài liệu.
2. Tại thư mục pom.xml, tạo bản sao **chỉ khi chưa có**:
   ```powershell
   if (!(Test-Path pcstore-local.properties)) {
     Copy-Item pcstore-local.properties.example pcstore-local.properties
   }
   ```
3. Điền thông tin thực tế; không để placeholder trong file chạy:
   ```properties
   DB_URL=jdbc:mysql://127.0.0.1:3306/pcstore_vscode?sslMode=DISABLED&allowPublicKeyRetrieval=true&connectionTimeZone=UTC
   DB_USERNAME=pcstore_vscode
   DB_PASSWORD=<mat_khau_DB>
   BASE_URL=http://pcstore.vn:8080
   ```
4. `.\mvnw.cmd spring-boot:run` (profile mặc định vscode-mysql). Chờ Started PcStoreApplication; mở http://localhost:8080. Dừng Ctrl+C. Tên miền local: chạy Cai_Dat_PCStore.bat as administrator, dùng http://pcstore.vn:8080; xem TEN_MIEN_LOCAL.md.
5. H2 tách biệt: `run-demo.bat`. H2 có OTP console; MySQL mặc định smtp. Default demo seed tạo tài khoản mẫu, chỉ dùng cho môi trường thử. Tài khoản seed trong DemoData: user@pcstore.vn, vendor@pcstore.vn (vendor2/vendor3 nếu được seed), manager@pcstore.vn, admin@pcstore.vn, shipper@pcstore.vn. Mật khẩu mẫu chung Demo@12345 chỉ dùng H2/MySQL thử cô lập; DB đã tồn tại có thể khác. Không sử dụng tài khoản mẫu trên tunnel công khai.

## 3. Email OTP (đăng ký, quên mật khẩu)
Bật 2-Step Verification cho Gmail gửi, tạo App Password tại https://myaccount.google.com/apppasswords (tùy điều kiện tài khoản). Điền file local:
```properties
MAIL_MODE=smtp
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_AUTH=true
MAIL_TLS=true
MAIL_USERNAME=<email_gui>
MAIL_PASSWORD=<app_password>
MAIL_FROM=<email_gui>
```
Restart Spring Boot. Mở đăng ký, nhập email nhận khác, kiểm inbox/spam rồi nhập OTP; thử OTP sai, hết hạn, resend và quên mật khẩu. Nếu log authentication failed, kiểm tra App Password; không dùng mật khẩu Gmail thường; không đưa OTP/secret vào ảnh hoặc GitHub.

## 4. VNPAY Sandbox và ngrok
1. Đăng ký merchant test theo hướng dẫn https://sandbox.vnpaytest.vn/apis/docs/gioi-thieu/. Chỉ dùng thông tin test được gửi qua email, không điền thẻ thật.
2. Cài ngrok từ https://ngrok.com/download hoặc CMD `winget install ngrok -s msstore` (đọc đồng ý điều khoản nếu chọn cài). Mở CMD mới nếu PATH chưa nhận. Tại dashboard ngrok lấy authtoken, lưu **riêng**:
   ```cmd
   ngrok config add-authtoken <AUTHTOKEN_CUA_BAN>
   ngrok http 8080
   ```
   Giữ backend và cửa sổ ngrok chạy. Copy Forwarding HTTPS, ví dụ `https://<ten-tunnel>.ngrok-free.dev` (thay tên thật của mình). Chỉ dùng DB/tài khoản thử cô lập, không mở dữ liệu cá nhân và tài khoản mẫu công khai.
3. Cấu hình và restart:
   ```properties
   BASE_URL=https://<ten-tunnel>.ngrok-free.dev
   VNPAY_TMN_CODE=<merchant_test>
   VNPAY_HASH_SECRET=<secret_test>
   VNPAY_URL=https://sandbox.vnpaytest.vn/paymentv2/vpcpay.html
   ```
   URL thanh toán phải trùng email merchant; mã có mặc định sandbox.vnpayment.vn, override bằng VNPAY_URL nếu email dùng sandbox.vnpaytest.vn. Không có / cuối BASE_URL. 
4. Trong thông tin merchant, website = origin HTTPS; Return URL = `https://<ten-tunnel>.ngrok-free.dev/payments/vnpay/return`; IPN URL = `https://<ten-tunnel>.ngrok-free.dev/payments/vnpay/ipn`. Nếu tunnel đổi địa chỉ, cập nhật cấu hình merchant và local, restart.
5. Truy cập origin HTTPS ngrok, đăng nhập tại đó, đặt đơn VNPAY, bấm Thanh toán VNPAY Sandbox. Chọn thẻ nội địa/tài khoản ngân hàng và ngân hàng/thẻ thử đúng email test. Trang cảnh báo ngrok miễn phí có thể hiện lần đầu; chỉ tiếp tục nếu đúng tunnel do mình tạo; không nhập thông tin tài chính thật.
6. Kiểm tra Return: chữ ký hợp lệ chỉ hiển thị kết quả. Kiểm tra IPN: ngrok inspector http://127.0.0.1:4040 tìm GET /payments/vnpay/ipn, phản hồi RspCode 00 khi xác nhận mới; 02 khi đã xác nhận, 97 sai chữ ký, 04 sai tiền, 01 không thấy đơn. Đơn phải chuyển paymentState PAID sau IPN thành công (hoặc REFUND_PENDING nếu đã hủy); mở đơn và đối chiếu DB. Không tự gọi IPN giả để đánh dấu PAID.
7. Đăng nhập/đăng xuất sau thanh toán: **giữ cùng origin HTTPS trong cả phiên**, cookie localhost, pcstore.vn và ngrok khác nhau. Nếu logout lỗi, mở trang chủ origin hiện tại, đăng nhập mới, F12 Network xem POST /logout, mã 302/403/404 và redirect, Console xem CSP lỗi, kiểm tra asset và ngrok inspector. Mã nguồn đã có server.forward-headers-strategy: native; CSP cho phép cả 2 host sandbox. Không tắt CSRF/kiểm chữ ký. Khi không demo thanh toán, dừng ngrok, đổi BASE_URL=http://pcstore.vn:8080 và restart.
8. Không dùng môi trường Live. Nếu token/secret đã gửi trong chat hoặc repo, thu hồi/đổi ở nhà cung cấp. Tắt tunnel sau demo.

## 5. Ollama và chatbot
Xem HUONG_DAN_CHATBOT.md. Không cần Ollama cho catalog và FAQ; AI kiến thức chung mới cần. Cài Ollama Windows, tải model Qwen2.5 3B. Muốn lưu model ổ D, đóng Ollama trước, chạy CMD:
```cmd
mkdir D:\Ollama\models
setx OLLAMA_MODELS "D:\Ollama\models"
```
Khởi động lại Ollama và CMD; `ollama pull qwen2.5:3b`, `ollama list`. Nếu ollama chưa trong PATH, dùng đường dẫn exe thực tế đã cài; việc ở prompt C: không quyết định nơi lưu model. Kiểm `curl http://127.0.0.1:11434/api/tags`. Đặt CHATBOT_MODE=auto và CHATBOT_MODEL=qwen2.5:3b trong properties, restart PCStore. Hỏi “Cách chọn tai nghe?”; rồi hỏi sản phẩm mới của vendor để kiểm catalog DB.

## 6. Dịch vụ khác, kiểm thử
- Cloudinary: CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, CLOUDINARY_API_SECRET; nếu chưa đặt, media local uploads. JWT_SECRET tối thiểu 32 byte, giữ riêng.
- Kiểm thử theo CHECKLIST_KIEM_THU.csv, HUONG_DAN_KIEM_THU.md; `.\mvnw.cmd test`. Ghi PASS/FAIL thực tế, không sao chép trạng thái cũ.
- Lỗi Unknown database → mở script 01; Access denied → đối chiếu user/pass; port in use → dừng phiên cũ; JDK target 5 → chỉnh 17; không vào domain → thử localhost và hosts. Kiểm tra MySQL thật, email thật, DB sau restart, IPN và phiên login cùng origin.
