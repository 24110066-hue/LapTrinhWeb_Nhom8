# Kiến trúc PCStore (02/01/2027)
![Kiến trúc hệ thống](diagrams/architecture_current.png)

Browser/Bootstrap/Thymeleaf → web Controller → service (validation, scope, transaction) → repository JPA → MySQL. SecurityConfig dùng session + CSRF cho web; JWT cho /api/**. SMTP, Cloudinary, VNPAY và Ollama được gọi từ service; WebSocket thông báo đúng principal sau commit. Product = listing từng shop; SKU liên kết cùng model, snapshot giá/commission/địa chỉ khi mua, khóa stock.

- [ERD catalog](diagrams/erd_catalog.png), [ERD customer](diagrams/erd_customer.png), [ERD order](diagrams/erd_orders.png).
- [OTP](diagrams/otp_flow.png), [vòng đời đơn](diagrams/order_flow.png).
- [Chatbot hoạt động](diagrams/chatbot_flow.png), [source](diagrams/chatbot_code.png), [giao diện minh họa](diagrams/chatbot_ui.png).
- [Thanh toán VNPAY](diagrams/vnpay_flow.png), [source](diagrams/vnpay_code.png), [giao diện minh họa](diagrams/vnpay_ui.png).
- Hình DOT có source chỉnh bằng Graphviz. Các hình UI mới là sơ đồ diễn giải theo template, không phải screenshot giao dịch/AI chạy thật. Báo cáo Word chứa các sơ đồ và ảnh giao diện của từng chức năng.

Admin toàn cục, Manager theo shop được gán; danh mục và nhà vận chuyển dùng chung. Coupon global do Admin; coupon shop được kiểm scope. Hoàn tiền ghi nhận thủ công có chứng từ.
