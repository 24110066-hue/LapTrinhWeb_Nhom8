# Làm việc và ghi nhận đóng góp trên GitHub

**Học phần: Lập trình Web – Nhóm 8**

Gói source không chứa lịch sử commit của thành viên. Nhóm 8 cần dùng repository của mình và làm việc thật để có bằng chứng quá trình đóng góp.

## Thành viên

- Nguyễn Hồng Thành Khương – 24110029
- Phạm Trung Kiên – 24110030
- Nguyễn Hữu Vinh – 24110066

## Khởi tạo

Một người giải nén source và tạo repository GitHub trống. Không commit `.env`, `pcstore-local.properties`, data, uploads hoặc target.

```bash
git init
git branch -M main
git add .
git commit -m "chore: initialize PC Store project"
git remote add origin https://github.com/<nhom>/<repository>.git
git push -u origin main
```

Người phụ trách mời thành viên vào repository qua GitHub Settings. Mỗi thành viên clone bằng tài khoản của mình; cấu hình tên và Email Git đúng tài khoản thực tế.

## Quy trình mỗi chức năng

```bash
git switch -c feature/user-addresses
# Thực hiện thay đổi, chạy test, xem diff
git diff
./mvnw test
git add src/main/java src/main/resources src/test
git commit -m "feat(user): validate and manage delivery addresses"
git push -u origin feature/user-addresses
```

Mở pull request có mô tả vấn đề, thay đổi, cách test và ảnh chụp nếu sửa giao diện. Một thành viên khác review. Sửa lỗi ở chính nhánh, chạy lại test rồi merge. Mỗi commit nên thể hiện một thay đổi có thể giải thích, tránh gom toàn bộ vào một commit cuối kỳ.

## Minh chứng trong báo cáo

| Minh chứng | Nội dung cần ghi |
| --- | --- |
| Repository | URL thật của nhóm |
| Thành viên | Tài khoản GitHub, họ tên, MSSV |
| Issue/task | Người nhận, tiêu chí hoàn thành, trạng thái |
| Commit | SHA và đường dẫn commit cho thay đổi đã làm |
| Pull request | URL, reviewer, phản hồi và kết quả sửa |
| Kiểm thử | Kết quả CI và kết quả chạy với dịch vụ thật |

Không thay đổi ngày/author để tạo lịch sử giả và không coi source ban đầu là bằng chứng mọi thành viên đã đóng góp. Workflow `.github/workflows/ci.yml` tự chạy test bằng Java 17 khi push hoặc mở pull request.
