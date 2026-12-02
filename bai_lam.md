# Bài làm DevOps – ShopLite

Họ tên:Vũ Thu Trang 
Mã sinh viên:PTIT-HN-198
Lớp:CNTT4
Repository: https://github.com/ChloeAmelinda/-HN-KS24-CNTT4_VuThuTrang_DevOps_DanhGiaNangLuc

## Pha 1 (không dùng AI) – tự đánh dấu phần đã push trước mốc 1

- [x ] 4.1.1 Git  - [ ] 4.1.2 Nginx  - [ ] 4.1.3 PostgreSQL
- [ ] 4.2.1 Dockerfile  - [ ] 4.2.2 docker-compose  - [ ] 4.2.3 CI

## Pha 2 (được dùng AI)

### Báo cáo sự cố hệ thống junior/

| Hiện tượng và nơi kiểm tra | Nguyên nhân | Cách sửa | Lệnh kiểm chứng |
|---|---|---|---|
| Compose lỗi khi build API. | `./app` được tính từ `junior/`; mã nguồn ở `app/` và chưa có Dockerfile. | Đổi context thành `../app`, thêm Dockerfile build `shoplite.jar` và chạy Java 17 với `curl` có sẵn cho healthcheck. | `docker compose -f junior/docker-compose.yml up -d --build` |
| API lỗi kết nối JDBC trong log. | API và PostgreSQL ở hai mạng riêng, JDBC dùng cổng 5433. | Cho API vào cả mạng `backend` lẫn `data`; đặt `DB_PORT=5432`. | `docker compose -f junior/docker-compose.yml logs api postgres` |
| Compose cảnh báo và PostgreSQL có thể không khởi tạo khi thiếu mật khẩu. | Nội suy cho phép `DB_PASSWORD` rỗng. | Yêu cầu cùng một giá trị `DB_PASSWORD` không rỗng cho PostgreSQL và API. | `cp junior/.env.example junior/.env`, rồi `docker compose -f junior/docker-compose.yml config --quiet` |
| Truy cập cổng 8090 không tới Nginx; đối chiếu `ports` và `listen`. | Compose chuyển tiếp tới cổng 8080, Nginx nghe cổng 80. | Ánh xạ `8090:80`; upstream `api:8080` đã đúng. | `curl -i http://localhost:8090/api/products` |
| API có thể kết nối quá sớm trên volume mới; xem thứ tự trong log. | `depends_on` dạng danh sách chỉ đợi container khởi động. PostgreSQL khởi tạo dữ liệu bằng máy chủ tạm qua Unix socket. | Healthcheck chạy `SELECT 1` qua TCP bằng tài khoản ứng dụng. API đợi PostgreSQL `healthy`, gateway đợi API `healthy` qua Actuator. | `docker compose -f junior/docker-compose.yml up -d --build --wait`, `docker compose -f junior/docker-compose.yml ps` và `curl -fsS http://localhost:8090/actuator/health` |

### Pipeline phát hành

