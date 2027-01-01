# Hướng dẫn nghiệm thu PCStore trên máy nhóm

**Học phần: Lập trình Web – Nhóm 8**

Có 72 ca trong CHECKLIST_KIEM_THU.csv. Mọi hàng mặc định **chưa thực hiện trên máy nhóm**. Test tự động H2 không thay thế Gmail/MySQL/Cloudinary/VNPAY thật.

## Chuẩn bị

1. Backup MySQL và uploads, giữ pcstore-local.properties riêng; xem CHAY_VSCODE_MYSQL.md.
2. Mở đúng thư mục pcstore có pom.xml. Chạy `.\mvnw.cmd test`, rồi `.\mvnw.cmd spring-boot:run`. Sau dòng Started, mở http://pcstore.vn:8080.
3. Dùng cửa sổ ẩn danh hoặc profile trình duyệt riêng cho User, Vendor, Manager, Admin, Shipper. Không dùng một phiên để đăng nhập nhiều role đồng thời.
4. Dữ liệu mới có tài khoản `admin`, `manager`, `shipper`, `user`, `user2`, `vendor`, `vendor2`, `vendor3` tại miền `pcstore.vn`; mật khẩu `Demo@12345`. DB cũ giữ mật khẩu đã đổi, không được reset bằng cách xóa DB.
5. Chuẩn bị ít nhất 2 shop, 2 buyer, 2 shipper; sản phẩm có sold=10/11, stock=0/1, trên 20 sản phẩm; coupon còn/hết hạn; ảnh JPG/PNG và video MP4 dưới10MB. Dùng dữ liệu thử, không gửi đơn thật.
6. Với mỗi ca ghi Đạt/Không đạt/Chặn, thời điểm, người kiểm tra, ID dữ liệu, ảnh hoặc issue. Che mật khẩu/OTP/API key. Kiểm tra review trước khi trả hàng: đơn phải DELIVERED và User đã xác nhận nhận hàng.
7. Ưu tiên chuỗi TC14→15→19→22→23→25→28→44→53→55→37→58. Sau đó chạy các ca âm và tích hợp còn lại.

### TC 01 — Chuẩn bị môi trường (Cả nhóm)

Thao tác: Dừng server; backup MySQL; mở pcstore chứa pom.xml; kiểm tra JDK 17/21, MySQL, file local; chạy .\mvnw.cmd test rồi .\mvnw.cmd spring-boot:run.

Mong đợi: Ghi log mới; chỉ mở pcstore.vn:8080 khi Started; không xóa database thật.

### TC 02 — Trang chủ sold>10 (Guest)

Thao tác: Mở cửa sổ ẩn danh /; đối chiếu sold trong DB, có sản phẩm test sold=10 và 11.

Mong đợi: Chỉ sản phẩm active/shop/category active và sold>10; sold giảm dần.

### TC 03 — Tìm kiếm (Guest)

Thao tác: /products tìm tên/hãng đang có và chuỗi không có.

Mong đợi: Kết quả đúng; không có thì thông báo rỗng, không lỗi 500.

### TC 04 — Lọc kết hợp (Guest)

Thao tác: Chọn category/shop/giá và giá tăng dần; so giá giảm hiển thị.

Mong đợi: Không có sản phẩm ngoài bộ lọc; thứ tự theo salePrice.

### TC 05 — Giá không hợp lệ (Guest)

Thao tác: Nhập min=-1 hoặc min>max; gửi cả bằng URL.

Mong đợi: Báo lỗi kiểm tra dữ liệu, không truy vấn không giới hạn/500.

### TC 06 — Top 20 new (User)

Thao tác: /products?kind=new; dữ liệu có trên 20 sản phẩm; bấm trang 1,2,3; so DB.

Mong đợi: Tối đa 20, trang 8+8+4 khi đủ 20; thứ tự đúng tiêu chí, không trùng/mất; filter vẫn giữ.

### TC 07 — Top 20 best (User)

Thao tác: /products?kind=best; dữ liệu có trên 20 sản phẩm; bấm trang 1,2,3; so DB.

