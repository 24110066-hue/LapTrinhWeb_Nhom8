# PCStore – sửa chatbot nhận diện sản phẩm mới (02/01/2027)

## Nguyên nhân xác định từ ZIP LapTrinhWeb_Nhom8.zip
- ChatbotQuery cũ chỉ nhận 6 nhóm linh kiện và danh sách hãng cố định. Razer, DeathAdder, chuột, màn hình, tai nghe, ghế gaming có thể bị coi là câu hỏi chung.
- ChatbotService cũ lấy tối đa 48 ứng viên trước khi lọc Java; sản phẩm mới, ít lượt bán có thể bị bỏ qua.
- Nếu không nhận diện tên, AI có thể nhận danh sách rỗng rồi tự kết luận sai về tồn kho. Không phải lỗi tải model, không cần huấn luyện thêm.

## Sửa đổi
- CatalogChatSearch chuẩn hóa dấu tiếng Việt, đồng nghĩa thông dụng (chuột/mouse, màn hình/monitor, tai nghe/headset...), model, tên, hãng, SKU, mã SP và danh mục thực tế. Đồng nghĩa không phải danh sách cho phép: danh mục mới có thể tìm bằng chính tên.
- ProductRepository.chatbotCatalog lấy một projection nhẹ của các sản phẩm thuộc shop và danh mục đang hoạt động mỗi lần hỏi. Không lấy account, order, OTP; không đọc dữ liệu mật khẩu.
- Lọc đúng các từ khóa, tính giá sau giảm (HALF_UP như Product.getSalePrice), kiểm tồn, sau đó xếp hạng và lấy tối đa 5. Hàng hết kho không được đề xuất; chỉ báo hết kho nếu có bản ghi khớp. Không phải mọi câu hỏi tự nhiên đều được giải chính xác: nếu không khớp, hỏi lại bằng tên/sku/danh mục.
- Các câu tra cứu trả lời bằng Java, nhãn **Tra cứu trực tiếp · Database**. Đây là kết quả có căn cứ, KHÔNG phải lỗi AI. Ollama vẫn được dùng cho câu hỏi kiến thức chung rõ ràng như "Cách chọn tai nghe?", "Màn hình 144Hz là gì?". Không để mô hình tự khẳng định giá và tồn kho. FAQ có nhãn riêng.
- Đọc dữ liệu ngay sau khi vendor lưu thành công, không cần restart cho từng sản phẩm, không cache catalog. Không thay schema, không xóa MySQL, giữ hai giao diện chatbot nổi và /chatbot.
- Quy mô đồ án: đọc projection toàn bộ catalog công khai để chuẩn hóa và lọc trước giới hạn. Khi triển khai catalog lớn cần chỉ mục tìm kiếm tiếng Việt/full-text hoặc projection phân trang trên DB.

## Cách dùng bản vá
Có thể dùng ZIP đầy đủ (mở thư mục chứa pom.xml) hoặc ZIP bản vá nhỏ (giải nén nội dung vào đúng thư mục pcstore hiện tại, đồng ý ghi đè các file tương ứng). Dừng server trước. Backup source và giữ file pcstore-local.properties của máy; bản vá không chứa file đó. Không chạy lại script khởi tạo/xóa database. Nếu mở project mới bằng IntelliJ, import Maven từ pom.xml, đặt JDK 17 hoặc 21, bytecode target 17 theo pom.xml (không phải 5). Reload Maven, chạy ứng dụng, Ctrl+F5 trên browser. Tên miền vẫn http://pcstore.vn:8080 hoặc http://localhost:8080.

## Kịch bản nghiệm thu
1. Mở /chatbot; hỏi "Chuột Razer DeathAdder còn hàng không?". So đúng tên, giá sau giảm và tồn kho trên trang sản phẩm. 350.000 đ/7 là dữ liệu minh họa từ ảnh cũ, không hardcode.
2. Hỏi "Màn hình", "man hinh duoi 3 trieu", "Tai nghe", "Ghế gaming", "Chuột Razer", SKU hoặc mã SP của sản phẩm. Nếu không có hàng đúng điều kiện, báo chưa tìm thấy hoặc hết kho, không tự tạo hàng.
3. Vendor thêm sản phẩm với tên/brand/SKU mới thuộc danh mục đang hoạt động. Lưu thành công. Guest/User hỏi đúng tên; phải hiện nếu stock > 0, shop/product/category active.
4. Vendor sửa giá, chiết khấu và tồn kho; hỏi lại ngay, không restart. Hỏi tiếp "Giá bao nhiêu?" sau câu hỏi tên sản phẩm.
5. Đặt stock=0 hoặc ẩn sản phẩm/shop/category; hỏi lại, kiểm tra không đề xuất sản phẩm ấy.
6. Tắt Ollama; tra cứu vẫn trả giá và tồn từ DB. Bật Ollama, hỏi "Cách chọn màn hình chơi game?" để kiểm tra nhãn AI · Ollama. Nếu offline, kiểm tra curl http://127.0.0.1:11434/api/tags và model qwen2.5:3b.
7. Từ cửa sổ dự án chạy .\mvnw.cmd -Dtest=ChatbotTests test và .\mvnw.cmd test. Nếu cần xem dữ liệu thực tế, F12 > Network > POST /chatbot/message > Response: mode=catalog, products có ID, shop, price, stock.

## Minh chứng thực chạy trong môi trường sửa
- 13/13 parser cũ + 25/25 ca tìm kiếm catalog mới (fixture Java thuần); 83 file Java parse 0 lỗi; JS kiểm cú pháp + mock DOM/fetch PASS. Xem log test-results ngày 20270102.
- Chưa chạy được Spring Boot/Maven: không tải Maven wrapper từ repo.maven.apache.org (UnknownHostException). Đã thêm test tích hợp JPA cập nhật giá/tồn và ẩn sản phẩm, cần chạy trên máy nhóm. Chưa kết nối MySQL/Ollama thực tế của nhóm.
- Báo cáo Word đã đồng bộ trong BAO_CAO.docx; dùng tài liệu này khi thuyết trình để giải thích thay đổi độ tin cậy, không tự nhận kết quả nghiệm thu DB khi chưa chạy.
