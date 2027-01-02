# PCStore – Nâng cấp đồ án Lập trình Web, Nhóm 8

Đề tài: Sàn bán phụ kiện công nghệ và máy tính. Bản nâng cấp bổ sung công cụ hỗ trợ giao dịch, lựa chọn linh kiện và vận hành shop. Không thay đổi schema/entity, logic checkout, OTP, VNPAY, giá đơn đã lưu hay phân quyền cũ.

## 1. Cập nhật trên máy đã chạy PCStore

1. Dừng ứng dụng đang chạy (cổng 8080). Giữ bản cũ, sao lưu MySQL trước khi chạy bất kỳ bản cập nhật nào.
2. Giải nén ZIP mới vào đường dẫn không dấu, ví dụ `D:\PCStore_Nhom8_Upgrade\pcstore`. Mở đúng thư mục có `pom.xml` bằng IntelliJ.
3. Copy **file `pcstore-local.properties` đang chạy tốt ở dự án cũ** vào thư mục mới. Bản ZIP làm việc giữ file cấu hình local hiện có; kiểm tra đúng môi trường và không ghi đè nếu đang chạy ổn. Không đưa file chứa bí mật lên GitHub hoặc bản chia sẻ công khai. Giữ đúng DB_URL, DB_USERNAME, DB_PASSWORD, Gmail SMTP, BASE_URL, VNPAY và Ollama. Nếu không có file cũ, copy `.example` rồi điền giá trị thật. Không giữ placeholder `your_database_password`.
4. Dùng lại MySQL hiện tại, không tạo lại/xóa database; giữ `uploads/` cũ nếu có ảnh mới phát sinh sau thời điểm nén ZIP. ZIP mới đã giữ các ảnh uploads trong đầu vào.
5. JDK 17 hoặc 21. Terminal PowerShell tại pcstore:
   ```powershell
   .\mvnw.cmd "-Dmaven.compiler.proc=full" "-DforkCount=1" "-DreuseForks=false" clean test
   .\mvnw.cmd "-Dmaven.compiler.proc=full" spring-boot:run
   ```
6. Mở http://localhost:8080 hoặc http://pcstore.vn:8080 nếu đã cấu hình hosts. Nếu demo VNPAY sandbox qua ngrok, giữ cùng origin khi thao tác đăng nhập/đăng xuất và cập nhật BASE_URL/IPN phù hợp; không dùng tiền thật.

Không thay đổi thông số kết nối hoặc chạy lại script init MySQL nếu database cũ đang hoạt động. Profile `test` dùng H2, không dùng MySQL thật. Nếu cổng 8080 đang bận, dừng ứng dụng cũ trước.

## 2. Chức năng / luồng demo / mã nguồn

| Chức năng | Đường dẫn | Mã nguồn chính | Vai trò |
|---|---|---|---|
| Build PC | /build-pc | ShoppingToolsController, ShoppingToolsService, BuildPlanner | Guest xem, User/Vendor thêm giỏ |
| So sánh linh kiện | /compare | ShoppingToolsController, ShoppingToolsService, ProductRepository | Guest/User |
| Trợ lý Build PC | /chatbot, widget | ChatbotService, BuildPlanner, ShoppingToolsService | Guest/User |
| Dashboard | /work | WorkController, ViewService, RevenueService, dashboard.html | Vendor/Manager/Admin hoặc Shipper theo phạm vi |
| Phiếu PDF | /orders/{id}/invoice.pdf | ReceiptController, ReceiptService, ReceiptPdf | Buyer hoặc người có quyền quản lý shop; không cấp cho shipper chỉ được phân công |

### Build PC
- Trên thanh danh mục bấm Build PC. Nhập 20.000.000, chọn mục đích. Nút Gợi ý trong ngân sách dùng danh sách sản phẩm/giá sau giảm/tồn kho công khai mới nhất, ưu tiên nhiều nhóm linh kiện và tiết kiệm. Chọn thủ công rồi kiểm tra lại trước khi thêm giỏ.
- 7 nhóm: CPU, Mainboard, RAM, SSD, VGA, Nguồn, Case. Mỗi nhóm một món. Nếu thiếu nguồn/case hoặc vượt ngân sách, hiện danh sách còn thiếu, không gọi là cấu hình hoàn chỉnh.
- Vendor ghi thông số chính xác dạng `Socket: AM4`, `RAM: DDR4`, ... trong trường Thông số. Hệ thống so khớp socket CPU/mainboard và chuẩn DDR mainboard/RAM; thiếu dữ liệu => cảnh báo, không suy đoán. Tản nhiệt, BIOS, kích thước, công suất, đầu cắm, khe ổ lưu trữ cần xác minh riêng; không dự đoán FPS hoặc đảm bảo tương thích toàn bộ.
- Không thêm cấu hình có xung đột đã nhận diện, vượt ngân sách hoặc linh kiện hết hàng. Thêm từng món vào giỏ cũ trong cùng transaction, dùng kiểm tra sở hữu/tồn của CartService, sau đó checkout cũ kiểm tra lại và tách đơn theo shop.
- Để demo đủ 7 nhóm trên MySQL hiện tại, Admin tạo danh mục Nguồn máy tính và Case nếu chưa có, Vendor thêm sản phẩm thực tế và điền thông số của CPU/mainboard/RAM đang bán. Không tự tạo sản phẩm hoặc chỉnh dữ liệu MySQL đang dùng.
- Phương án demo độc lập: dừng server MySQL-profile, chạy `run-demo.bat` (profile demo H2, dữ liệu mẫu riêng). BuildDemoData chỉ ở profile demo độc lập, tạo bảy mặt hàng minh họa gắn nhãn Demo khi shop mẫu tồn tại; không tác động MySQL hoặc fixture test. Thử ngân sách 20 triệu. Tài khoản mẫu user@pcstore.vn và Demo@12345 chỉ trong demo mới.

