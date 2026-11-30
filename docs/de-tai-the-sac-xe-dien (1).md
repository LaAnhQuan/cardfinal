# Hệ thống thẻ sạc xe điện thông minh

> Đồ án môn Phát triển phần mềm trong thẻ thông minh – Lớp L01 – Nhóm 18

## 1. Tổng quan

Hệ thống mô phỏng việc dùng **thẻ thông minh (Java Card)** để sử dụng dịch vụ sạc xe điện: xác thực chủ thẻ, lưu hồ sơ, giữ số dư ví trả trước, thanh toán phiên sạc và ký biên nhận số.

Toàn bộ hệ thống chạy trên máy tính, không cần phần cứng:

- **Thẻ**: applet chạy trên *Java Card Simulator*.
- **Trạm sạc / quầy nạp tiền**: phần mềm desktop mô phỏng, giao tiếp với thẻ bằng lệnh **APDU**.
- **Web Admin**: hệ thống quản trị trung tâm (thẻ, người dùng, trạm sạc, bảng giá, đối soát).

**Mục tiêu**
1. Thẻ tự bảo vệ dữ liệu và tiền của chủ thẻ (PIN, mã hóa, khóa riêng không rời khỏi thẻ).
2. Mỗi giao dịch đều có biên nhận ký số, kiểm chứng được và chống phát lại.
3. Quản trị viên khóa, thu hồi, cấp lại thẻ và đối soát giao dịch được mà không cần tin tưởng trạm sạc.

## 2. Các thành phần

```
+--------------------+   APDU    +-------------------------+
| Thẻ (Java Card Sim)|<--------->| Phần mềm trạm sạc /     |
|  - Applet          |           | quầy nạp tiền (desktop) |
|  - PIN, ví, hồ sơ  |           +------------+------------+
|  - Khóa RSA/ECC    |                        |
+--------------------+                        | giao dịch + biên nhận
                                              v
                                   +----------+-----------+
                                   |  Web Admin + CSDL    |
                                   |  - Quản lý thẻ/trạm  |
                                   |  - Bảng giá, blacklist|
                                   |  - Đối soát (verify) |
                                   |  - Thống kê, nhật ký |
                                   +----------------------+
```

| Thành phần | Vai trò |
|---|---|
| **Applet trên thẻ** | Lưu PIN/PUK, hồ sơ chủ thẻ và ảnh chân dung (mã hóa), số dư ví, hạng thành viên, trạng thái phiên sạc, bộ đếm giao dịch; sinh khóa và ký biên nhận |
| **Phần mềm trạm sạc** | Đọc thẻ, xác thực PIN, bắt đầu/kết thúc phiên sạc, tính kWh và chi phí theo bảng giá, yêu cầu thẻ trừ tiền |
| **Phần mềm quầy nạp tiền** | Nạp tiền vào ví thẻ (tiền mặt hoặc QR chuyển khoản), cấp thẻ, cấp lại thẻ |
| **Web Admin** | Quản trị thẻ, người dùng, trạm, bảng giá, danh sách đen; đối soát và thống kê |

## 3. Chức năng

### 3.1 Bảo mật thẻ
- PIN 6 số; nhập sai quá **5 lần** thì khóa thẻ.
- Bắt buộc **đổi PIN ở lần sử dụng đầu tiên**; cho phép đổi PIN sau đó.
- Mở khóa thẻ bằng **PUK**.

### 3.2 Hồ sơ chủ thẻ
- Dữ liệu trên thẻ: mã thẻ, họ tên, số điện thoại, biển số xe, loại xe / chuẩn cổng sạc và **ảnh chân dung** của chủ thẻ.
- Ảnh được nén nhỏ trước khi ghi (dự kiến ≤ 10 KB do giới hạn bộ nhớ thẻ) và truyền giữa phần mềm với thẻ bằng **nhiều lệnh APDU nối tiếp** (chia khối / extended APDU).
- Mã hóa **AES-128**, khóa dẫn xuất từ PIN, áp dụng cho cả hồ sơ và ảnh; khi đổi PIN, toàn bộ dữ liệu (kể cả ảnh) được **mã hóa lại** bằng khóa mới.
- Đọc hoặc sửa hồ sơ, ảnh đều phải xác thực PIN.
- Khi quẹt thẻ tại trạm hoặc quầy, phần mềm hiển thị ảnh để nhân viên **đối chiếu nhận dạng** chủ thẻ.
- Khi cấp lại thẻ, ảnh được chuyển từ thẻ cũ sang thẻ mới cùng hồ sơ.

### 3.3 Ví trả trước
- Nạp tiền: tiền mặt tại quầy hoặc quét mã QR chuyển khoản.
- Trừ tiền khi sạc.
- Mọi giao dịch nạp/trừ đều yêu cầu PIN.

### 3.4 Phiên sạc
1. Người dùng quẹt thẻ và nhập PIN tại trạm sạc mô phỏng để bắt đầu.
2. Khi kết thúc, trạm tính điện năng (kWh) và chi phí theo bảng giá (có áp giảm giá theo hạng).
3. Trạm yêu cầu thẻ trừ tiền.
4. Thẻ phát hành **biên nhận ký số** bằng khóa riêng RSA/ECC sinh ngay trên thẻ, kèm **bộ đếm giao dịch (counter)** chống replay.
5. Nếu mất kết nối giữa chừng, phiên sạc được **khôi phục** dựa trên trạng thái lưu trên thẻ.

