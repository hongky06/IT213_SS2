# Phân tích & Lựa chọn — Cấu hình đa môi trường (Profiles) trong Spring Boot

## 1. Phương án tối ưu nhất: Phương án B

**Lý do lựa chọn:**
Phương án B là phương án cấu hình chính xác và tối ưu nhất vì nó tuân thủ chặt chẽ nguyên tắc hoạt động của **Spring Profiles**, đảm bảo tính đóng gói (encapsulation) và dễ bảo trì.

- **Cơ chế hoạt động của Spring Profiles:** Phương án này tách biệt cấu hình thành các file riêng biệt (`application-local.properties` cho môi trường Development/Testing và `application-cloud.properties` cho môi trường Staging/Production). Thông qua `application.properties`, ứng dụng chỉ định profile nào đang được kích hoạt (`spring.profiles.active=local`). Khi chạy trên Staging/Production, ta chỉ cần thay đổi profile active thành `cloud` (ví dụ: qua tham số dòng lệnh hoặc biến môi trường `SPRING_PROFILES_ACTIVE=cloud`), ứng dụng sẽ tự động nạp đúng file cấu hình tương ứng mà không cần phải thay đổi bất kỳ dòng mã nào.
- **Tính đóng gói và dễ bảo trì:** Việc tách bạch cấu hình giúp mã nguồn rõ ràng, lập trình viên không bị nhầm lẫn hay phải nhìn thấy cấu hình của môi trường khác. Việc thêm/sửa/xóa thông số của một môi trường hoàn toàn độc lập và an toàn.
- **Tương thích với Spring AI Auto-configuration:** Khi profile `local` được kích hoạt, chỉ các properties của Ollama trong `application-local.properties` được nạp. Cơ chế Auto-configuration của Spring Boot sẽ nhận diện các properties này và tự động tạo Bean `ChatModel` tương ứng cho Ollama. Các properties của OpenAI bị thiếu (vì file `application-cloud.properties` không được nạp), do đó quá trình Auto-configuration cho OpenAI sẽ bị tự động bỏ qua (back-off condition), đảm bảo trong context ứng dụng chỉ tồn tại duy nhất 1 Bean `ChatModel` tương ứng với môi trường hiện tại.

---

## 2. Phân tích điểm hạn chế và lỗi kỹ thuật của các phương án còn lại

### Phương án A:
**Nhược điểm và lỗi kỹ thuật:**
- **Nguy cơ lỗi nạp chồng/Conflict Bean (NoUniqueBeanDefinitionException):** Khi gộp chung tất cả các properties vào một file `application.properties`, Spring Boot sẽ đọc toàn bộ cấu hình. Khi Spring AI Auto-configuration phát hiện có đầy đủ thông tin của cả 2 nền tảng, nó sẽ tạo ra hai Bean `ChatModel` (một cho Ollama và một cho OpenAI). Khi lập trình viên inject `ChatModel` vào mã nguồn (ví dụ `@Autowired ChatModel chatModel`), Spring sẽ báo lỗi vì không biết phải ưu tiên chọn Bean nào (conflict bean).
- **Nguy cơ lỗi khởi động ứng dụng (Startup Failure):** Trên môi trường dev local, nếu biến môi trường `${OPENROUTER_API_KEY}` không được khai báo trong hệ điều hành của lập trình viên, Spring Boot sẽ ném ra ngoại lệ không thể resolve placeholder (`IllegalArgumentException` hoặc `BindException`) ngay khi khởi động, làm ứng dụng bị crash.
- **Kém bảo mật và rườm rà:** Gộp chung thông tin liên kết của môi trường Production vào file cấu hình dùng trên môi trường Local là vi phạm nguyên tắc an toàn, dễ gây lộ lọt các API Key hoặc nhầm lẫn gọi nhầm API thật khi đang test.

### Phương án C:
**Nhược điểm và lỗi kỹ thuật:**
- **Cấu hình sai key properties chuẩn của Spring AI:** Phương án này không tuân thủ các quy chuẩn properties của Spring Boot/Spring AI mà tự ý thiết lập key riêng, dẫn đến lỗi kỹ thuật:
  - `spring.ai.active-model-type=ollama`: Đây không phải là một property tiêu chuẩn có sẵn trong Spring AI. Spring AI không có cơ chế chuyển đổi tự động dựa trên từ khóa này.
  - `spring.ai.ollama.url` và `spring.ai.openai.url`: Sai cú pháp property cấu hình URL chuẩn của thư viện. Key chuẩn của Spring AI phải là `spring.ai.ollama.base-url` và `spring.ai.openai.base-url`.
- **Mất đi tính năng Auto-configuration của Spring Boot:** Vì các key cấu hình bị viết sai quy tắc chuẩn, Spring Boot sẽ không tự động cấu hình các Bean cần thiết cho AI. Thay vào đó, lập trình viên sẽ phải tự viết các `@Configuration` class bằng Java, đọc biến bằng `@Value`, sử dụng câu lệnh `if-else` (dựa theo biến `active-model-type`) và tự tạo client một cách thủ công hoàn toàn. Việc này tốn kém công sức, phức tạp và đánh mất ý nghĩa tự động hóa của framework.
