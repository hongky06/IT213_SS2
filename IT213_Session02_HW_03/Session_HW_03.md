# Bài 3: Phân tích Tài chính — Tính toán chi phí AI

## 1. Tính toán chi phí hàng ngày và hàng tháng (Cơ bản)

**Dữ liệu đầu vào (mỗi ngày):**
- Số lượng hóa đơn: 10,000
- Input tokens/hóa đơn: 1,500 tokens
- Output tokens/hóa đơn: 500 tokens
- Tổng Input tokens/ngày: 10,000 × 1,500 = 15,000,000 tokens (15M)
- Tổng Output tokens/ngày: 10,000 × 500 = 5,000,000 tokens (5M)

### Mô hình A (Direct API - DeepSeek Chat)
- **Đơn giá:** Input = $0.14 / 1M; Output = $0.28 / 1M
- **Chi phí Input ngày:** 15 × 0.14 = $2.10
- **Chi phí Output ngày:** 5 × 0.28 = $1.40
- **Tổng chi phí 1 ngày:** 2.10 + 1.40 = **$3.50**
- **Tổng chi phí 1 tháng (30 ngày):** 3.50 × 30 = **$105.00**

### Mô hình B (API Aggregator - OpenRouter gọi Gemini 2.5 Flash)
- **Đơn giá:** Input = $0.075 / 1M; Output = $0.30 / 1M
- **Chi phí Input ngày:** 15 × 0.075 = $1.125
- **Chi phí Output ngày:** 5 × 0.30 = $1.50
- **Tổng chi phí 1 ngày:** 1.125 + 1.50 = **$2.625**
- **Tổng chi phí 1 tháng (30 ngày):** 2.625 × 30 = **$78.75**

---

## 2. Tính toán chi phí điều chỉnh cho Mô hình B (Có tính tỷ lệ lỗi/retry)

Theo đề bài, lỗi kết nối 0.5% qua Aggregator gây ra việc phải retry, làm tốn thêm 5% tổng số Input token hàng ngày.
- **Input tokens phát sinh do retry:** 5% × 15M = 0.75M tokens/ngày.
- **Chi phí Input phát sinh ngày:** 0.75 × $0.075 = $0.05625
- **Chi phí Input mới của Mô hình B:** $1.125 + $0.05625 = $1.18125
- **Tổng chi phí 1 ngày (đã điều chỉnh):** 1.18125 (Input) + 1.50 (Output) = **$2.68125**
- **Tổng chi phí 1 tháng (đã điều chỉnh):** 2.68125 × 30 = **$80.4375**

*(Dù có tính thêm phí retry, Mô hình B ($80.44/tháng) vẫn rẻ hơn Mô hình A ($105.00/tháng))*

---

## 3. Phân tích Trade-off Kiến trúc và Quyết định chọn mô hình (Góc độ Kỹ sư Giải pháp)

Dưới góc độ xây dựng hệ thống bền vững cho doanh nghiệp Logistics (xử lý 10,000 hóa đơn/ngày là một tác vụ mang tính sản xuất (Production) cực kỳ quan trọng), chi phí chỉ là một phần của bức tranh. Ta cần phân tích các yếu tố phi tài chính:

### Phân tích các yếu tố phi tài chính

1. **SLA (Cam kết chất lượng dịch vụ) & Stability (Tính ổn định):**
   - **Direct API (Mô hình A):** Bạn làm việc trực tiếp với nhà cung cấp. Kiến trúc mạng chỉ có 1 chặng (Client -> DeepSeek). Khi có sự cố, bạn dễ dàng khiếu nại hoặc nhận hỗ trợ trực tiếp.
   - **Aggregator (Mô hình B):** Đi qua một lớp trung gian (Client -> OpenRouter -> Google Gemini). Hệ thống của bạn giờ đây gánh chịu rủi ro sập mạng từ **cả 2 nơi** (nếu Google sập hoặc OpenRouter sập, bạn đều bị gián đoạn). Tỉ lệ lỗi 0.5% như đề bài nêu chứng minh sự thiếu ổn định này.

2. **Latency (Độ trễ):**
   - **Mô hình A:** Gửi trực tiếp nên độ trễ mạng thấp nhất có thể.
   - **Mô hình B:** Luôn có độ trễ tăng thêm (Extra Hop) do request phải đi vòng qua server của Aggregator trước khi đến server của Google, sau đó kết quả lại đi ngược về. Độ trễ có thể dao động mạnh vào giờ cao điểm của Aggregator.

3. **Vendor Lock-in (Sự phụ thuộc vào nhà cung cấp):**
   - **Mô hình A:** Rủi ro Lock-in trung bình. Dù bị khóa vào nền tảng của nhà cung cấp, hiện nay DeepSeek cung cấp API tương thích 100% với chuẩn OpenAI, nên việc đổi sang mô hình khác (dùng chuẩn OpenAI) cũng khá dễ dàng bằng cách đổi Base URL.
   - **Mô hình B:** Hoàn toàn không bị Lock-in vào một mô hình AI cụ thể. Bạn có thể đổi từ Gemini sang Llama, Claude chỉ bằng một thao tác đổi tên chuỗi mô hình trong request. Tuy nhiên, bạn lại bị **Lock-in vào chính Aggregator (OpenRouter)**.

### Quyết định lựa chọn cho dự án lâu dài: MÔ HÌNH A (Direct API)

**Lý do:**
1. **Chi phí chênh lệch không đáng kể đối với Enterprise:** Mức chênh lệch giữa hai mô hình khoảng **$24.5 / tháng** ($105 - $80.44) là một con số quá nhỏ đối với chi phí vận hành một hệ thống Logistics xử lý 300,000 hóa đơn/tháng. Đánh đổi sự ổn định lấy $24.5 là không bõ công.
2. **Độ ổn định đặt lên hàng đầu:** Đối với nghiệp vụ trích xuất hóa đơn logistics, tốc độ xử lý nhanh (Low Latency) và tỉ lệ thành công cao (High SLA) là cốt lõi. Việc liên tục bị lỗi 0.5% phải viết code xử lý Retry sẽ gia tăng chi phí ẩn (công sức bảo trì code, xử lý lỗi hệ thống, trễ nải quy trình giao nhận).
3. **Bảo mật dữ liệu (Data Privacy):** Hóa đơn doanh nghiệp chứa thông tin nhạy cảm. Việc đi qua một Aggregator bên thứ 3 (như OpenRouter) làm tăng rủi ro lộ lọt dữ liệu, trong khi kết nối Direct API thường có thỏa thuận bảo mật dữ liệu doanh nghiệp (Zero Data Retention) rõ ràng hơn từ nhà cung cấp gốc.

**Kết luận:** Dù Mô hình B rẻ hơn đôi chút trên giấy tờ, **Mô hình A (Direct API)** mới là lựa chọn đúng đắn và an toàn nhất cho một hệ thống Production cấp doanh nghiệp yêu cầu tính ổn định lâu dài.