### So sánh
- Chọn cùng danh mục, tick 2–4 sản phẩm. Xem giá thực tế, cửa hàng, hãng/mã, tồn kho, đánh giá, đã bán, thông số do người bán cung cấp; bấm chi tiết để mua.
- Từ trang sản phẩm có nút So sánh với sản phẩm khác. Backend không nhận quá 4 ID, ID trùng, sản phẩm ẩn hoặc khác danh mục.

### Trợ lý Build PC
- Hỏi `Build PC gaming 20 triệu` hoặc `Tôi muốn lắp PC văn phòng 12 triệu`.
- Với câu hỏi cấu hình theo ngân sách, planner xác định linh kiện từ DB theo quy tắc; Ollama vẫn hỗ trợ tư vấn kiến thức chung như `RAM DDR4 và DDR5 khác nhau thế nào?`. Không yêu cầu LLM tự bịa giá, tồn kho, thông số/độ tương thích hay truy cập dữ liệu cá nhân.
- Mở trang Build PC từ câu trả lời và kiểm tra lại giá/tồn. Nếu Ollama chưa chạy, tra cứu và planner vẫn hoạt động. Tự động gợi ý tức thời sau Vendor cập nhật danh mục.

### Dashboard
- Vendor/Manager/Admin: vào Không gian làm việc. Chọn khoảng ngày doanh thu, xem biểu đồ đường doanh thu, biểu đồ tròn trạng thái, KPI, so sánh kỳ trước và bảng/CSV cùng nguồn dữ liệu RevenueService.
- Doanh thu chỉ ghi nhận DELIVERED + PAID và có ngày giao; top 5 căn cứ số lượng OrderLine của đơn đủ điều kiện trong kỳ. Trạng thái đơn và cảnh báo tồn 0–5 là số liệu hiện tại theo phạm vi shop; xem [quy ước dashboard](KIEM_THU_DASHBOARD.md).
- Shipper: biểu đồ trạng thái đơn được giao; không hiển thị doanh thu và hàng tồn của shop.

### Phiếu đơn hàng PDF
- Mở đơn hàng, bấm Tải phiếu đơn hàng PDF. Hiển thị tên sản phẩm/đơn giá từ snapshot OrderLine, số lượng, tiền hàng, giảm giá, phí giao và tổng; phương thức và trạng thái thanh toán lúc tải.
- Mở trực tiếp đơn của tài khoản khác phải bị từ chối; shipper chỉ được giao không có quyền tải chứng từ. Không sinh trạng thái PAID từ việc tải PDF.
- Phiếu A4 nhiều trang, chữ tiếng Việt dùng font DejaVu có kèm license; là bản in minh họa đồ án, không phải hóa đơn điện tử GTGT. Nội dung PDF raster 144 dpi, phục vụ xem/in, không có lớp text để tìm kiếm/copy.

## 3. Phân công nội dung nghiệm thu

| Thành viên | MSSV | Vai trò | Phần nâng cấp để kiểm tra và trình bày |
|---|---|---|---|
| Phạm Trung Kiên | 24110030 | Guest/User | Build PC, so sánh, thêm giỏ |
| Nguyễn Hồng Thành Khương | 24110029 | Vendor/Manager | Dashboard, tồn kho, top bán, bổ sung thông số đúng |
| Nguyễn Hữu Vinh | 24110066 | Admin/Shipper | Chatbot Build PC, quyền tải PDF, biểu đồ đơn giao |
Tỷ lệ phân công vẫn 33,33% mỗi người. Đây là phần tài liệu phân công nghiệm thu, không tự xác nhận từng người đã chạy hay đã viết toàn bộ mã.

## 4. Kiểm thử
- `BuildPlannerTests`: ngân sách, 7 nhóm, hết hàng, xung đột socket/DDR, thiếu thông số, nhóm trùng.
- `ShoppingToolsTests`: trang công khai, khác danh mục/ẩn, CSRF + giỏ DB, chatbot dữ liệu thật, phân quyền PDF, dashboard.
- Chạy riêng: ` .\mvnw.cmd "-Dmaven.compiler.proc=full" "-Dtest=BuildPlannerTests,ShoppingToolsTests" test `.
- Chạy cả bộ test ở bước 1. Môi trường chỉnh sửa không tải được Maven Central (UnknownHostException); không ghi BUILD SUCCESS/kiểm thử MySQL/VNPAY chưa thực hiện. Xem `test-results/upgrade-standalone.txt` để biết kết quả kiểm tra độc lập.
- Thử hồi quy: đăng ký OTP, đăng nhập/đăng xuất, đặt COD và VNPAY test, đơn nhiều shop, voucher, WebSocket giao hàng, đánh giá, cập nhật sản phẩm và chatbot thông thường. Thử thủ công ở cả desktop/mobile sau khi Spring Boot chạy.

Kèm `test-results/receipt-demo.pdf` là phiếu mẫu sinh từ dữ liệu giả của bài smoke test, mang nhãn học phần Lập trình Web, không phải giao dịch thật. Hai tệp `scripts/upgrade-check/Compile.java` và `Smoke.java` là mã kiểm tra độc lập đã dùng để tái hiện phép thử Java/PDF khi có JDK; bộ kiểm thử Maven vẫn là bước nghiệm thu đầy đủ.
