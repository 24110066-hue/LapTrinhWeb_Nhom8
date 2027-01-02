# Kiểm tra hồi quy Vendor / Manager — Nguyễn Hồng Thành Khương (24110029)

## 1. Phạm vi
- Nhánh đóng góp dự kiến: `feature/khuong-vendor-manager`.
- Bản nền: commit `90898a5898ed04256974f1d66aa0d418dd7e7be2`, đã gồm phần Guest/User của Phạm Trung Kiên.
- Bổ sung lớp `src/test/java/vn/pcstore/VendorManagerTests.java` và tài liệu này. Không sửa mã chạy trong `src/main`, cấu hình, database, giao diện, báo cáo cũ hoặc test cũ. Không viết lại lịch sử commit.
- Trước khi bổ sung test, nhóm báo kết quả 86 test đạt, không lỗi, không bỏ qua (log Maven ngày 02/01/2027, 13:34:38 UTC+7). Kết quả 8 test mới phải được xác nhận bằng lệnh ở mục 4, không coi log của bản nền là kết quả của test mới.
- Bộ test này được AI hỗ trợ soạn. Thành viên phụ trách cần đọc, giải thích, chạy và kiểm tra kết quả trước khi commit.

## 2. Luồng nghiệp vụ và vị trí source code hiện có

| Chức năng | Controller → Service → Repository / giao diện |
|---|---|
| Đăng ký cửa hàng | `AccountController.shop` → `ManagementService.registerShop` → `UserAccountRepository`, `ShopRepository` / `register-shop.html`; Shop chờ Admin duyệt. |
| Quản lý shop | `WorkController.shop/shopContact` → `ManagementService.shopProfile/shopContact` → `ShopRepository` / `work/shops.html`. |
| Sản phẩm | `WorkController.product/hide/edit` → `ManagementService.productWithSku/hideProduct`, `ViewService.editProduct` → `ProductRepository` / `work/product-form.html`, `work/products.html`. |
| Đơn hàng | `OrderController` → `ViewService.workOrders`, `OrderService` (kiểm tra trạng thái, quyền, phân công) → `PurchaseOrderRepository`. |
| Khuyến mãi | `WorkController.coupon` → `ManagementService.coupon` → `CouponRepository` / `work/coupons.html`. |
| Doanh thu | `WorkController.dashboard/revenueCsv` → `RevenueService` → đơn hàng thuộc shop quản lý; doanh thu không tính phí vận chuyển, trừ chiết khấu nền tảng. |
| Quản lý User | `WorkController.users/user` → `ViewService.workUsers`, `ManagementService.canManageUser/user` → User và đơn hàng / `work/users.html`. |
| Danh mục, chiết khấu, vận chuyển | `WorkController.settings/configure/category/carrier` → `ManagementService` → `ShopRepository`, `CategoryRepository`, `CarrierRepository` / `work/settings.html`. |

### Ranh giới quyền quan trọng
- `SecurityConfig` bảo vệ các route; `AccessService.canShop/shop` kiểm tra owner (Vendor), manager được gán (Manager), hoặc Admin tại tầng nghiệp vụ. Không dựa riêng vào nút trên giao diện.
- Manager có thể khóa/mở User từng mua tại shop được giao, nhưng không đổi role. Chiết khấu 0–30%; chỉ Admin có quyền gán Manager, duyệt/ẩn shop và tạo coupon toàn sàn. Danh mục và nhà vận chuyển dùng chung theo thiết kế hiện tại.
- Dữ liệu có thể xuất hiện trên catalog khi sản phẩm, shop, danh mục đều active. `ProductRepository.chatbotCatalog()` đọc projection từ database; test mới kiểm tra dữ liệu nguồn sau thêm/sửa/ẩn, không đánh giá chất lượng câu trả lời Ollama.

## 3. Các ca kiểm thử bổ sung

