# Hướng dẫn chạy và kiểm thử Trợ lý PCStore (02/01/2027)

## Cơ chế
| Nhãn UI | mode | Vai trò |
|---|---|---|
| Tra cứu trực tiếp · Database | catalog | Giá sau giảm, tồn, tên, hãng, SKU, danh mục, shop công khai; mỗi câu đọc DB mới, tối đa 5 gợi ý |
| AI · Ollama | ai | Kiến thức kỹ thuật chung, không phải nguồn giá/tồn kho |
| Hướng dẫn PCStore | faq | OTP, đơn hàng, voucher, bảo hành, thanh toán |
| Tư vấn tự động · Không dùng AI | offline | Khi tư vấn chung không nhận được phản hồi Ollama |

Mã: ChatbotController + ChatbotPageController → ChatbotService → CatalogChatSearch + ProductRepository hoặc OllamaChatClient. Projection chỉ dữ liệu catalog công khai, không truy cập tài khoản/đơn/OTP. Widget Bootstrap dùng fetch POST/CSRF, textContent; /chatbot có form POST dự phòng. Câu hỏi tối đa 500 ký tự, giới hạn request, 2 tác vụ LLM đồng thời, timeout 60 giây. Câu hỏi về sản phẩm không phụ thuộc Ollama; không huấn luyện lại khi Vendor thêm hàng.

![Hoạt động chatbot](diagrams/chatbot_flow.png)

## Cài đặt AI local
- Mở /chatbot hoặc nút Trợ lý PC. Catalog có thể thử ngay.
- Tải Ollama https://ollama.com/download/windows, cài đặt, mở ứng dụng. Cùng máy với Java (127.0.0.1:11434).
- Nếu muốn tải model sang D, xem HUONG_DAN_SETUP.md; Ollama phải restart để nhận OLLAMA_MODELS.
```cmd
ollama pull qwen2.5:3b
ollama list
curl http://127.0.0.1:11434/api/tags
```
```properties
CHATBOT_MODE=auto
CHATBOT_MODEL=qwen2.5:3b
```
Restart backend nếu cấu hình đổi. Nếu Ollama hỏng hoặc máy chậm, câu hỏi chung fallback; catalog vẫn tra trực tiếp. CHATBOT_MODE=offline chỉ tắt LLM. Docker không mặc nhiên dùng được Ollama trên host vì localhost thuộc container.

## Kịch bản demo
| Ca | Thao tác | Kỳ vọng |
|---|---|---|
| AI01 | Hỏi Chuột Razer DeathAdder còn hàng không? | Đúng listing nếu active và stock>0, giá/tồn DB |
| AI02 | Hỏi Màn hình dưới 3 triệu; man hinh; Tai nghe; Ghế gaming | Các tên/danh mục thực tế, giá sau giảm, không vượt ngân sách |
| AI03 | Vendor tạo SKU/tên mới thuộc danh mục active, lưu thành công. Guest hỏi tên/SKU | Thấy kết quả phù hợp nếu có tồn; không restart/training |
| AI04 | Vendor đổi giá/giảm giá/tồn, hỏi lại | Giá/tồn mới; kiểm bằng trang chi tiết |
| AI05 | Đặt stock=0 hoặc ẩn product/shop/category | Không gợi ý bản ghi đó; nếu khớp hàng hết kho, thông báo phù hợp |
| AI06 | Hỏi tên ngẫu nhiên/SKU không tồn tại | Không bịa sản phẩm |
| AI07 | Hỏi tên sản phẩm, sau đó “Giá bao nhiêu?” | Có thể kế thừa câu hỏi liền trước |
| AI08 | Hỏi OTP/COD/mã giảm giá | FAQ, không tiết lộ thông tin riêng |
| AI09 | Tắt Ollama, hỏi VGA dưới 8 triệu | Tra cứu trực tiếp · Database, vẫn có gợi ý đúng |
| AI10 | Tắt Ollama, hỏi “Cách chọn tai nghe?” | Nhãn không dùng AI |
| AI11 | Mở Ollama, hỏi “Cách chọn màn hình chơi game?” | AI · Ollama nếu model trả lời thật |
| AI12 | F12 Network POST /chatbot/message; kiểm mode và products | catalog, DTO id/name/shop/price/stock, CSRF |
| AI13 | Câu quá dài, thiếu CSRF, spam | Bị từ chối phù hợp; không trả dữ liệu riêng |
| AI14 | Guest/User; logout và hỏi lại | Cả hai dùng được |
| AI15 | Mở /chatbot và gửi form | Page render HTML kể cả khi JS tắt |

Hỏi theo tên chính xác/brand/SKU nếu từ ngữ quá mơ hồ. Không bảo đảm hiểu mọi ngữ cảnh hoặc kiểm tương thích linh kiện. Giới hạn hiện tại: projection toàn catalog công khai, phù hợp quy mô đồ án; catalog lớn cần chỉ mục/search chuyên dụng.

## Test mã
```powershell
.\mvnw.cmd "-Dtest=ChatbotTests,OllamaChatClientTests" test
.\mvnw.cmd test
```
Xem kết quả lịch sử và giới hạn tại KET_QUA_CAP_NHAT.md; kịch bản trên là kỳ vọng nghiệm thu, không phải PASS tự động.
