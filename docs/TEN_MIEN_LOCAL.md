# Truy cập PCStore bằng tên miền local

Địa chỉ chính của website: **http://pcstore.vn:8080**.

Đây là tên miền được ánh xạ cục bộ trên máy Windows; ứng dụng Spring Boot vẫn chạy cổng 8080. Không cần mua tên miền hay thay đổi database. Đây không phải triển khai công khai trên Internet.

## Cài một lần

1. Giải nén ZIP, mở đúng thư mục `pcstore` chứa `pom.xml`.
2. Bấm chuột phải `Cai_Dat_PCStore.bat`, chọn **Run as administrator**, xác nhận yêu cầu UAC.
3. Script kiểm tra file hosts, sao lưu nếu cần thay đổi, thêm đúng dòng `127.0.0.1 pcstore.vn` và làm mới bộ đệm DNS. Nếu tên này đã trỏ đến IP khác trong hosts, script sẽ dừng để bạn kiểm tra, không ghi đè.
4. Chạy `MO_PCSTORE.bat` (MySQL) hoặc `run-demo.bat` (H2 demo).
5. Khi Spring Boot báo Started, gõ đầy đủ **http://pcstore.vn:8080** vào trình duyệt.

## Thiết lập thủ công

Mở Notepad với quyền Administrator, mở file `C:\Windows\System32\drivers\etc\hosts` (kiểu file All Files), thêm dòng sau nếu chưa có:

```text
127.0.0.1 pcstore.vn
```

Lưu, sau đó mở Command Prompt với quyền Administrator:

```cmd
ipconfig /flushdns
ping -4 pcstore.vn
```

Tên phải phân giải ra 127.0.0.1. Nếu tên đúng nhưng không mở được website, kiểm tra Spring Boot đã chạy cổng 8080 hay chưa. Nếu trình duyệt tự nâng lên HTTPS, hãy dùng HTTP cho môi trường demo.

## Lưu ý

- Nếu dùng file `pcstore-local.properties` cũ và đã đặt BASE_URL thành URL khác, sửa thành `BASE_URL=http://pcstore.vn:8080` khi dùng local; với VNPAY ngrok giữ BASE_URL HTTPS đúng tunnel. Cấu hình mặc định của project đã dùng URL này.
- Giữ nguyên địa chỉ MySQL và Ollama (127.0.0.1:11434); chúng không phải địa chỉ website.
- Nếu muốn truy cập không có :8080, cần dùng cổng 80 hoặc reverse proxy; bản này giữ cổng 8080.
- Mỗi máy Windows cần thực hiện ánh xạ hosts riêng. URL local không nhận được IPN từ máy chủ VNPAY bên ngoài.
