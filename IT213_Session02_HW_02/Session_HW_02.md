# Bài 2: Tính toán — Cơ chế Tokenization & Context Window

## 1. Cơ chế Tokenization và đặc thù xử lý Tiếng Việt

**Tokenization là gì?**
Tokenization (Mã hóa từ vựng) là quá trình chia nhỏ văn bản thô ban đầu thành các đơn vị cơ bản nhỏ hơn gọi là "token" (có thể là một từ, một phần của từ, một âm tiết hoặc một ký tự) để các mô hình ngôn ngữ lớn (LLM) có thể xử lý bằng phép toán số học. Mỗi token sau đó sẽ được ánh xạ thành một con số (ID) trong bộ từ điển (Vocabulary) của mô hình.

**Vì sao cùng một câu văn, Tiếng Việt tiêu tốn nhiều token hơn Tiếng Anh?**
Phần lớn các LLM hiện nay (như Llama, OpenAI, Qwen) sử dụng bộ Tokenizer dựa trên thuật toán Byte-Pair Encoding (BPE) và được huấn luyện chủ yếu trên các kho dữ liệu khổng lồ bằng Tiếng Anh.
- **Đối với Tiếng Anh:** Các từ tiếng Anh phổ biến (ví dụ: "apple", "computer") thường nằm sẵn trong từ điển của Tokenizer nên mỗi từ thường chỉ tốn đúng 1 token.
- **Đối với Tiếng Việt:** Do lượng dữ liệu huấn luyện tiếng Việt ít hơn rất nhiều, các từ tiếng Việt (đặc biệt là từ ghép hoặc có chứa các dấu thanh, ký tự có dấu như ê, ơ, ư) hiếm khi có sẵn nguyên vẹn trong từ điển. Do đó, Tokenizer buộc phải cắt vụn từ tiếng Việt thành nhiều mảnh nhỏ (sub-words, hoặc thậm chí là mã hóa byte riêng lẻ). 
*Ví dụ:* Từ "Việt" có thể bị cắt thành "Vi", "ệt", dẫn đến tốn 2 hoặc 3 tokens thay vì 1 token. Đó là lý do tài liệu 8,000 từ Tiếng Việt bị độn lên thành 12,000 tokens.

---

## 2. Hiện tượng tràn Context Window và Hậu quả

**Context Window (Cửa sổ ngữ cảnh) là gì?**
Context Window là giới hạn số lượng token tối đa mà một mô hình LLM có thể nhận vào (input/prompt) và xuất ra (output/completion) trong một lượt tương tác. Nó đóng vai trò như "bộ nhớ ngắn hạn" của mô hình.

**Hiện tượng xảy ra khi gửi 12,000 tokens vào mô hình có giới hạn 8,192 tokens:**
Khi học viên gửi tài liệu cùng prompt vượt quá sức chứa của Context Window, hiện tượng **Tràn cửa sổ ngữ cảnh (Context Overflow)** sẽ xảy ra. Hậu quả cụ thể:

1. **Lỗi vượt quá giới hạn (Max Tokens Exceeded):** Nếu framework hoặc Ollama kiểm tra độ dài nghiêm ngặt, request sẽ bị từ chối và trả về lỗi HTTP, mô hình không thực hiện bất kỳ việc tóm tắt nào.
2. **Bị cắt cụt thông tin (Truncation):** Thông thường, các thư viện sẽ tự động cắt bỏ (truncate) phần đầu (hoặc phần cuối) của đoạn văn bản cho đến khi vừa vặn với kích thước 8,192 tokens. 
   - **Mất thông tin quan trọng:** Mô hình sẽ "quên" hoàn toàn đoạn đầu của tài liệu, dẫn đến bản tóm tắt bị sai lệch, thiếu hụt ý chính.
   - **Mất chỉ thị (Prompt Loss):** Nếu câu lệnh Prompt nằm ở đoạn bị cắt (ví dụ "Hãy tóm tắt văn bản sau:"), mô hình sẽ hoàn toàn không biết mình cần phải làm gì và trả lời một cách vô nghĩa.

---

## 3. Đề xuất giải pháp kỹ thuật

Để giải quyết bài toán tóm tắt tài liệu vượt quá giới hạn Context Window, ta có thể áp dụng 2 giải pháp sau:

### Giải pháp 1: Thay đổi cấu hình Context Window (Hardware-bound)
Bản thân mô hình Qwen2.5-Coder:7B có khả năng xử lý Context Window lớn hơn nhiều so với mức mặc định 8,192 (có thể lên 32k hoặc 128k). Nếu máy tính của sinh viên có lượng RAM / VRAM đủ lớn, ta có thể nâng giới hạn này lên.

**Cách thực hiện:**
- **Sửa thông số API (Spring AI):**
  Thêm property quy định tham số `num_ctx` vào file cấu hình của Spring Boot:
  ```properties
  spring.ai.ollama.chat.options.num-ctx=16384
  ```
- **Custom Modelfile Ollama:**
  Tạo một Modelfile cấu hình nâng `num_ctx`, sau đó build lại mô hình:
  ```dockerfile
  FROM qwen2.5-coder:7b
  PARAMETER num_ctx 16384
  ```
*Nhược điểm:* Việc tăng `num_ctx` lên 16K sẽ làm mức độ ngốn RAM của mô hình tăng vọt (có thể chiếm dụng thêm hàng GB RAM/VRAM). Không khả thi nếu máy tính cấu hình yếu.

### Giải pháp 2: Kỹ thuật phân mảnh & Tóm tắt gộp (Chunking & MapReduce)
Đây là phương pháp lập trình tối ưu và là "tiêu chuẩn vàng" để xử lý các siêu tài liệu mà không cần phải phụ thuộc vào phần cứng khủng. 

**Cách thực hiện:**
1. **Chunking (Chia nhỏ tài liệu):** Dùng code cắt tài liệu 12,000 tokens thành các đoạn (chunk) nhỏ gọn, ví dụ mỗi chunk dài 3,000 tokens (cần chú ý chia theo câu/đoạn văn để không làm nát nghĩa).
2. **Map (Tóm tắt từng phần):** Viết vòng lặp gửi từng chunk lên Ollama với lệnh *"Hãy tóm tắt đoạn sau"*. Ta sẽ nhận lại 4 bản tóm tắt ngắn.
3. **Reduce (Tóm tắt tổng hợp):** Gộp 4 bản tóm tắt phụ đó thành một tài liệu tổng hợp (lúc này dung lượng có thể chỉ còn 1,500 tokens). Tiếp tục gửi tài liệu đã gộp lên Ollama ở lượt cuối cùng với lệnh *"Hãy tóm tắt tổng hợp toàn bộ nội dung sau"*.

*Ưu điểm:* Vượt qua mọi giới hạn Context Window. Tài liệu dài hàng trăm nghìn chữ cũng có thể xử lý được bằng cách áp dụng đệ quy quá trình MapReduce, đồng thời tiêu tốn rất ít RAM của máy tính.