Mong đợi: Tối đa 20, trang 8+8+4 khi đủ 20; thứ tự đúng tiêu chí, không trùng/mất; filter vẫn giữ.

### TC 08 — Top 20 rating (User)

Thao tác: /products?kind=rating; dữ liệu có trên 20 sản phẩm; bấm trang 1,2,3; so DB.

Mong đợi: Tối đa 20, trang 8+8+4 khi đủ 20; thứ tự đúng tiêu chí, không trùng/mất; filter vẫn giữ.

### TC 09 — Top 20 favorites (User)

Thao tác: /products?kind=favorites; dữ liệu có trên 20 sản phẩm; bấm trang 1,2,3; so DB.

Mong đợi: Tối đa 20, trang 8+8+4 khi đủ 20; thứ tự đúng tiêu chí, không trùng/mất; filter vẫn giữ.

### TC 10 — Danh mục và shop (Guest)

Thao tác: Bấm menu category, /shops, chọn một shop.

Mong đợi: Danh sách/detail đúng category/shop, không listing ẩn.

### TC 11 — Chi tiết và ảnh (Guest)

Thao tác: Mở /products/{id}; kiểm tên/mã/ảnh/giá/specs/chi nhánh; thử ảnh trực tiếp.

Mong đợi: Không ảnh 404; mã SP+ID; khung chi nhánh chỉ listing cùng SKU còn hàng.

### TC 12 — Hết hàng và sản phẩm ẩn (Guest)

Thao tác: Dùng sản phẩm thử stock=0, một listing active=false.

Mong đợi: Hết hàng khóa mua; listing ẩn không công khai.

### TC 13 — Mua ngay yêu cầu login (Guest)

Thao tác: Chọn 2 sản phẩm tại detail; Mua ngay.

Mong đợi: Chuyển login; đăng nhập thành công quay /buy/{id} quantity=2; chưa tạo đơn.

### TC 14 — Đăng ký và email thật (Guest)

Thao tác: /auth/register dùng email mới mình nhận được; mật khẩu đạt yêu cầu; kiểm inbox/spam.

Mong đợi: Nhận OTP email; tài khoản disabled trước xác nhận; không ghi nhận chỉ thấy log console là email thành công.

### TC 15 — Kích hoạt và OTP dùng một lần (Guest)

Thao tác: Đăng nhập trước kích hoạt; nhập OTP đúng; đăng nhập lại; dùng lại mã.

Mong đợi: Trước bị chặn; sau thành công; dùng lại mã bị từ chối.

### TC 16 — Validation đăng ký (Guest)

Thao tác: Thử email sai, email đã có, tên 1 ký tự, mật khẩu yếu.

Mong đợi: Báo lỗi; không lưu tài khoản sai hoặc mật khẩu thô.

### TC 17 — OTP hết hạn/sai/cooldown (Guest)

Thao tác: Trên tài khoản test: nhập sai 5 lần; gửi lại trước 60 giây; test mã quá 10 phút.

Mong đợi: Bị chặn tương ứng; gửi lại được sau thời gian; mã cũ không tiếp tục dùng.

### TC 18 — SMTP thất bại (Guest)

Thao tác: Dùng cấu hình mail thử sai, đăng ký email test mới; sau đó khôi phục cấu hình.

Mong đợi: Báo gửi thất bại; không để lại tài khoản dang dở; không tiết lộ password SMTP.

### TC 19 — Login sai/khóa và logout (User)

Thao tác: /login thử sai password; dùng tài khoản locked; login đúng rồi logout và mở /account.

Mong đợi: Sai/khóa bị chặn; logout xong phải đăng nhập lại.

### TC 20 — Quên mật khẩu email (User)

Thao tác: /auth/forgot nhập email đã kích hoạt; nhận OTP; /auth/otp RESET nhập password mới.

Mong đợi: Password cũ từ chối, password mới được; phiên/JWT cũ bị vô hiệu ở request tiếp.

### TC 21 — Hash trong DB (User)

Thao tác: Workbench SELECT id,email,password FROM pc_user_account; nếu tên bảng khác xem entity UserAccount.

Mong đợi: Không thấy password vừa nhập dạng rõ; BCrypt $2 a/$2 b; OTP token cũng hash; không chụp dữ liệu nhạy cảm ra báo cáo.

