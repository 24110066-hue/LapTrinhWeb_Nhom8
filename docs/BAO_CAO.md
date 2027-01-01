# Báo cáo nhóm 8 – PCStore

# BÁO CÁO CÁ NHÂN – GUEST VÀ USER

**Đồ án Lập trình Web – PCStore, Nhóm 8**

**Sinh viên:** Phạm Trung Kiên  
**MSSV:** 24110030  
**Vai trò:** Guest + User, xác thực và giao diện mua hàng

## 1. Nhiệm vụ và mục tiêu

Phụ trách luồng truy cập công khai, tài khoản và mua hàng từ lúc khách tìm sản phẩm đến khi người mua đánh giá sản phẩm. Sử dụng chung template Start Bootstrap Shop Homepage (MIT) đã tùy biến, Bootstrap 5 và các fragment Thymeleaf, không tách riêng template cho từng trang. Phối hợp TV3 ở bước checkout, JWT và chatbot; TV2 cung cấp sản phẩm, khuyến mãi và tồn kho.

## 2. Chức năng và cách triển khai

| Chức năng | Luồng nghiệp vụ và mã nguồn |
|---|---|
| Guest | `CatalogController.home` → `CatalogService.search`: chỉ sản phẩm/shop/danh mục active, sold > 10, sắp xếp sold DESC; 12 món/trang. |
| Tìm kiếm, lọc | `/products`: tên/thương hiệu, shop, danh mục, khoảng giá thực bán, giá tăng/giảm. JPA Specification xây predicate và phân trang. |
| Top 20 | Bốn danh sách `new/best/rating/favorites` theo createdAt/sold/rating/favoriteCount; lấy tối đa 20, 8 món/trang. |
| Đăng ký/reset | AuthController → AuthService → UserAccountRepository/OtpTokenRepository. Email duy nhất; tài khoản chưa kích hoạt; OTP 6 chữ số có hạn 10 phút, gửi lại sau 60 giây, tối đa 5 lần sai, dùng một lần. |
| Login/logout | Spring Security dùng session, BCrypt cost 12 (băm một chiều), CSRF trên POST. Reset mật khẩu tăng tokenVersion để thu hồi token cũ. |
| Profile, địa chỉ | AccountController → AccountService → AddressRepository; CRUD địa chỉ theo owner. Chọn một mặc định, tự chọn địa chỉ khác khi xóa mặc định. Sửa lỗi giữ đúng địa chỉ mặc định khi edit. |
| Chi tiết, yêu thích, đã xem | `/products/{id}`, Saved; hiển thị giá, tồn, thông số, shop, rating, chi nhánh cùng SKU; Favorite và Viewed lưu DB; tối đa 20 lượt xem gần đây. |
| Giỏ/đặt hàng | CartService lưu CartLine theo owner/product, kiểm 1–99 và tồn kho. Mua ngay không sửa giỏ. Chọn địa chỉ, hãng vận chuyển, COD/VNPAY, mã giảm giá; OrderService kiểm lại và tách đơn theo shop. |
| Lịch sử và đánh giá | `/orders` lọc trạng thái. Người mua xác nhận đã nhận sau khi Shipper giao. Review một lần mỗi sản phẩm đã mua; 1–5 sao, nội dung 50–3000 ký tự, ảnh hoặc video tối đa 10MB. |
| Chatbot UI | Widget native ở `fragments.html`, JS/CSS và trang `/chatbot` dự phòng. Guest/User xem gợi ý sản phẩm thật, mở chi tiết; phân biệt AI/offline/FAQ. |

## 3. Dữ liệu và mô hình ba tầng

Controller nhận request và chuyển Model; Service kiểm nghiệp vụ và transaction; Repository dùng Spring Data JPA truy vấn H2/MySQL. Bảng chính: pc_user_account, pc_otp_token, pc_address, pc_product, pc_cart_line, pc_favorite, pc_viewed, pc_review, pc_purchase_order và pc_order_line. Tên bảng đối chiếu entity/ERD trong docs. Giá hiển thị bằng salePrice; server không tin tổng tiền từ browser.

## 4. Validation và bảo mật

- Không chấp nhận email trùng, mật khẩu yếu (8–64 ký tự, hoa/thường/số; giới hạn byte BCrypt), OTP hết hạn hoặc đã dùng.
- Giá tối thiểu/tối đa phải không âm và hợp lệ; tìm kiếm tối đa 100 ký tự. Sản phẩm ẩn không thể thêm giỏ hay yêu thích.
- Kiểm quyền sở hữu địa chỉ, cart line và đơn hàng ở service; không chỉ ẩn nút ở UI. Review bắt buộc đã mua và đã nhận.
- Chatbot giới hạn 500 ký tự; giữ token CSRF từ form, dùng textContent thay vì innerHTML; không cho chatbot xem đơn hàng hoặc thay đổi dữ liệu.

## 5. Kịch bản kiểm thử cá nhân

