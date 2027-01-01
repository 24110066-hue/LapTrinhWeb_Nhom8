# Khảo sát và phân tích thiết kế PCStore

**Học phần: Lập trình Web – Nhóm 8**

Bản thiết kế theo source bàn giao ngày 17/12/2026. Nhóm 8 (Lập trình Web), gồm 3 thành viên; xem PHAN_CONG.md. Đối tượng sử dụng gồm Guest, User, Vendor, Manager, Admin, Shipper. CSDL quan hệ MySQL và JPA; không dùng MongoDB/ObjectId. Những bảng/chức năng ví, cấp độ thành viên, Style và cộng tác viên shop trong tài liệu tham khảo cũ không được đưa vào đặc tả của bản này vì không thuộc yêu cầu tối thiểu của đề bán hàng đã giao.

## 1. Khảo sát hiện trạng

### Website tham khảo

Nguồn trực tiếp được đọc ngày 17/12/2026: TTGShop https://ttgshop.vn/pc và Nguyễn Công PC https://nguyencongpc.vn/pc-gaming . Chỉ nhận xét các thành phần công khai quan sát được; không kết luận về quy trình quản trị nội bộ của các đơn vị này.

TTGShop công khai hệ thống showroom, kênh bán hàng trực tuyến/Zalo, tìm kiếm, đăng ký/đăng nhập và giỏ hàng. Danh mục được chia PC gaming, cấu hình theo nhu cầu và linh kiện. PCStore tiếp thu cách tổ chức danh mục và điểm liên hệ để khách dễ tìm sản phẩm, đồng thời triển khai nghiệp vụ nhiều shop theo đề học phần. Không sao chép dữ liệu khách hàng hoặc hệ thống thanh toán của website tham khảo.

Nguyễn Công PC công khai danh mục PC theo game, theo khoảng giá, nhóm CPU và các loại linh kiện. Cách phân nhóm giúp người dùng bắt đầu từ nhu cầu thay vì phải biết trước tên model. PCStore dùng danh mục, hãng và khoảng giá để lọc. Đồ án chưa có bộ kiểm tra tương thích cấu hình tự động; không mô tả chức năng này như đã triển khai.

### Hiện trạng nghiệp vụ cần giải quyết

Nếu từng chi nhánh quản lý hàng và đơn bằng file riêng, tên model dễ không đồng nhất, nhân viên khó biết nơi còn hàng và có thể ghi nhận cùng một lượng tồn cho hai đơn. Việc xác nhận qua điện thoại/tin nhắn làm lịch sử xử lý thiếu tập trung. Đây là giả định nghiệp vụ để thiết kế đồ án, không phải kết quả khảo sát nội bộ tại TTGShop hoặc Nguyễn Công PC.

Hệ thống đề xuất lưu sản phẩm/tồn và đơn trong MySQL, xác thực tài khoản bằng OTP email, phân quyền theo shop, khóa tồn khi đặt hàng và lưu lịch sử trạng thái. Mỗi listing thuộc một shop; SKU dùng chung liên kết model giữa các chi nhánh. Tên hiển thị thay đổi không làm mất liên kết SKU.

## 2. Phạm vi và yêu cầu chức năng

| Vai trò | Nghiệp vụ |
|---|---|
| Guest | Trang chủ sản phẩm active có sold>10, giảm dần; search/filter; category/shop/detail; đăng ký OTP/login/quên mật khẩu |
| User | Top20 mới/bán chạy/rating/favorites có phân trang; profile/nhiều địa chỉ; cart DB/mua ngay/checkout; COD hoặc VNPAY; coupon; lịch sử theo trạng thái; thích/đã xem/review đã mua, bình luận≥50 và media |
| Vendor | Các quyền mua của User; đăng ký một shop chờ duyệt; sửa trang shop/liên hệ/banner; sản phẩm/SKU/giá/tồn/ảnh; đơn shop, coupon và doanh thu |
| Manager | Shop được Admin gán; quản lý sản phẩm/đơn/commission/coupon shop; User từng mua tại shop; danh mục và nhà vận chuyển dùng chung theo yêu cầu đồ án |
| Admin | Toàn bộ shop/sản phẩm/user; duyệt shop/gán Manager/role; cấu hình chung, global coupon; ghi chứng từ hoàn tiền |
| Shipper | Chỉ đơn được phân công; đã lấy→đang giao→đã giao; thống kê số đơn/status trong phạm vi |

