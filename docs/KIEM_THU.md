# Kết quả kiểm thử bản hoàn thiện

**Học phần: Lập trình Web – Nhóm 8**

> Các kết quả dưới đây là lịch sử của mã nguồn trước khi thêm chatbot ngày 01/01/2027. Không được dùng để khẳng định bản mới đã pass. Xem KET_QUA_CAP_NHAT.md và HUONG_DAN_CHATBOT.md.

Kết quả lịch sử ngày 17/12/2026. Môi trường kiểm tra: Amazon Corretto Java17, Maven3.9.9, Spring Boot3.5.7; H2 ở chế độ tương thích MySQL. Lệnh thực chạy: `mvn -o -B test` trên đúng source bàn giao. Máy nhóm có thể chạy `.\mvnw.cmd test` với Internet để tải dependency lần đầu.

**Bản lịch sử 17/12/2026: 51 test đã qua, 0 thất bại, 0 lỗi, 0 bỏ qua; Maven BUILD SUCCESS.** Đã chạy thêm Maven package với -DskipTests sau lần test toàn bộ và đóng gói JAR thành công. Log tóm tắt và báo cáo Surefire gốc ở test-results/.

| Suite | Test | Thất bại | Lỗi | Bỏ qua |
|---|---:|---:|---:|---:|
|BuyNowTests|5|0|0|0|
|CompletionTests|8|0|0|0|
|ConcurrencyTests|1|0|0|0|
|EmailOtpTests|4|0|0|0|
|MarketplaceTests|31|0|0|0|
|TransportTests|1|0|0|0|
|VscodeMailConfigurationTests|1|0|0|0|

## Kiểm tra mã nguồn hiện tại (30/12/2026)

69 test, 0 thất bại, 0 lỗi, 0 bỏ qua; BUILD SUCCESS. 31 phản hồi HTTP 200, gồm đăng nhập các vai trò và đặt hàng COD. Kết quả được lấy từ lần chạy bản ZIP có mã nguồn trùng khớp trước đó; toàn bộ src/, database/ và pom.xml của ZIP này trùng byte với phiên bản đã chạy. Chưa chạy lại MySQL/Gmail/VNPAY/Cloudinary thật. Xem test-results/maven-test-nhom8-20261230.txt và test-results/http-nhom8-20261230.json.

| Suite | Số test |
|---|---:|
| BuyNowTests | 5 |
| CompletionTests | 8 |
| ConcurrencyTests | 1 |
| EmailOtpTests | 5 |
| MarketplaceTests | 31 |
| OrderUiTests | 9 |
| PaymentCheckoutTests | 8 |
| TransportTests | 1 |
| VscodeMailConfigurationTests | 1 |
| **Tổng** | **69** |

## Nội dung đã kiểm tra bằng test

- Luồng Guest/catalog/top20; profile/địa chỉ/cart; quyền các vai trò, ownership, CSRF, JWT; checkout/COD, trạng thái đơn, coupon và hoàn thủ công.
- Khóa tồn khi hai người tranh sản phẩm cuối, chống gửi checkout trùng.
- Mua ngay: chưa đăng nhập chuyển login, quay về đúng sản phẩm, giữ giỏ cá nhân; mã SP và chi nhánh.
- EmailOtpTests: JavaMailSender gửi qua SMTP cục bộ có máy chủ nhận thư thật, đọc OTP trong MIME, kích hoạt/reset, mật khẩu hash, mã dùng một lần, rollback khi thiếu SMTP hoặc máy chủ từ chối. Không chỉ mock mail.send.
- VscodeMailConfigurationTests: cấu hình SMTP/auth/TLS/username/password của profile được nạp vào sender.
- TransportTests: HTTP/WebSocket thực trên cổng ngẫu nhiên, tài khoản và dữ liệu thử; thông báo thay đổi trạng thái sau commit.
- CompletionTests (8 test mới): SKU migration chạy lại không đổi dữ liệu; liên kết model dù đổi tên và tồn riêng; chặn SKU trùng/khác hãng; Manager bị chặn global coupon nhưng được coupon shop; sửa liên hệ theo scope và render; doanh thu theo ngày giao Việt Nam, bỏ đơn đã trả, CSV và giới hạn quyền/ngày.

## Chưa nghiệm thu bằng dịch vụ của nhóm

Chưa chạy MySQL thật hoặc IDE Windows của nhóm, chưa gửi OTP tới inbox Gmail công cộng bằng mật khẩu ứng dụng của nhóm, chưa upload Cloudinary bằng cloud của nhóm, chưa giao dịch VNPAY merchant thật/sandbox của nhóm. Các tích hợp có mã và ca test phù hợp nhưng không được ghi nhận là nghiệm thu thành công các dịch vụ này. COD không phụ thuộc các khóa này.

Chưa chụp đầy đủ desktop/mobile của mọi trang trên trình duyệt của nhóm. Tài liệu CHECKLIST_KIEM_THU.csv có72ca vẫn để trạng thái Chưa thực hiện trên máy nhóm. Có thể chạy các test tự động, nhưng vẫn phải ghi kết quả/ảnh/issue thực tế của các ca nghiệm thu dịch vụ và responsive.

## Quyết định quyền và dữ liệu

Manager có phạm vi shop được Admin gán; quản lý User từng mua tại shop; được quản lý danh mục/nhà vận chuyển chung theo đề. Global coupon chỉ Admin. Product là listing của SKU tại một shop, không phải kho trung tâm; giá/tồn riêng. Báo cáo doanh thu tính các đơn hiện DELIVERED, theo deliveredAt, không cộng phí ship, bỏ đơn đã trả. Hoàn tiền nhập chứng từ thủ công, không có API chuyển tiền tự động.

## Dữ liệu nhóm cần bổ sung

Chụp giao diện, OTP inbox và dịch vụ thật; điền CSV; liên kết repo/issue/commit/PR thật. Không có lịch sử GitHub cá nhân trong ZIP để xác nhận đóng góp hoặc ngày commit, và không tạo lịch sử giả trong bản bàn giao.

## Kiểm tra JAR đã đóng gói

Đã khởi động JAR ở profile demo/H2 memory, tải HTTP các trang công khai và ảnh, đăng nhập Admin bằng form/CSRF rồi tải dashboard, sản phẩm, shop/liên hệ, settings, coupon và CSV:11URL trả200. Xem http-jar-smoke.json. Đây là kiểm tra khởi động/render HTTP trên máy kiểm thử, không phải nghiệm thu MySQL hoặc responsive bằng trình duyệt.