### TC 22 — Hồ sơ (User)

Thao tác: /account sửa tên/điện thoại, lưu và đăng nhập lại.

Mong đợi: Dữ liệu lưu bền; số điện thoại không hợp lệ bị chặn.

### TC 23 — Nhiều địa chỉ (User)

Thao tác: /account thêm 2 địa chỉ, sửa, đổi mặc định, xóa địa chỉ mặc định.

Mong đợi: Giữ đúng chủ sở hữu; còn 1 mặc định hợp lệ; xóa địa chỉ cuối thì checkout yêu cầu thêm.

### TC 24 — Địa chỉ người khác (User)

Thao tác: User A gửi id địa chỉ của User B ở thao tác sửa/xóa/checkout trên tài khoản test.

Mong đợi: 403 hoặc lỗi quyền; địa chỉ B không thay đổi.

### TC 25 — Giỏ bền và số lượng (User)

Thao tác: /products thêm 2 sản phẩm; /cart tăng/giảm/xóa; tắt bậtserver, login lại.

Mong đợi: Cart DB còn; số lượng âm/quá 99/quástock bị chặn; nhập 0 xóa.

### TC 26 — Giỏ người khác (User)

Thao tác: User A thử đổi dòngcart id của B.

Mong đợi: Không truy cập/sửa được; cart B giữ nguyên.

### TC 27 — Mua ngay độc lập (User)

Thao tác: Giỏ có A/B; mở mua ngay C; đặt 1 C COD; kiểm giỏ và đơn.

Mong đợi: ChỉC vào đơn; giỏ A/B và dòng cùngC nếu có được giữ.

### TC 28 — COD một shop (User)

Thao tác: Giỏ 1 shop; chọn địa chỉ/carrier; ghi stock trước; Đặt hàng.

Mong đợi: Đơn NEW,PENDING; stock giảm đúng; tổng hàng-giảm+ship; chưa tăng sold.

### TC 29 — COD nhiều shop (User)

Thao tác: Giỏ chứa SP ít nhất 2 shop; đặt COD.

Mong đợi: Tách đơn mỗishop, giá snapshot/ship/coupon đúng; không lẫn shop.

### TC 30 — Đặt hàng lặp/đồng thời (User)

Thao tác: Gửi lại yêu cầu cùng checkoutKey; dùng test tự động cho 2 buyer tranhstock 1.

Mong đợi: Không đơn trùng; chỉ 1 đơn mua được hàng cuối; không stock âm.

### TC 31 — Coupon PERCENT (User)

Thao tác: Tạo mã còn hạn, đơn đạt min; dùng trênđơn shop áp dụng và shop khác.

Mong đợi: Giảm đúng percent/maxDiscount; shop khác không bị giảm nhầm.

### TC 32 — Coupon SHIPPING và mã lỗi (User)

Thao tác: Áp mã ship, mã hết hạn/hết lượt/không đạt min; so tổng và doanh thu.

Mong đợi: Ship không âm; mã không hợp lệ bị chặn; giảmship không trừ doanh thu tiền hàng.

### TC 33 — Lịch sử đơn (User)

Thao tác: /orders lọc từng status; /orders/{id} xem snapshot/history.

Mong đợi: Đúng đơn chủ tài khoản; timeline có actor/trạng thái/thời gian.

### TC 34 — Yêu thích (User)

Thao tác: Mởdetail bấm thích/bỏthích; /account/saved?kind=favorites.

Mong đợi: Không trùng; favoriteCount đổi đúng; xuất hiện/biến mất trong danh sách.

### TC 35 — Đã xem (User)

Thao tác: Mở 3 detail khác nhau rồi /account/saved?kind=viewed.

Mong đợi: Lịch sử thuộc user và sắp xếp mới xem; xem lặp không tạo dòng trùng.

### TC 36 — Review chưa mua và comment ngắn (User)

Thao tác: Thử review chưa mua/chưa giao hoặc chưa xác nhận nhận hàng; sau xác nhận nhận hàng nhập 49 ký tự.

Mong đợi: Bị chặn; không lưu review sai.