### 3.5 Hạng thành viên
- Standard, Silver, Gold theo tổng chi tiêu.
- Tự động giảm giá theo hạng.

### 3.6 Khóa, thu hồi, cấp lại thẻ
- Khóa thẻ khi người dùng báo mất.
- Thu hồi thẻ để tái sử dụng.
- Cấp thẻ mới kèm chuyển số dư và thông tin hồ sơ từ thẻ cũ.

### 3.7 Web Admin
- Quản lý thẻ, người dùng, trạm sạc, bảng giá, danh sách đen.
- **Đối soát giao dịch**: xác minh chữ ký biên nhận bằng public key đã đăng ký của thẻ.
- Thống kê doanh thu, sản lượng điện, số phiên sạc.

### 3.8 Nhật ký
- Ghi lại mọi thao tác nạp tiền, sạc, nâng hạng, khóa/mở thẻ.
- Nhật ký **không được phép chỉnh sửa**.

## 4. Cơ chế bảo mật

| Mối đe dọa | Biện pháp |
|---|---|
| Dò đoán PIN | Giới hạn 5 lần sai, khóa thẻ, mở bằng PUK |
| Đọc trộm dữ liệu cá nhân (kể cả ảnh) | AES-128, khóa dẫn xuất từ PIN |
| Dùng thẻ của người khác | Đối chiếu ảnh chân dung hiển thị khi quẹt thẻ, kết hợp xác thực PIN |
| Sao chép / giả mạo thẻ | Khóa riêng sinh trên thẻ, không xuất ra ngoài |
| Giả mạo biên nhận | Ký số RSA/ECC, Web Admin xác minh bằng public key |
| Phát lại biên nhận (replay) | Bộ đếm giao dịch tăng dần; Admin lưu counter cuối của từng thẻ và từ chối counter nhỏ hơn hoặc bằng |
| Thẻ bị mất | Admin khóa thẻ, đưa vào danh sách đen, cấp lại thẻ và chuyển số dư |
| Sửa lịch sử | Nhật ký chỉ ghi thêm, không sửa |

**Lưu ý thiết kế:** PIN 6 số chỉ có 10⁶ khả năng nên khóa AES nên được dẫn xuất trong applet với salt riêng mỗi thẻ (ví dụ SHA-256(PIN ‖ salt)); an toàn dựa vào việc thẻ khóa sau 5 lần sai.

## 5. Luồng chính

### Phiên sạc

```
Người dùng      Trạm sạc            Thẻ                 Web Admin
   |  quẹt thẻ     |                  |                      |
   |-------------->| chọn applet      |                      |
   |  nhập PIN     |----------------->|                      |
   |-------------->| VERIFY PIN       |                      |
   |               |----------------->| (đúng) mở khóa       |
   |               | bắt đầu phiên    |                      |
   |               |----------------->| lưu trạng thái phiên |
   |               |   ... sạc (mô phỏng kWh) ...            |
   |               | tính chi phí     |                      |
   |               | yêu cầu trừ tiền |                      |
   |               |----------------->| trừ ví, tăng counter |
   |               |<-----------------| biên nhận đã ký      |
   |               |-------------------------------------->  | lưu + kiểm chứng
```

### Đối soát
Web Admin lấy biên nhận → xác minh chữ ký bằng public key của thẻ → kiểm tra counter tăng dần → đánh dấu hợp lệ hoặc nghi ngờ.

## 6. Vai trò sử dụng

| Vai trò | Thao tác chính |
|---|---|
| Chủ thẻ | Sạc xe, xem/sửa hồ sơ, đổi PIN |
| Nhân viên quầy | Cấp thẻ, nạp tiền, cấp lại thẻ |
| Quản trị viên | Quản lý trạm/bảng giá, khóa/thu hồi thẻ, danh sách đen, đối soát, thống kê |

## 7. Phạm vi demo

- Chạy hoàn toàn trên máy tính với Java Card Simulator.
- Phần mềm desktop mô phỏng **trạm sạc** và **quầy nạp tiền**, giao tiếp với thẻ qua APDU.
- Điện năng sạc (kWh) được mô phỏng bằng bộ đếm theo thời gian.
- Ảnh chân dung dùng ảnh nhỏ đã nén để vừa bộ nhớ simulator; cần kiểm tra giới hạn bộ nhớ và kích thước APDU của simulator được chọn.
- Có thể chuyển sang thẻ Java Card thật và đầu đọc PC/SC về sau nếu có thiết bị.

## 8. Thuật ngữ

| Thuật ngữ | Giải thích |
|---|---|
| **Java Card / Applet** | Nền tảng và chương trình chạy bên trong thẻ thông minh |
| **APDU** | Định dạng lệnh/phản hồi giữa phần mềm và thẻ |
| **PIN / PUK** | Mã mở thẻ hằng ngày / mã mở khóa khi thẻ bị khóa |
| **AES-128** | Thuật toán mã hóa đối xứng bảo vệ hồ sơ |
| **RSA / ECC** | Mật mã khóa công khai dùng để ký biên nhận |
| **Biên nhận ký số** | Bằng chứng giao dịch do thẻ ký bằng khóa riêng |
| **Counter** | Số đếm tăng dần mỗi giao dịch để chống phát lại |
| **Replay** | Tấn công gửi lại một giao dịch hợp lệ đã xảy ra |
| **Đối soát** | So khớp và xác minh giao dịch ở phía hệ thống |