| Ca | Thao tác | Kỳ vọng |
|---|---|---|
| U01 | Mở trang chủ không login, chuyển trang 2 | Tất cả sold > 10, giảm dần, không trùng trang. |
| U02 | Mở 4 danh sách top20, lọc giá/danh mục | Tối đa 20 mỗi danh sách; giá đúng sau giảm. |
| U03 | Đăng ký/reset SMTP thật, thử sai OTP 5 lần | Email nhận OTP thật; mã sai/hết hạn/tái dùng bị chặn. |
| U04 | Sửa địa chỉ mặc định, đặt địa chỉ 2 mặc định, xóa | Chỉ một mặc định; không truy cập ID địa chỉ người khác. |
| U05 | Thêm giỏ, logout/login, mua ngay | Giỏ còn DB; mua ngay không thay đổi giỏ; chọn voucher và COD. |
| U06 | Thử review chưa mua, dưới 50 ký tự, sau nhận hàng | Hai trường hợp đầu bị chặn; trường hợp hợp lệ được lưu và cập nhật rating. |
| U07 | Mở chatbot với Guest, hỏi VGA dưới 8 triệu | Thẻ đúng danh mục, giá, tồn, link; không bịa khi hỏi RTX 9999. |

Ca tích hợp hiện có: MarketplaceTests, EmailOtpTests, BuyNowTests, OrderUiTests và ChatbotTests. Các test chatbot mới chưa được chạy Maven trong môi trường bàn giao do thiếu Maven/dependency và DNS; parser đã chạy độc lập, không thay thế kiểm thử tích hợp.

## 6. Minh chứng và vấn đáp

Cần chụp trang chủ Guest, top20, inbox OTP thật (che mã/email riêng), sổ địa chỉ, cart sau login lại, đơn COD và review sau nhận, chatbot trên mobile. Ghi URL issue/commit/PR thật của phần mình thực hiện; không tự nhận các commit chưa có bằng chứng.

Câu hỏi: Vì sao phải kiểm tra quyền ở service? Vì URL/ID form có thể bị thay đổi trực tiếp. Vì sao giá tính lại ở server? Vì client có thể sửa dữ liệu, tồn và khuyến mãi có thể đổi. BCrypt khác mã hóa hai chiều như thế nào? Đây là băm có salt, kiểm password bằng matches và không giải mã.

**Giới hạn cần xác nhận:** email SMTP thật cần cấu hình; giá và ảnh seed là dữ liệu demo. Nghiệm thu trên máy nhóm và thêm minh chứng trước nộp.

---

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

Test liên quan: MarketplaceTests, CompletionTests, TransportTests, ChatbotTests. Các kết quả bản cũ lưu trong docs/test-results và chỉ là lịch sử, cần chạy Maven lại trên bản mới. 

## 6. Minh chứng và vấn đáp

Chụp đăng ký/duyệt shop, form sản phẩm hợp lệ và lỗi scope, danh sách đơn/tình trạng, coupon hai loại, doanh thu/CSV, Manager tìm user và thử ID shop ngoài scope. Ghi commit/PR thực tế đã làm với tài khoản GitHub của mình.

Câu hỏi: Manager khác Admin? Admin quản trị toàn hệ thống; Manager theo shop được gán, không đổi role hoặc duyệt shop. Vì sao lưu chiết khấu trên đơn? Để thay đổi cấu hình chiết khấu sau này không làm sai báo cáo lịch sử. Coupon khác giảm trực tiếp? Coupon kiểm điều kiện đơn và phạm vi/lượt dùng, giảm trực tiếp là thuộc tính sản phẩm.

**Giới hạn cần xác nhận:** một owner một shop, Manager cấu hình dữ liệu chung; Cloudinary cần cấu hình để upload ở môi trường triển khai. Hoàn tiền do Admin ghi chứng từ, chưa tự động chuyển tiền.

---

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

Test liên quan: TransportTests, ConcurrencyTests, PaymentCheckoutTests, MarketplaceTests, ChatbotTests. Parser Java độc lập đã chạy 13/13 ca; JavaScript kiểm cú pháp. Chưa chạy lại Maven do wrapper không tải được Maven; AI model thật, SMTP, VNPAY, MySQL và browser end-to-end phải test trên máy nhóm.

## 5. Minh chứng và câu hỏi vấn đáp

Chụp Admin users/settings, Shipper dashboard/danh sách đơn được gán, chuỗi giao hàng, đơn trả/hoàn, COD, trạng thái VNPAY sandbox (che thông tin), API Bearer (che token), WebSocket, chatbot AI/offline và tab Network. Lưu log Maven/CI, URL issue/PR và commit thật của từng người.

Vì sao JWT không thay thế CSRF cho web? API token stateless và session cookie khác cách xác thực; session POST vẫn cần CSRF. Vì sao IPN, không chỉ return URL? Browser quay về không phải bằng chứng giao dịch cuối cùng. Vì sao chatbot không tự sinh giá? DB cung cấp DTO giá/tồn thật; model chỉ viết lời tư vấn. Vì sao timeout/fallback? Không để mô hình cục bộ làm website phụ thuộc AI.

**Giới hạn cần xác nhận:** Ollama chạy trên cùng máy Java, model cần tải; trả lời AI có thể sai nên thẻ DB là căn cứ. VNPAY/SMTP cần khóa/cấu hình riêng, không ghi trong ZIP. Không có MOMO; COD và VNPAY đáp ứng lựa chọn trong đề.


## Cập nhật 02/01/2027
Theo ZIP mới: catalog động không phụ thuộc Ollama; AI dùng cho kiến thức chung. VNPAY URL cấu hình được; IPN hợp lệ mới cập nhật thanh toán, phiên trình duyệt cần cùng origin. Dùng [báo cáo Word](BAO_CAO.docx), [setup](HUONG_DAN_SETUP.md) và [kết quả kiểm thử](KET_QUA_CAP_NHAT.md); bổ sung minh chứng thực tế và GitHub của từng thành viên.