### TC 37 — Review hợp lệ và trùng (User)

Thao tác: Sau giao, User bấm Đã nhận hàng; nhập 50–3000 ký tự và 1–5 sao, lưu; thử đánh giá lại.

Mong đợi: Lưu 1 review/user/product, rating trung bình cập nhật; review trùng bị chặn.

### TC 38 — Media review (User)

Thao tác: Upload 1 ảnh thật rồi review sản phẩm khác bằng 1 video thật; thử HTML giảJPG và tệp>10 MB.

Mong đợi: Ảnh/video phátđược; tệp giả/quá lớn từ chối; khôngchỉkiểmđuôi.

### TC 39 — Kế thừa quyền User (Vendor)

Thao tác: Loginvendor; dùng /account,/cart,/orders vàđặthàng nhưkhách.

Mong đợi: Được dùng luồng mua cá nhân; đơn cá nhân khác đơn shop.

### TC 40 — Đăng ký shop và duyệt (User/Vendor)

Thao tác: User mới /account/shop đăng ký; Admin /manage/settings duyệt.

Mong đợi: User chuyển Vendor; shop chưaactivekhônghiệncôngkhai; không đăng kýshopthứ 2.

### TC 41 — Trang shop và banner (Vendor)

Thao tác: /seller/shops sửa tên/giớithiệu/banner; kiểm /shops/{id}.

Mong đợi: Đúngshop; bannerảnh mới hiển thị; không đổi shop người khác.

### TC 42 — Sản phẩm CRUD mềm (Vendor)

Thao tác: /seller/products thêm/sửa/ẩn; thửgiáâm,stockâm,discount 81%; chỉnhảnh.

Mong đợi: Dữ liệuhợp lệ lưuDB; saivalidationbị chặn; ẩnkhônghiệncatalog.

### TC 43 — Sai phạm vi sản phẩm (Vendor)

Thao tác: Vendor 1 gửi id/shopId SP Vendor 2 vào form sửa/toggle.

Mong đợi: 403 hoặc từ chối; khôngthaySP/shop khác.

### TC 44 — Đơn shop và xác nhận (Vendor)

Thao tác: /work/orders chỉ xemshop mình; /orders/{id} xác nhậnđơn NEWCOD.

Mong đợi: NEW→CONFIRMED; không lẫnđơnshop khác; VNPAYchưaPAIDkhôngxác nhận.

### TC 45 — Khuyến mãi shop (Vendor)

Thao tác: /seller/coupons tạo/sửa PERCENT/SHIPPING trongshop; sửa discountPercent SP.

Mong đợi: Mãhợp lệchọnđược; Vendor khôngtạoglobal hoặc đổiphạm vimãshop khác.

### TC 46 — Doanh thu (Vendor)

Thao tác: /work so dữ liệuđơn DELIVERED; thực hiệntrảhoàn mộtđơn.

Mong đợi: Doanhthu chỉDELIVERED, trừgiảmgiá/commission; đơntrảkhôngnằmdoanh thusau đó.

### TC 47 — Shop được gán (Manager)

Thao tác: Loginmanager /seller/products,/seller/shops,/work/orders.

Mong đợi: ChỉshopđượcAdminphân công; khôngđọc/sửađơn/sản phẩm shop khác.

### TC 48 — User trong phạm vi (Manager)

Thao tác: /manage/users tìm user đãmuaởshop mình, thửuserchưa mua/ngoài shop; khóa.

Mong đợi: ChỉUser cólịch sửphùhợp; không đổi role; chốt vớiGVgiới hạnnày.

### TC 49 — Chiết khấu và cấu hình chung (Manager)

Thao tác: Manager sửa commission shop được giao; thử gửi managerId/active ngoài UI; sửa danh mục/nhà vận chuyển chung; thử tạo và sửa global coupon.

Mong đợi: Commission 0–30%; không tự gán Manager/duyệt shop; được sửa danh mục/nhà vận chuyển chung; bị chặn global coupon.

### TC 50 — User/role/khóa (Admin)

Thao tác: /manage/users tìm tên/email, gánManager/Shipper; khóa userđanglogin.

