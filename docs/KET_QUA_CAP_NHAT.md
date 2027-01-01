# Kết quả đối chiếu 02/01/2027

## Nguồn và phạm vi
Nguồn duy nhất là ProjectLapTrinhWeb_Nhom8(1).zip được nhóm gửi mới nhất. Lần này chỉ cập nhật README/docs, không sửa Java/SQL/HTML/config ứng dụng. Mã nguồn hiện có chatbot catalog động, Ollama kiến thức chung, VNPAY_URL override và forward-headers native, CSP cho hai sandbox host. Gói sạch không chứa cấu hình bí mật cá nhân, target, data, .git.

## Minh chứng và mức độ tin cậy
| Hạng mục | Trạng thái |
|---|---|
| Maven 69/69 ngày 30/12/2026 | Lịch sử source cũ, test-results/maven-test-nhom8-20261230.txt, không chứng minh bản mới |
| HTTP 31 phản hồi 200 ngày 30/12 | Lịch sử H2; không suy rộng sang MySQL/SMTP/VNPAY |
| Parser 13/13 và catalog fixture 25/25 ngày 02/01 | Log test-results/chatbot-catalog-20270102.txt và chatbot-parser-20270101.txt; Java thuần, không chứng minh JPA |
| 83 Java file parse-only, JS cú pháp/mock | Log java-syntax-20270102.txt, chatbot-js-20270102.txt; không phải compile/runtime đầy đủ |
| Maven bản chatbot mới | BLOCKED tải Maven wrapper/dependencies (maven-chatbot-fix-20270102.txt); cần chạy trên máy nhóm |
| Chatbot thật | Người dùng báo hoạt động nhưng cần nghiệm thu thêm sản phẩm mới và giá/tồn; chưa xác nhận toàn bộ |
| Voucher COD | Ảnh người dùng thể hiện 250.000 − 100.000 + 50.000 = 200.000 đồng; chỉ là ca minh họa thực tế đã cung cấp, không phủ mọi coupon |
| VNPAY/ngrok | Người dùng mở được cổng Test và Return URL, báo thanh toán xong; đã báo lỗi session/login/logout sau return. Mã ZIP đã cấu hình forward headers + URL/CSP. Chưa xác nhận IPN PAID, chưa kết luận lỗi session đã hết |
| MySQL, Gmail OTP, Cloudinary, JWT, WebSocket, responsive | Có mã triển khai; cần nghiệm thu theo kịch bản thực tế và minh chứng riêng |

## Cần chạy lại trước khi nộp
1. .\mvnw.cmd test, lưu log mới; chạy MySQL và kiểm từng role.
2. Gửi OTP thật, COD/voucher, VNPAY sandbox với IPN chuẩn, kiểm DB và cookie login/logout cùng origin.
3. Vendor thêm/sửa/ẩn sản phẩm, tra chatbot ngay; test Ollama kiến thức chung và khi tắt.
4. Chụp screenshot thật, ghi PASS/FAIL, commit/PR đúng người, điền evidence. Không tạo commit hoặc kết quả giả.

Xem HUONG_DAN_SETUP.md, HUONG_DAN_CHATBOT.md, DOI_CHIEU_YEU_CAU.md và báo cáo Word. Manager theo shop, Admin toàn hệ thống; MOMO không triển khai, hoàn tiền thủ công. Không chấm điểm thay giảng viên.