| Hiện tượng và nơi kiểm tra | Nguyên nhân | Cách sửa | Lệnh kiểm chứng |
|---|---|---|---|
| Job không được cấp runner trong Actions. | Sai chính tả `ubuntu-lastest`. | Dùng `ubuntu-latest`. | `git push --atomic origin main refs/tags/deploy-1` và xem job `image` trên Actions. |
| Bước Test không tìm thấy `./gradlew`. | Wrapper ở `app/`, lệnh chạy tại thư mục gốc. | Đặt `working-directory: app`. | `cd app && ./gradlew test` trên Linux. |
| Login hoặc push image thất bại; xem log hai bước GHCR. | Registry là `ghcr.com`, job thiếu quyền ghi package và owner có chữ hoa. | Dùng `ghcr.io`, cấp `packages: write` và chuyển owner sang chữ thường. | Sau khi bật Public, chạy `docker pull ghcr.io/chloeamelinda/shoplite-api:deploy-1` từ máy chưa đăng nhập GHCR. |
| Bước Build and push không tìm thấy Dockerfile. | `file: Dockerfile` trỏ tới gốc và ứng dụng chưa có Dockerfile. | Dùng `context: ./app` và `file: ./app/Dockerfile`. | `docker build -t shoplite-api:local ./app` |
| Tag có thể kích hoạt phát hành từ commit ngoài `main`. | Bộ lọc `deploy-*` chỉ kiểm tra tên. | Checkout đủ lịch sử và kiểm tra commit của tag là tổ tiên của `origin/main`. | `git merge-base --is-ancestor deploy-1 origin/main` |
| Docker build dừng khi Gradle Wrapper tải bản phân phối; log báo `timeout (10000ms)`. | Đường tải bản phân phối Gradle bị chậm. | Tăng timeout Wrapper lên 60 giây cho bước Test trong CI. Dùng image Gradle 8.10.2 với Java 17 cho Docker build. Dùng `curl` có sẵn trong Temurin 17 JRE Jammy. | `docker compose -f junior/docker-compose.yml up -d --build --wait` |

Sau khi job thành công, vào **Packages → shoplite-api → Package settings → Change visibility → Public**. Kiểm tra image với hai terminal.

GitHub đã nhận `deploy-1` và `deploy-2`, nhưng truy vấn Actions ban đầu trả về 0 lượt chạy. Để chạy lại với tag hiện có, mở **Actions → Deploy image → Run workflow**, chọn nhánh `main` và nhập `deploy-2`. Workflow kiểm tra tên tag và xác nhận commit thuộc lịch sử `origin/main` trước khi build. Bản `deploy-2` gồm cả bản sửa timeout Gradle.

```sh
docker run --rm -e SPRING_PROFILES_ACTIVE=local -p 8080:8080 ghcr.io/chloeamelinda/shoplite-api:deploy-2
```

```sh
curl -i http://localhost:8080/api/products
curl -fsS http://localhost:8080/actuator/health
```

### Nhật ký dùng AI

| Câu hỏi hoặc yêu cầu | AI gợi ý | Giữ / sửa / bỏ và lý do |
|---|---|---|
| Tự chẩn đoán và sửa `junior/` để proxy trả HTTP 200 và DB báo UP. | Đối chiếu build context, cổng, mạng và mật khẩu; thêm Dockerfile chung. | **Giữ** các sửa lỗi cấu hình. **Giữ** `proxy_pass` gốc vì đã trỏ đúng `api:8080`. |
| Đảm bảo API chỉ chạy sau khi PostgreSQL sẵn sàng trên volume mới. | Dùng `service_healthy`, thăm dò SQL qua TCP và kiểm tra API bằng Actuator. | **Giữ** truy vấn SQL có xác thực. **Bỏ** cách chỉ dựa vào thứ tự start hoặc thăm dò qua Unix socket vì có thể báo sẵn sàng sớm. |
| Sửa workflow và phát hành vào GHCR. | Sửa runner, thư mục test, registry, quyền token, Dockerfile và tên image; kiểm tra tag thuộc lịch sử `main`. | **Giữ** bước Test và kiểm tra commit để chặn phát hành sai. **Sửa** biến owner sang chữ thường để tên image hợp lệ. |
| Xử lý lỗi tải Gradle khi chạy thử Docker Compose. | Tăng timeout Wrapper, sau đó thử image chứa sẵn Gradle và dùng `curl` có sẵn trong runtime. | **Giữ** timeout mới cho Wrapper. **Đổi** sang image Gradle trong Dockerfile vì việc tải bản phân phối vẫn quá chậm. **Bỏ** bước APT thừa. |
| Kiểm tra phát hành sau khi GitHub nhận tag. | Xác minh commit và ref qua API, dùng `actionlint`, thêm cách chạy thủ công với tag đã push. | **Giữ** trigger khi push tag. **Thêm** nút chạy lại vì API trả 0 lượt chạy sau hai lần push. Check vẫn yêu cầu commit thuộc `main`. |