Mong đợi: Quyềnđổiđúng; phiên/JWTkhóabịthu hồi; không tựkhóamình; giữít nhất 1 Admin.

### TC 51 — Duyệt shop và gánManager (Admin)

Thao tác: /manage/settings duyệtshopmới; gánManager; kiểmUIManager.

Mong đợi: Shopactivehiệncatalog; Manager chỉđúngphạm viđãgán.

### TC 52 — Danh mục/vận chuyển (Admin)

Thao tác: /manage/settings thêm/sửa/ẩncategory; sửa tên/phícarrier, thửphíâm.

Mong đợi: Validationđúng; catalog/checkoutkhôngchọndữ liệuẩn.

### TC 53 — Phân công Shipper (Admin)

Thao tác: Đơn CONFIRMED tại /orders/{id}, chọnshipperđang active.

Mong đợi: Lưuđúngshipper; khôngphân côngtài khoảnUser/locked hoặcđơn sai trạng thái.

### TC 54 — Chỉ đơn phân công (Shipper)

Thao tác: /work/orders và /shipper; thử mở /orders/{id} chưađược giao.

Mong đợi: Chỉđơnđược giao; truycập/trạng tháiđơn khác bị chặn.

### TC 55 — Giao COD đúng chuỗi (Shipper)

Thao tác: Đơn CONFIRMEDđãgán: PICKED_UP→SHIPPING→DELIVERED.

Mong đợi: Timelineđủ; giao CODđánhPAID; sold tăngđúng 1 lần; khôngnhảy cóc.

### TC 56 — Thống kê (Shipper)

Thao tác: /shipper hoặc /work; so tổngđơn/status sau giao.

Mong đợi: Thống kê chỉđơnđượcphân công, khôngtổngtoàn hệ thống.

### TC 57 — Hủy đơn (User/Vendor)

Thao tác: Đơn NEW/CONFIRMED hủy vớilýdo≥5 ký tự; thửhủylạivàhủykhiđang giao.

Mong đợi: Hợplệhoàntồn 1 lần; hủylặp/sai trạng tháibị chặn; đãtrảtiền→REFUND_PENDING.

### TC 58 — Trả và hoàn (User/Vendor/Admin)

Thao tác: Trong 7 ngàysaugiao: buyer yêu cầutrả lýdo≥10; shopnhậntrả; Admin hoànngoàihệ thống vànhậpchứng từ.

Mong đợi: RETURN_REQUESTED→RETURNED→REFUNDED; hoànstock/soldđúng; không tựchuyểntiền.

### TC 59 — VNPAY sandbox thật (User)

Thao tác: Cấu hình merchant/secret/BASE_URL HTTPS/IPN; chọnVNPAY, pay; thửsuccess/failure/cancel.

Mong đợi: IPN hợp lệđúngtiền mới cập nhậtPAID; returntrìnhduyệtkhông tựđánhPAID; lưuảnhmerchantcómask.

### TC 60 — VNPAY sai chữ ký/tiền/lặp (Admin/User)

Thao tác: Chạy MarketplaceTests cho callbackgiả; vớisandbox thậtthửretryIPN.

Mong đợi: Saihash/saitiềntừ chối; callbacklặp khôngtănglượt/đơn hayđánhtiềnnhiềulần.

### TC 61 — WebSocket (User/Vendor/Shipper)

Thao tác: Mở 2 trìnhduyệt User vàVendor; giữtrang; thayđổitrạng tháiđơn; thêmShipperđãgán.

Mong đợi: ThôngbáokhôngF 5; /ws/notificationshandshake 101; không gửisựkiệnđơn khácuser.

### TC 62 — JWT API (User)

Thao tác: POST/api/token email/password JSON; GET/api/me,/api/orders Bearer; thửtokengiả vàkhóa user.

Mong đợi: Tokenđúngtrả 200; sai/thu hồi 401; APIkhôngnhậnsession thayBearer; webvẫndùngsession.

### TC 63 — Cloudinary thật (Vendor/User)

Thao tác: Điền 3 khóaCloudinaryrồi restart; uploadảnhSPvàvideoreview; kiểmDB/Network.