Mật khẩu BCrypt; Spring Security bảo vệ URL và service kiểm tra ownership; CSRF cho form web, JWT riêng cho /api. Email OTP có hạn, giới hạn thử và cooldown. Giao diện dùng một template Bootstrap chung và hỗ trợ màn hình nhỏ. Dữ liệu nhập được kiểm tra tại server, không chỉ dựa vào HTML/JavaScript.

## 3. Ma trận phân quyền

| Tài nguyên | Chủ thể được ghi | Giới hạn |
|---|---|---|
| Profile/địa chỉ/cart/favorite/review | Tài khoản đã đăng nhập | Chỉ dữ liệu mình; review chỉ sau mua/giao và một lần/SP |
| Sản phẩm/trang shop/liên hệ | Vendor, Manager, Admin | Vendor chủ shop; Manager shop được gán; Admin toàn hệ thống |
| Commission shop | Manager, Admin | Manager shop được gán, không tự gán Manager hoặc duyệt shop |
| User/role | Manager, Admin | Manager chỉ khóa/mở User từng mua tại shop; Admin đổi role; không tự khóa/đổi quyền; giữ ít nhất1 Admin |
| Coupon shop | Vendor, Manager, Admin | Chỉ phạm vi shop; không chuyển phạm vi mã đang có |
| Coupon toàn hệ thống | Admin | Manager/Vendor không được tạo, đọc bản biên tập hoặc sửa mã global |
| Danh mục/nhà vận chuyển | Manager, Admin | Dùng chung toàn chuỗi, được nêu rõ trên giao diện; không phải dữ liệu sở hữu riêng của một shop |
| Đơn hàng | Buyer/nhân viên có scope | Buyer hủy/yêu cầu trả; shop xác nhận/phân công/nhận trả; Shipper được gán cập nhật giao; Admin hoàn thủ công |
| Báo cáo doanh thu/CSV | Vendor, Manager, Admin | Phạm vi shop của tài khoản; chỉ đơn hiện DELIVERED, tính theo ngày giao Việt Nam |

## 4. Kiến trúc ba tầng

Controller trong web nhận request, form và Authentication, gọi service rồi trả view hoặc JSON. Service chứa luật nghiệp vụ, kiểm tra quyền, transaction, xử lý tồn và tích hợp ngoài. Repository dùng Spring Data JPA để truy vấn/lưu entity. Domain chứa dữ liệu và quan hệ; Thymeleaf sử dụng model đã chuẩn bị. Không đặt SQL hoặc thuật toán tính tiền trong template.

Web dùng session để render Thymeleaf; /api dùng JWT Bearer stateless, không nhận session thay token. JWT HS256 được Nimbus ký/kiểm, hạn 15 phút, kiểm issuer/audience/tokenVersion. Đổi mật khẩu/khóa tài khoản làm token cũ mất hiệu lực ở yêu cầu tiếp theo. Không có refresh-token trong phạm vi đề này.

## 5. Thiết kế dữ liệu quan hệ

| Entity/bảng | Trường và quan hệ chính |
|---|---|
| UserAccount / pc_user_account | id Long; email unique; password hash; name,phone,role,enabled,locked,tokenVersion |
| OtpToken / pc_otp_token | owner→User; purpose; codeHash; sentAt/expiresAt/attempts/consumed; unique owner+purpose |
| Shop / pc_shop | owner→User unique; manager→User; name,description,address,phone,banner,active,commission |
| Category / pc_category | name,active |
| Product / pc_product | shop→Shop; category→Category; sku,name,brand,price,stock,sold,rating,favoriteCount,discountPercent,image; unique shop+sku |
| Address / pc_address | owner→User; recipient/phone/street/city/primaryAddress |
| CartLine / pc_cart_line | owner→User; product→Product; quantity; unique owner+product |
| Favorite / pc_favorite | owner→User; product→Product; unique owner+product |
| Viewed / pc_viewed | owner→User; product→Product; viewedAt; unique owner+product |
| Review / pc_review | owner→User; product→Product; stars/content/media/mediaType; unique owner+product |
| Carrier / pc_carrier | name,fee,active |
| Coupon / pc_coupon | code unique; shop nullable (global); kind,percent,minOrder,maxDiscount,startsAt,endsAt,usageLimit,used,active |
| PurchaseOrder / pc_purchase_order | buyer/shop/shipper/carrier; checkoutKey unique; address/price/commission snapshot; status/paymentMethod/paymentState; total,createdAt,deliveredAt,receivedAt,refundReference |
| OrderLine / pc_order_line | purchaseOrder→Order; product→Product; productName/quantity/unitPrice snapshot |
| OrderEvent / pc_order_event | purchaseOrder→Order; actor (email snapshot),status,note,createdAt |

