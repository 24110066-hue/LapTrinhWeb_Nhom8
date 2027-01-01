# Nhật ký prompt AI – Nhóm 8

Trích từ báo cáo gốc và trao đổi dự án, không phải toàn bộ lịch sử từng thành viên. Chỉ phân loại theo công việc, không gán lời nói cho người cụ thể. Luôn bỏ secret/OTP và kiểm thử kết quả AI.

## 1. Prompt đã ghi trong báo cáo gốc

1. [Guest/User] “bạn còn thiếu khi ấn vào 1 sản phẩm sẽ có chữ mua ngay, nếu chưa đăng nhập thì quay trở ra mở màn hình đăng nhập...”

Mục đích / kết quả hỗ trợ: Thiết kế mua ngay, mã sản phẩm, tồn kho và chi nhánh.

2. [Guest/User] “tôi muốn thay đổi tất cả ảnh card đồ họa mỗi cái khác nhau sửa sao”

Mục đích / kết quả hỗ trợ: Cập nhật ảnh riêng theo model, đường dẫn trong DB.

3. [Guest/User] “tôi muốn kiểm tra đăng nhập đăng kí gửi otp về”

Mục đích / kết quả hỗ trợ: Hướng dẫn test đăng ký và OTP; phân biệt SMTP thật.

4. [Guest/User] “tức cái mail đó sẽ gửi về cho bất kì tài khoản nào à”

Mục đích / kết quả hỗ trợ: Giải thích email người gửi và người nhận; cấu hình SMTP an toàn.

5. [Guest/User] “tôi muốn bạn chỉ tôi thao tác kiểm tra các chức năng theo yêu cầu đề tài đã gửi...”

Mục đích / kết quả hỗ trợ: Lập checklist theo từng role và kiểm thử.

6. [Guest/User] “tôi thấy bạn nên chỉnh sửa lại phần thanh toán cho phù hợp xóa cái thanh toán mã QR hiện tại cả trong sql hay code và thực hiện đúng như yêu cầu đi”

Mục đích / kết quả hỗ trợ: Bỏ QR ngân hàng, giữ COD/VNPay.

7. [Vendor/Manager] “thế thì phải điều chỉnh lại tài khoản user hiện chờ xác nhận từ vendor/manager, còn bên vendor/manager sẽ hiện đơn user để mà xác nhận/xử lí đơn ... và mã giảm giá phần user nên thêm ô tick vào nữa”

Mục đích / kết quả hỗ trợ: Luồng xác nhận đơn phía shop và UI chọn mã giảm.

8. [Vendor/Manager] “rồi fix cái cửa hàng này sao để nó hiện mà thêm sản phẩm”

Mục đích / kết quả hỗ trợ: Rà quyền sở hữu shop và trạng thái hoạt động.

9. [Admin/Shipper] “admin duyệt vendor sao”

Mục đích / kết quả hỗ trợ: Hướng dẫn duyệt shop và gán role/phạm vi.

10. [Admin/Shipper] “làm sao để biết tài khoản là shipper ko ...”

Mục đích / kết quả hỗ trợ: Kiểm tra role và dashboard Shipper.

11. [Liên vai trò] “bạn thiết kế luồng sơ đồ hoạt động từ user mua hàng đến vendor admin shipper hoạt động như nào để hiểu”

Mục đích / kết quả hỗ trợ: Vẽ quy trình trạng thái và quyền xử lý.

12. [Liên vai trò] “tôi muốn chỉnh lại khi shipper giao cho user nhận hàng thành công tài khoản user sẽ hiện nút nhận hàng user đánh giá trực tiếp đc”

Mục đích / kết quả hỗ trợ: Tách xác nhận nhận hàng khỏi trạng thái đã giao; đánh giá sau nhận.

13. [Kiểm thử] “thế user yêu cầu trả hàng, vendor đã xác nhận trả rồi sao nữa”

Mục đích / kết quả hỗ trợ: Rà luồng RETURN_REQUESTED, RETURNED, REFUNDED.

14. [Tài liệu/Git] “đọc zip soạn cho tôi README hoàn chỉnh báo cáo ...”

Mục đích / kết quả hỗ trợ: Viết hướng dẫn sử dụng và phân công; đối chiếu code.

15. [Tài liệu/Git] “mã push lên github đề tài”

Mục đích / kết quả hỗ trợ: Hướng dẫn Git, .gitignore và kiểm soát secret.

16. [Tài liệu] “yêu cầu rà sát lại sửa nội dung docx theo yêu cầu trên cho tôi để tải về bản mới, giữ nguyên bìa”

Mục đích / kết quả hỗ trợ: Bổ sung kiến trúc, hoạt động, code, giao diện, setup và prompt.

## 2. Prompt bổ sung từ trao đổi mới

17. [Chatbot] “hiện tại website tôi chưa có chatbot AI gì cả tôi cần bạn thêm vào tính năng chatbot vào”
   - Mục đích: Bổ sung trợ lý Ollama, catalog và FAQ.

18. [Setup] “cần bạn đổi tên local host lại thành pcstore.vn”
   - Mục đích: Hướng dẫn hosts local, giữ port 8080.

19. [Catalog] “bạn kiểm tra lại sản phẩm mới thêm như chuột, mà hình, tai nghe sao chatbot không nhận diện”
   - Mục đích: Mở rộng tra cứu danh mục/tên/SKU và dữ liệu DB động.

20. [Catalog] “vậy nếu vendor thêm sản phẩm mới nữa thì chatbot có cập nhật ngay không”
   - Mục đích: Test thêm/sửa tồn và giá không restart.

21. [OTP] “tôi mới phát hiện ra file pcstore-local.properties chưa có tính năng gửi mã otp về bạn à”
   - Mục đích: Cấu hình SMTP App Password và kiểm inbox.

22. [VNPAY] “thanh toán qua vnpay sao tại vì bị ẩn bạn à”
   - Mục đích: Kiểm cấu hình merchant test, URL.

23. [VNPAY] “IPN URL lấy đâu”
   - Mục đích: Phân biệt callback IPN với Return URL, ngrok HTTPS.

24. [Session] “Thanh toán xong rồi nhưng đăng nhập/ đăng xuất nó bị delay 1 nhịp sau đó lỗi trang như vậy”
   - Mục đích: Rà forward headers, cookie origin, POST logout/CSP; cần kiểm lại.

25. [Tài liệu] “yêu cầu bạn chỉnh sửa lại file docs, readme trong file zip để replace cái cũ cho phù hợp”
   - Mục đích: Đối chiếu ZIP mới và DOCX, giữ bìa, bổ sung hình/setup/prompt.