Mong đợi: secure_url res.cloudinary.com; ảnh/video hiệnđược; /uploads/localkhông đượcghi nhậntestCloudinarythành công.

### TC 64 — Responsive/contact (Guest/User)

Thao tác: DevTools 375/768/1366 px; thửnavbar/filter/cart/form/table; keyboardTab; Zalo/Facebook.

Mong đợi: Khôngtrànđèchính; nútchạmydễ; linkmở đúng tab; không nhầmWebSocketlàchat.

### TC 65 — Dữ liệu bền/máy khác (Cả nhóm)

Thao tác: Đổi tên/ảnh quaAdmin, restart; exportMySQL vàcopyảnhuploads sangmáykhác rồiimport.

Mong đợi: Dữ liệuvẫncòn; chỉcopyZIPsourcekhông tựcopyDB; khôngcommitsecret/databasecá nhân.

### TC 66 — Báo cáo 3 người/GitHub (Cả nhóm)

Thao tác: Kiểm tra tên/MSSV Nhóm 8 và 3 báo cáo; đínhkèmusecase/ERD/commit/PR/CI thật.

Mong đợi: Mỗi chức năng cóngườiphụtrách, kết quả/ảnhminhchứng; không dùng 6 báo cáo/tài liệuMongo chưađồngbộ.

### TC 67 — SKU chung giữa chi nhánh (Vendor/Manager/Admin)

Thao tác: Tạo listing tại hai shop với cùng SKU, cùng hãng/danh mục, tên khác; đặt tồn lần lượt 3 và 7; mở chi tiết cả hai.

Mong đợi: Hai chi nhánh cùng hiện; sửa tên không mất liên kết; mua shop A chỉ trừ tồn A.

### TC 68 — SKU trùng và model sai (Vendor/Manager/Admin)

Thao tác: Trong một shop nhập SKU trùng; tại shop khác dùng cùng SKU nhưng khác hãng hoặc danh mục.

Mong đợi: Không lưu dữ liệu sai; không đổi tồn hay ảnh bản ghi cũ; SKU để trống được tự sinh khi thêm mới.

### TC 69 — Nâng cấp dữ liệu cũ (Cả nhóm)

Thao tác: Backup MySQL; ghi lại tên/giá/ảnh/tồn; nâng cấp source; khởi động lại hai lần; đối chiếu DB.

Mong đợi: Chỉ SKU trống được bổ sung LEGACY-id ổn định; tên/giá/ảnh/tồn và đơn/tài khoản không bị reset.

### TC 70 — Coupon toàn hệ thống (Manager/Admin)

Thao tác: Admin tạo mã global; Manager thử danh sách, trang sửa và POST sửa/tạo global; thử coupon shop mình và shop khác.

Mong đợi: Admin quản lý global; Manager chỉ quản lý coupon shop được giao; request trái quyền bị chặn tại service.

### TC 71 — Liên hệ chi nhánh (Vendor/Manager/Admin)

Thao tác: /seller/shops sửa địa chỉ/điện thoại shop được giao; thử shop khác, phone sai; mở detail có hàng.

Mong đợi: Địa chỉ và số điện thoại xuất hiện đúng chi nhánh; sai quyền/validation bị từ chối.

### TC 72 — Doanh thu theo ngày và CSV (Vendor/Manager/Admin)

Thao tác: /work nhập từ/đến; so đơn đã giao, đã trả, đơn shop khác; tải /work/revenue.csv; thử khoảng ngược hoặc trên 366 ngày.

Mong đợi: Tính theo ngày giao Việt Nam, đúng phạm vi; loại đơn đã trả, không cộng ship; CSV khớp màn hình; ngày sai bị từ chối.


## Bổ sung 02/01/2027
Chạy thêm [AI01–AI15](HUONG_DAN_CHATBOT.md): mỗi câu sản phẩm tra trực tiếp DB, hỏi “Cách chọn tai nghe?” để kiểm AI. Kiểm VNPAY qua ngrok: IPN 00, paymentState PAID, login/logout cùng origin; xem [setup](HUONG_DAN_SETUP.md). Không dùng kết quả lịch sử làm kết luận bản mới.