BaseEntity có khóa Long tự sinh và version để kiểm soát cập nhật. Một Product là một listing/tồn của một SKU tại một shop, không phải bản ghi tồn trung tâm toàn chuỗi. Cùng SKU tại các shop có thể khác tên quảng cáo, giá và tồn; service yêu cầu cùng category/brand. Không tự cộng tồn giữa các shop để cho một listing đặt vượt tồn của shop đó. Nếu sau này cần điều chuyển kho và nhập xuất lô phải bổ sung nghiệp vụ riêng.

## 6. Đặc tả use case và luồng ngoại lệ

### UC01 Đăng ký và kích hoạt

Guest nhập tên/email/password. Server chuẩn hóa email, kiểm trùng và độ mạnh password, lưu hash cùng tài khoản chưa kích hoạt. Sinh OTP 6 số, hash trước khi lưu, gửi SMTP. Gửi thất bại rollback tài khoản/OTP; không báo thành công giả. User nhập OTP trong 10 phút và tối đa 5 lần thử; thành công consumed=true và enabled=true. Gửi lại cách 60 giây. Chưa kích hoạt hoặc locked không đăng nhập được.

### UC02 Đăng nhập, đăng xuất, quên mật khẩu

Spring Security xác thực email/password BCrypt; sai trả thông báo chung. Logout POST có CSRF hủy session. Quên mật khẩu trả thông báo không tiết lộ email tồn tại; tài khoản hợp lệ nhận OTP RESET. Xác nhận đúng đổi hash và tăng tokenVersion; mật khẩu/phiên/token cũ không tiếp tục dùng. OTP dùng lại/hết hạn/sai quá số lần bị từ chối.

### UC03 Tìm kiếm và xem hàng

Guest/User lọc theo tên/hãng/category/shop/khoảng giá và sắp giá thực bán. Guest home áp sold>10 DESC. Top20 được lấy theo createdAt/sold/rating/favoriteCount, phân trang 8. Detail hiển thị mã listing SP+ID, SKU, giá/tồn, chi nhánh cùng SKU còn hàng và liên hệ. Không công khai listing/shop/category bị ẩn.

### UC04 Đặt hàng/cart/mua ngay

Buyer chọn quantity 1–99, địa chỉ thuộc mình, carrier active và coupon. Cart lưu DB. Mua ngay GET yêu cầu login nhưng chưa tạo đơn/giữ kho; login quay lại đúng sản phẩm/số lượng. POST checkout kiểm session checkoutKey và CSRF; service khóa buyer và các sản phẩm theo thứ tự ID, kiểm tồn/giá/coupon, tách theo shop, tạo Order/OrderLine snapshot, trừ kho và ghi event. Cùng key trả kết quả cũ, không tạo trùng. Checkout giỏ xóa các dòng đã thanh toán; mua ngay giữ nguyên giỏ. Thao tác cùng transaction, lỗi không để lại đơn dở dang.

### UC05 Xử lý đơn và giao hàng

Vendor/Manager có scope hoặc Admin xác nhận NEW→CONFIRMED; VNPAY phải PAID. Phân công Shipper active. Shipper được gán cập nhật CONFIRMED→PICKED_UP→SHIPPING→DELIVERED. Giao COD đánh PAID, tăng sold một lần và ghi deliveredAt. Buyer xác nhận nhận hàng, lưu receivedAt; khi đó mới đánh giá được. Mọi bước kiểm quyền/trạng thái tại server. Không cho User hoặc Shipper khác nhảy trạng thái hay sửa đơn ngoài phạm vi.

### UC06 Hủy, trả và hoàn tiền

Buyer/shop hủy NEW hoặc CONFIRMED với lý do≥5 ký tự; hoàn tồn một lần. Buyer yêu cầu trả trong 7 ngày sau giao với lý do≥10 ký tự; shop xác nhận nhận hàng trả, hoàn tồn và điều chỉnh sold. Đơn đã trả tiền vào REFUND_PENDING. Admin thực hiện hoàn tiền qua nghiệp vụ bên ngoài, sau đó nhập chứng từ≥5 ký tự, hệ thống chuyển REFUNDED. Đây là hoàn tiền có ghi nhận thủ công; không tự chuyển tiền hoặc gọi Refund API.

