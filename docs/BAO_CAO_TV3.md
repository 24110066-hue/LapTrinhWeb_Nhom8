# BÁO CÁO CÁ NHÂN – ADMIN VÀ SHIPPER

**Đồ án Lập trình Web – PCStore, Nhóm 8**

**Sinh viên:** Nguyễn Hữu Vinh  
**MSSV:** 24110066  
**Vai trò:** Admin + Shipper, tích hợp và tổng hợp kiểm thử

## 1. Nhiệm vụ và mục tiêu

Phụ trách quản trị toàn hệ thống, quy trình phân công giao hàng và kiểm thử đơn hàng liên role; tích hợp thanh toán, JWT/WebSocket và chatbot AI. Phối hợp Kiên ở giao diện đặt hàng và chatbot, Khương ở xử lý đơn shop, dữ liệu sản phẩm/khuyến mãi. Tổng hợp cấu hình MySQL và minh chứng GitHub, không ghi đóng góp không có commit thật.

## 2. Chức năng và cách triển khai

| Chức năng | Luồng nghiệp vụ và mã nguồn |
|---|---|
| Admin user/role | `/manage/users`: tìm kiếm email/tên toàn hệ thống, khóa/mở hoặc đổi role; ManagementService.user chống tự khóa/tự đổi quyền, bảo vệ admin cuối và owner shop. |
| Admin shop | Duyệt shop active, gán Manager hoạt động và commission 0–30%; sản phẩm/SKU các shop; quản lý danh mục, nhà vận chuyển, coupon global PERCENT/SHIPPING. |
| Shipper | `/shipper`, `/work/orders`: chỉ đơn được phân công, thống kê tổng và từng trạng thái. Sau shop/Admin xác nhận, Shipper được gán cập nhật PICKED_UP → SHIPPING → DELIVERED. |
| Checkout | OrderService kiểm địa chỉ/nhà vận chuyển/coupon/tồn, khóa dữ liệu trong transaction, tách đơn theo shop, giữ giá tại thời điểm đặt, idempotency key chống trùng đơn. |
| Thanh toán | COD không cần dịch vụ ngoài. PaymentService tạo URL VNPAY sandbox khi có tmn-code/hash-secret; kiểm chữ ký và số tiền, IPN xác nhận thanh toán. Hoàn tiền thủ công ghi reference, không phải API chuyển tiền tự động. |
| JWT | SecurityConfig chain riêng `/api/**` stateless; TokenService cấp Bearer 15 phút; kiểm issuer/audience, tokenVersion và tài khoản enabled/locked. Web page dùng session và CSRF. |
| WebSocket | SocketConfig + OrderNotifications, thông báo thay đổi đơn theo principal sau transaction commit; không broadcast thông tin riêng cho mọi khách. |
| Chatbot AI | ChatbotController/ChatbotPageController → ChatbotService → ProductRepository; CatalogChatSearch tra tên/hãng/SKU/danh mục, giá/tồn DB mới mỗi câu; Ollama Qwen2.5 3B chỉ tư vấn kỹ thuật chung; trả DTO công khai. |
| An toàn chatbot | Chỉ POST public có CSRF; 500 ký tự/câu, 12 request/phút/IP, 2 tác vụ LLM đồng thời, timeout 60 giây. Không gửi account/order/OTP, không cấp tool chỉnh DB; offline rõ nhãn khi AI không kết nối. |

## 3. Luồng đơn hàng và kiến trúc

NEW → CONFIRMED → PICKED_UP → SHIPPING → DELIVERED. Trước lấy hàng có thể CANCELED theo quyền. Sau đã giao, buyer có thể yêu cầu trả theo điều kiện; shop xác nhận RETURNED, Admin ghi nhận REFUNDED khi đủ điều kiện. Buyer xác nhận nhận hàng trước khi review. OrderEvent lưu mốc sự kiện. Spring Boot MVC phân web, service, repository; SecurityFilterChain, AccessService và transaction kiểm quyền, khóa và nhất quán dữ liệu.

## 4. Test cá nhân và phương án xử lý lỗi

| Ca | Thao tác | Kỳ vọng |
|---|---|---|
| A01 | Admin tìm người dùng, đổi role, khóa; thử tự khóa | Được quản lý tài khoản hợp lệ, tự khóa/giảm Admin cuối bị chặn. |
| A02 | Duyệt shop, gán Manager, sửa commission | Shop hoạt động đúng; Manager chỉ thấy phạm vi. |
| S01 | Phân công đơn đã xác nhận, login Shipper | Chỉ thấy đơn được gán; thống kê đúng. |
| S02 | Thử đổi trạng thái sai, giao đúng chuỗi | Sai bị từ chối; đúng được lưu OrderEvent. |
| A03 | COD, hủy/return/refund, đặt đồng thời gần hết tồn | Không âm tồn, không trùng đơn; hoàn có chứng từ. |
| A04 | VNPAY sandbox với merchant hợp lệ, test chữ ký/IPN | Chỉ IPN đúng mới cập nhật; kiểm thanh toán sai/hủy. |
| A05 | JWT hết hạn/khóa account; 2 tab WebSocket | Token không hợp lệ bị từ chối; đúng principal nhận thông báo. |
| A06 | AI11: Ollama bật, hỏi “Cách chọn tai nghe?” | Nhãn AI · Ollama nếu phản hồi thật; hỏi sản phẩm riêng để thấy mode=catalog. |
| A07 | Tắt Ollama, hỏi kiến thức chung, thử thiếu CSRF, hỏi quá dài hoặc spam | Fallback offline cho tư vấn chung; catalog vẫn hoạt động; 403/400/429; không lộ dữ liệu riêng. |





## Cập nhật 02/01/2027
Theo ZIP mới: catalog động không phụ thuộc Ollama; AI dùng cho kiến thức chung. VNPAY URL cấu hình được; IPN hợp lệ mới cập nhật thanh toán, phiên trình duyệt cần cùng origin. Dùng [báo cáo Word](BAO_CAO.docx), [setup](HUONG_DAN_SETUP.md) và [kết quả kiểm thử](KET_QUA_CAP_NHAT.md); bổ sung minh chứng thực tế và GitHub của từng thành viên.
