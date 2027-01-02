# Dashboard thống kê PCStore — Nhóm 8, Lập trình Web

## Mở trang

Đăng nhập Admin, Vendor hoặc Manager → menu tài khoản → Không gian làm việc → Tổng quan. Đường dẫn: `http://pcstore.vn:8080/work` (hoặc localhost nếu chưa cấu hình hosts). Shipper hiển thị đơn được phân công, không hiển thị doanh thu, top sản phẩm, hay tồn kho.

## Quy ước số liệu

- Kỳ doanh thu lọc theo ngày giao tại Asia/Ho_Chi_Minh, lấy cả hai đầu mút; khoảng ngày từ 1 đến 366 ngày.
- Ghi nhận đơn chỉ khi trạng thái hiện tại DELIVERED, paymentState PAID và có deliveredAt. Đơn đã hủy, đang vận chuyển, yêu cầu trả, trả hàng hoặc hoàn tiền không được tính; nếu đơn đổi trạng thái, kết quả lịch sử được tính lại theo trạng thái hiện tại. Đây là báo cáo vận hành, không phải sổ cái bất biến.
- Tiền hàng lấy từ subtotal tại thời điểm đặt (đã áp dụng giảm giá niêm yết của sản phẩm), không dùng giá hiện tại. Giảm giá voucher lấy từ discount. Phí giao sau giảm lưu ở shipping; không cộng vào doanh thu shop.
- Tiền hàng sau giảm = subtotal − discount. Chiết khấu từng đơn = ROUND_HALF_UP(tiền hàng sau giảm × commissionRate / 100, 0). commissionRate là tỷ lệ đã lưu trên đơn, không phải tỷ lệ mới của shop. Doanh thu shop = tiền hàng sau giảm − chiết khấu. Tổng kỳ = cộng từng đơn; không tính chiết khấu lại trên tổng.
- Giá trị đơn trung bình = tổng tiền hàng sau giảm / số đơn đủ điều kiện, làm tròn VNĐ HALF_UP. Nếu không có đơn, hiển thị 0.
- Tăng trưởng = (doanh thu kỳ hiện tại − doanh thu kỳ liền trước có cùng độ dài) / doanh thu kỳ trước × 100, làm tròn 1 chữ số thập phân; không báo phần trăm nếu mẫu số bằng 0.
- Top 5 căn cứ số lượng OrderLine của đơn đủ điều kiện trong kỳ. Nhóm bằng ID sản phẩm (độc lập giữa shop), không dựa vào bộ đếm sold; nếu bằng nhau sắp theo ID tăng dần.
- Tổng đơn, trạng thái và tồn kho là số liệu hiện tại/toàn thời gian; không đổi khi lọc kỳ doanh thu. Cảnh báo tồn kho chỉ lấy sản phẩm đang hiển thị, 0–5 đơn vị, tối đa 8 sản phẩm trên màn hình.
- Admin: toàn sàn; Vendor: shop của mình; Manager: shop được phân công; Shipper: đơn được phân công. CSV sử dụng RevenueService giống màn hình. JS chỉ vẽ biểu đồ, không thực hiện kế toán.

## Đối chiếu thủ công

Ví dụ một đơn đã giao và thanh toán (không phải số liệu trong database):

| Khoản mục | VNĐ |
|---|---:|
| Tiền hàng | 1.000.000 |
| Voucher giảm | 100.000 |
| Phí giao sau giảm | 30.000 |
| Khách thanh toán | 930.000 |
| Chiết khấu 5% của 900.000 | 45.000 |
| Doanh thu shop | 855.000 |

1. Tạo đơn COD với giá, voucher, tỷ lệ và phí đã biết; ghi lại doanh thu ban đầu. Khi NEW hoặc SHIPPING, doanh thu không tăng.
2. Xác nhận, phân công shipper, đã lấy hàng, đang giao, đã giao. Dashboard hiển thị mức tăng 855.000 nếu dùng đúng bộ số liệu trên. CSV phải khớp.
3. Thay đổi tỷ lệ chiết khấu của shop: đơn đã đặt vẫn giữ tỷ lệ cũ.
4. Yêu cầu trả hàng hợp lệ: đơn không còn đủ điều kiện, doanh thu giảm lại 855.000; top bán trong kỳ cũng giảm số lượng tương ứng.
5. Chọn ngày không có giao dịch: KPI 0, biểu đồ có ngày giá trị 0, không có phần trăm nếu kỳ trước bằng 0.
6. Đăng nhập Admin, Vendor, Manager, Shipper, User; kiểm tra phạm vi và quyền truy cập CSV. Tạo một đơn tại shop khác để đối chiếu.
7. Thu nhỏ cửa sổ/laptop và điện thoại, kiểm tra giao diện không tràn; di chuột biểu đồ để xem giá trị.

## Chạy test

Dùng JDK 17 hoặc 21 và terminal PowerShell tại thư mục chứa pom.xml:

```powershell
.\mvnw.cmd "-Dtest=DashboardRevenueTests,CompletionTests,ShoppingToolsTests" test
.\mvnw.cmd clean test
```

Bộ test mới có 5 tình huống kiểm tra tính tiền, làm tròn, ranh giới ngày Việt Nam, trạng thái, top sản phẩm, kỳ so sánh và phân quyền. CompletionTests và ShoppingToolsTests kiểm tra rendering và phạm vi. Trong môi trường chỉnh sửa ZIP, kiểm tra Java độc lập 21 phép đối chiếu đã thành công, JavaScript qua kiểm tra cú pháp; chưa chạy Maven/Spring Boot đầy đủ vì không truy cập được Maven Central.