### UC07 Review, yêu thích và đã xem

Chỉ buyer có đơn sản phẩm DELIVERED và đã xác nhận nhận hàng (receivedAt) được review, một review/user/product; stars 1–5, text 50–3000 ký tự, tối đa 1 ảnh hoặc video ≤10 MB. Media được kiểm định dạng; lưu Cloudinary khi có khóa, demo lưu uploads/. Thích/bỏ thích cập nhật counter và bản ghi unique; lịch sử xem đăng nhập được cập nhật thời gian xem.

### UC08 Shop, SKU, khuyến mãi và doanh thu

User chưa sở hữu shop đăng ký, role chuyển Vendor và chờ duyệt. Shop được sửa profile/banner/liên hệ trong scope. Product SKU tự sinh nếu để trống, hoặc nhập SKU chung để liên kết model tại shop khác; DB chặn trùng shop+SKU, service chặn khác brand/category. Tồn sửa riêng mỗi listing; checkout vẫn khóa và kiểm lại. Coupon shop chỉ trong phạm vi shop; global chỉ Admin. Báo cáo ngày giao có từ/đến tối đa 366 ngày, tổng hàng/giảm/commission/net, xuất CSV đúng phạm vi shop; không cộng phí ship và không tính đơn đã trả/hoàn.

### UC09 Admin, Manager và Shipper

Admin quản lý role/khóa User, duyệt shop/gán Manager, cấu hình chung và mã giảm giá toàn hệ thống. Manager dùng danh sách shop được gán và chỉ khóa User từng mua tại shop. Danh mục/nhà vận chuyển dùng chung theo phân quyền đề. Shipper chỉ thấy đơn được phân công, có thống kê tổng đơn và theo trạng thái. Không cho Admin tự khóa/tự đổi quyền, không loại bỏ Admin cuối cùng hoặc chuyển chủ shop sang role khác gây mâu thuẫn.

### UC10 Dịch vụ ngoài và realtime

VNPAY link ký HMAC-SHA512, callback kiểm merchant/chữ ký/số tiền/tham chiếu/trạng thái và chống lặp. Return trình duyệt chỉ hiện thông báo; IPN hợp lệ mới đánh dấu PAID. WebSocket đã đăng nhập gửi thông báo đơn cho buyer/chủshop/shipper sau commit, không phải chat. Zalo/Facebook là liên kết ngoài. Cloudinary upload multipart có chữ ký và lưu secure_url; khóa dịch vụ do nhóm cấu hình riêng.

## 7. Quy tắc tính tiền và bảo toàn dữ liệu

Giá bán = round(price×(100-discountPercent)/100), VND nguyên. Tiền hàng = tổng quantity×unitPrice snapshot. Coupon PERCENT trừ tiền hàng theo percent và maxDiscount; coupon SHIPPING chỉ trừ phí ship, tối thiểu 0. Tổng = subtotal-discount+shipping. Phí nền tảng = round((subtotal-discount)×commissionRate/100). Doanh thu shop = subtotal-discount-phí nền tảng. Chỉ đơn đang DELIVERED được tính trong báo cáo, ngày giao tính theo Asia/Ho_Chi_Minh. Số liệu lịch sử giữ snapshot, không tính lại bằng giá sản phẩm hiện tại.

## 8. Triển khai và nghiệm thu

MySQL là lựa chọn bàn giao; PostgreSQL/H2 là profile phụ. Cấu hình riêng của các dịch vụ ngoài chỉ sử dụng trên máy cá nhân; loại file local trước khi nộp bài hoặc chia sẻ. Chạy JDK17/21, mở đúng thư mục pcstore có pom.xml. Backup DB trước nâng cấp; Hibernate update thêm SKU và địa chỉ/liên hệ, CatalogUpgrade chỉ điền SKU trống, không reset giá/tên/ảnh/tồn. Những listing cùng model cũ có SKU LEGACY riêng đến khi Admin chủ động nhập SKU chung.

Bộ test tự động không thay thế nghiệm thu MySQL thật, inboxSMTP, Cloudinary/VNPAY với khóa của nhóm hoặc kiểm tra responsive trên trình duyệt. Mỗi thành viên cần báo cáo cá nhân và minh chứng commit thật; không điền giờ làm/commit lùi ngày.
