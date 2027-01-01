# BÁO CÁO CÁ NHÂN – VENDOR VÀ MANAGER

**Đồ án Lập trình Web – PCStore, Nhóm 8**

**Sinh viên:** Nguyễn Hồng Thành Khương  
**MSSV:** 24110029  
**Vai trò:** Vendor + Manager

## 1. Nhiệm vụ và mục tiêu

Phụ trách vận hành từng cửa hàng trong marketplace: đưa sản phẩm lên hệ thống, xử lý đơn, tạo khuyến mãi và xem doanh thu. Manager là người được Admin gán vào shop; quản lý dữ liệu đúng phạm vi shop. Phối hợp TV1 ở phần hiển thị/catalog và TV3 ở phần duyệt shop, phân quyền, giao hàng và hoàn tiền.

## 2. Chức năng và cách triển khai

| Chức năng | Luồng nghiệp vụ và mã nguồn |
|---|---|
| Đăng ký shop | `/account/shop` → ManagementService.registerShop: User chưa có shop đăng ký, chuyển Vendor, shop chờ duyệt; một Vendor một shop. |
| Trang shop | `/seller/shops`: sửa tên, mô tả, banner, địa chỉ, điện thoại. Trang công khai `/shops/{id}` chỉ mở shop active. |
| Quản lý sản phẩm | WorkController → ManagementService.productWithSku → ProductRepository; thêm/sửa/ẩn/hiện, danh mục, tên/thương hiệu, giá, tồn, thông số, ảnh, SKU. SKU duy nhất mỗi shop; cùng SKU ở các shop phải cùng danh mục/thương hiệu. |
| Đơn shop | `/work/orders`; lọc trạng thái; shop xác nhận đơn mới, phân công Shipper, hủy trước lấy hàng, tiếp nhận đơn trả. OrderService kiểm role, ownership, trạng thái hợp lệ. |
| Khuyến mãi | `/seller/coupons`: % giảm tiền hàng hoặc số tiền giảm phí vận chuyển, mã 3–30 ký tự, % 1–80 cho tiền hàng, mức giảm tối đa, đơn tối thiểu, lượt và hạn dùng. Quản lý giảm trực tiếp trên sản phẩm. |
| Doanh thu | RevenueService + dashboard: chọn kỳ theo ngày giao (múi giờ Việt Nam), số đơn đã giao, tiền hàng, giảm giá, chiết khấu nền tảng, net; xuất CSV; không tính đơn trả/hoàn. |
| Manager – user | `/manage/users`: tìm theo email/tên; chỉ User đã đặt tại shop quản lý; khóa/mở, không được đổi role. |
| Manager – cấu hình | `/manage/settings`: danh mục và nhà vận chuyển dùng chung, chiết khấu 0–30% shop được gán. Chỉ Admin được duyệt shop/gán Manager hoặc tạo mã global. |
| Chatbot – dữ liệu | Đảm bảo tên, SKU, giá, tồn, active đúng. Khi ẩn sản phẩm/shop/danh mục hoặc tồn = 0, ChatbotService lọc không gợi ý; mỗi câu truy vấn mới, dùng giá sau giảm từ DB. |

## 3. Dữ liệu, doanh thu và kiến trúc

WorkController tách HTTP, ManagementService/RevenueService xử lý nghiệp vụ, Repository đọc/ghi JPA. Shop tham chiếu owner và manager; Product tham chiếu shop/category; Coupon có shop (null là mã toàn hệ thống). Đơn lưu giá và tỷ lệ chiết khấu tại thời điểm đặt. Công thức doanh thu shop = (tiền hàng − giảm tiền hàng) − phí nền tảng, không tính phí vận chuyển; phí nền tảng tính theo tỷ lệ chiết khấu lưu trên đơn.

## 4. Validation và phân quyền

- Vendor được mua hàng như User nhưng chỉ quản lý shop mình. Manager chỉ được phép quản lý shop do Admin gán.
- `AccessService.canShop/shop` được gọi trong service khi đọc hoặc cập nhật. Sản phẩm không chuyển shop tùy ý, coupon không đổi phạm vi; chống sửa ID của shop khác.
- Giá nguyên VND từ 1 tới 1 tỷ, stock 0–1 triệu, giảm trực tiếp 0–80%, SKU định dạng 3–40 ký tự. File ảnh đúng nhận dạng, giới hạn 10MB.
- Không tự đổi role Manager/User hoặc duyệt shop bằng cách gửi form khác. Manager có quyền quản lý danh mục và nhà vận chuyển dùng chung theo cách diễn giải hiện tại; cần xác nhận giảng viên nếu muốn phạm vi khác.

## 5. Kịch bản kiểm thử cá nhân

| Ca | Thao tác | Kỳ vọng |
|---|---|---|
| V01 | Đăng ký shop bằng User mới, Admin duyệt | Shop chưa duyệt không công khai; sau duyệt hiển thị. |
| V02 | Vendor thêm/sửa ảnh, giá, SKU, tồn | Giá/stock hợp lệ; ID khác shop bị từ chối; SKU trùng bị chặn. |
| V03 | Shop nhận đơn mới, xác nhận, phân công giao hàng | Chỉ đơn của mình, không nhảy thẳng trạng thái DELIVERED. |
| V04 | Tạo mã PERCENT/SHIPPING, thử hết hạn/lượt/đơn tối thiểu | Chỉ voucher hợp lệ dùng được, tách phạm vi shop. |
| V05 | Lọc kỳ giao hàng/export CSV, xử lý đơn trả | Doanh thu đúng sau chiết khấu, không tính đơn trả. |
| M01 | Manager tìm User đã mua tại shop/ngoài shop | Chỉ thấy User đúng scope; không đổi role; sửa shop khác bị chặn. |
| M02 | Sửa danh mục, nhà vận chuyển, chiết khấu và coupon | Validations đúng; mã global chỉ Admin. |
| V06 | Đặt stock 0 hoặc ẩn sản phẩm rồi hỏi chatbot | Gợi ý không chứa sản phẩm ấy; giá cập nhật theo salePrice. |




## Cập nhật 02/01/2027
Theo ZIP mới: catalog động không phụ thuộc Ollama; AI dùng cho kiến thức chung. VNPAY URL cấu hình được; IPN hợp lệ mới cập nhật thanh toán, phiên trình duyệt cần cùng origin. Dùng [báo cáo Word](BAO_CAO.docx), [setup](HUONG_DAN_SETUP.md) và [kết quả kiểm thử](KET_QUA_CAP_NHAT.md); bổ sung minh chứng thực tế và GitHub của từng thành viên.