| ID | Ca kiểm thử | Kết quả kỳ vọng |
|---|---|---|
| VM01 | User chưa có shop gửi đăng ký | Được chuyển Vendor, tạo shop chờ duyệt, không xuất hiện trong danh sách công khai. |
| VM02 | Vendor thêm sản phẩm, sửa giá/tồn/giảm giá, ẩn rồi hiện | Catalog tìm theo SKU, giá bán 240.000 từ 300.000 giảm 20%, tồn 12; projection chatbot phản ánh cập nhật và loại sản phẩm ẩn. |
| VM03 | Vendor và Manager truy cập/sửa sản phẩm shop khác bằng ID | GET form sửa và POST toggle đều 403; trạng thái sản phẩm không đổi. |
| VM04 | Vendor/Manager xem shop, sản phẩm, đơn hàng | Chỉ phạm vi shop được sở hữu/gán; Admin vẫn xem được các shop khác. |
| VM05 | Manager chỉnh chiết khấu và cố thay đổi phạm vi | Chiết khấu shop được gán cập nhật; Manager/active không đổi; shop ngoài phạm vi bị từ chối. |
| VM06 | Manager tìm, khóa/mở User đã mua tại shop | Không nâng quyền thành Admin, tokenVersion tăng, User ngoài phạm vi bị từ chối. |
| VM07 | Manager tạo danh mục/nhà vận chuyển, Vendor cố thực hiện cùng thao tác | Manager lưu dữ liệu hợp lệ; Vendor nhận 403. |
| VM08 | Vendor tạo mã giảm giá shop, thử tạo mã toàn sàn | Mã chỉ trong shop của mình; mã global bị từ chối. |

Test dùng Spring Boot, MockMvc, profile `test`, H2 in-memory và transaction rollback; không thao tác trên DB MySQL thật, không yêu cầu gửi mail hoặc gọi Ollama online.

## 4. Hướng dẫn chạy (PowerShell)

Từ thư mục chứa `pom.xml`, kiểm tra JDK 17 và Maven Wrapper:

```powershell
java -version
.\mvnw.cmd -version
.\mvnw.cmd "-Dmaven.compiler.proc=full" "-Dtest=VendorManagerTests" test
```

Kỳ vọng: `Tests run: 8, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`. Chỉ ghi nhận đạt khi máy thực tế báo đúng kết quả.

Tiếp theo kiểm tra toàn bộ dự án:

```powershell
.\mvnw.cmd "-Dmaven.compiler.proc=full" "-DforkCount=1" "-DreuseForks=false" clean test
```

Nếu không có thêm/bớt test khác so với commit nền, kỳ vọng 94 test (86 cũ + 8 mới). Khi WebSocket timeout, kiểm tra log `target/surefire-reports` và chạy lại test liên quan để điều tra, không bỏ qua test để coi là đạt.

## 5. Kiểm tra trên giao diện demo
1. Vendor đăng nhập và mở `/seller/products`. Tạo một sản phẩm thử với SKU riêng, kiểm tra tìm kiếm từ User/Guest, sửa giá/tồn, ẩn/hiện. Dùng Trợ lý PC hỏi tên/SKU mới để kiểm tra Ollama (cần cấu hình chatbot đang chạy).
2. Vendor mở `/seller/shops`, sửa mô tả và địa chỉ shop; kiểm tra trang shop công khai. Mở `/work/orders`, xử lý đơn theo trạng thái cho phép; kiểm tra lịch sử đơn.
3. Vendor mở `/seller/coupons`, tạo coupon phần trăm/phí vận chuyển tại shop; User thử áp dụng với giỏ đúng shop. Kiểm tra dashboard `/work` và tải `/work/revenue.csv`.
4. Manager mở `/manage/users` và `/manage/settings`; kiểm tra user đã mua tại shop, khóa/mở bằng tài khoản thử, quản lý danh mục, hãng vận chuyển, chiết khấu shop được gán.
5. Kiểm tra lại Admin/Shipper và Guest/User; không chỉnh sửa dữ liệu thật chỉ để demo.

## 6. Git và minh chứng
Chỉ stage hai file mới. Chạy test thật, xem diff rồi commit bằng tài khoản của người thực hiện đóng góp, push nhánh riêng và mở Pull Request vào main. PR giữ nguyên commit của Vinh/Kiên; commit mới ghi nhận phần kiểm thử và tài liệu Vendor/Manager, không thay thế tác giả các đoạn mã đã commit trước đó.
