# Thiết kế mốc 2: mã hóa AES dữ liệu thẻ + xác thực thẻ bằng RSA

- Ngày: 2026-12-07. Hạn mốc 2: 14/12/2026.
- Dựa trên: `docs/superpowers/specs/2026-11-29-the-sac-xe-dien-design.md` (mục 4, 5).
- Ký hiệu: **[Bạn chốt]** = người làm đồ án đã chọn. **[Đề xuất]** = Claude đề xuất, sửa được.

## 1. Mục đích

Đề môn học yêu cầu ở mốc 2: **mã hóa AES thông tin trên thẻ** và **xác thực thẻ bằng RSA**.

- AES: ai đọc được bộ nhớ thẻ cũng không thấy hồ sơ, ảnh của khách.
- RSA: hệ thống biết thẻ đang cắm là **thẻ thật** do quầy phát hành, không phải thẻ giả hay bản sao.

## 2. Mục tiêu / không làm / thất bại nếu

| Mục tiêu | Không làm ở mốc 2 | Coi là thất bại nếu |
|---|---|---|
| Hồ sơ 128 byte lưu trên thẻ ở dạng mã AES | Lệnh do server ký (`GET_CHALLENGE`, chiều B) → mốc 3 cùng nạp tiền | Có lệnh nào đọc được bản mã hoặc khóa K/khóa riêng ra ngoài |
| Ảnh lưu trên thẻ ở dạng mã AES | Lưu khóa công khai vào MySQL → mốc 3 | Web phải đổi cách dùng (người dùng thấy khác) ngoài nút mới |
| Lệnh `AUTHENTICATE`: thẻ ký số ngẫu nhiên của backend | Sửa `card-bridge\` (bản cũ, sẽ bỏ) | Đổi PIN/PUK làm mất hồ sơ, ảnh |
| Backend kiểm chữ ký, web có nút "Xác thực thẻ" | RSA-2048 | |

## 3. Ràng buộc

- Java Card 2.2.2, chạy được trên **cả JCIDE và jCardSim**; code applet không dấu, không tạo đối tượng mới lúc chạy (tạo hết trong constructor).
- Khóa AES = khóa K 16 byte đã có (sinh lúc ISSUE, bọc bằng PIN/PUK, mở vào `ram[64..80)` khi VERIFY_PIN/UNBLOCK đúng). **Không đổi cơ chế PIN/PUK.**
- Đổi PIN, mở khóa bằng PUK: **không mã hóa lại** dữ liệu (K không đổi).
- Thẻ đã phát hành ở mốc 1 phải phát hành lại (định dạng lưu đổi). Chấp nhận được vì đang là đồ án.

## 4. Các cách đã cân nhắc

### 4.1 Xác thực thẻ (chiều nào) — **[Bạn chốt] A**

| Cách | Đánh đổi | Chọn |
|---|---|---|
| **A. Thẻ ký số ngẫu nhiên của backend** | Đúng nghĩa "xác thực thẻ"; nhanh; demo rõ | ✅ |
| B. Server ký, thẻ kiểm (`GET_CHALLENGE`) | Cần cho nạp tiền, khóa thẻ; chưa có nghiệp vụ dùng nó | Để mốc 3 |

### 4.2 Cách ký trên thẻ — **[Đề xuất]**

| Cách | Đánh đổi | Chọn |
|---|---|---|
| `Signature.ALG_RSA_SHA_PKCS1` | Có sẵn nhưng dùng SHA-1 (lỗi thời) | ✗ |
| `ALG_RSA_SHA_256_PKCS1` | JCIDE không có (đã thử 29/11) | ✗ |
| **SHA-256 + tự ghép đệm PKCS#1 v1.5 + `Cipher.ALG_RSA_NOPAD`** | Viết thêm ~20 dòng; đã thử chạy, `SHA256withRSA` của JDK kiểm đúng | ✅ |

### 4.3 Mã hóa hồ sơ, ảnh — theo thiết kế 29/11

| Cách | Đánh đổi | Chọn |
|---|---|---|
| AES-ECB | Đơn giản nhưng khối giống nhau ra bản mã giống nhau (lộ mẫu, vd đệm byte 0) | ✗ |
| **AES-CBC, IV ngẫu nhiên mỗi lần ghi** | Thêm 16 byte IV | ✅ hồ sơ |
| Mã cả ảnh một lần ở cuối | Cần RAM 8 KB, thẻ không có | ✗ |
| **Ảnh: mỗi khối 240 byte là một chuỗi CBC riêng** | Bắt buộc ghi/đọc theo khối 240 | ✅ ảnh |

## 5. Thiết kế

### 5.1 Lệnh mới `AUTHENTICATE` (CLA 80, INS **04**)

> Lúc làm (14/12) đổi INS `30` → `04`, vì thiết kế mốc 3 bước 1 dùng `30` cho `GET_BALANCE`.
> jCardSim chỉ nhận 127 byte cho `ALG_RSA_NOPAD` chế độ mã: applet thử 128 byte, gặp `ILLEGAL_USE` thì bỏ byte `00` đầu EM.

| | |
|---|---|
| Dữ liệu vào | R: 16 byte ngẫu nhiên do backend sinh (Lc = 16) |
| Trả về | Chữ ký 128 byte |
| Trạng thái cho phép | Mọi trạng thái đã phát hành (giống `GET_PUBKEY`) |
| PIN | **Không cần** — đây là xác thực thẻ, không phải xác thực người |
| Lỗi | Thẻ trắng → `6985`; Lc ≠ 16 → `6700` |

- Thông điệp ký: `M = "EVA1" ‖ mã thẻ (8) ‖ R (16)` = 28 byte. Tiền tố `EVA1` để chữ ký này không bị dùng nhầm làm biên nhận (biên nhận ở mốc 3 dùng tiền tố khác).
- `EM = 00 01 FF…FF 00 ‖ DigestInfo-SHA256 (19 byte) ‖ SHA-256(M) (32 byte)`, dài 128 byte (74 byte FF).
- Chữ ký = RSA-NOPAD bằng khóa riêng của thẻ trên `EM`. Backend kiểm bằng `Signature.getInstance("SHA256withRSA")` trên `M`.
- Chỉ dùng `ram[0..64)` và bộ đệm APDU; **không đụng `ram[64..80)`** (K có thể đang mở).
- `MatMa` thêm một `Cipher ALG_RSA_NOPAD` tạo trong constructor.

### 5.2 Hồ sơ mã hóa

- Lưu: `ivHoSo (16) ‖ AES-CBC-NOPAD(K, hồ sơ 128 byte)` (128 chia hết 16, không cần đệm).
- `WRITE_PROFILE`: sinh IV mới → mã vào vùng tạm → chép IV + bản mã vào EEPROM **trong một giao dịch** (mất điện giữa chừng thì giữ bản cũ).
- `READ_PROFILE`: giải mã ra bộ đệm APDU, trả 128 byte rõ như mốc 1.
- Cờ `coHoSo`: thẻ mới phát hành chưa ghi hồ sơ thì `READ_PROFILE` trả 128 byte 0 như mốc 1 (không giải mã rác).
- Khóa AES cho K: nạp từ `ram[64..80)` ngay trước khi dùng, `clearKey()` ngay sau.
- Điều kiện trạng thái, PIN: **giữ nguyên** mốc 1.

### 5.3 Ảnh mã hóa

- Khi ghi ở vị trí 0 (ảnh mới): sinh `ivAnh` 16 byte ngẫu nhiên.
- Khối thứ `i` (vị trí `i × 240`): `IV_i = AES-ECB(K, 14 byte đầu ivAnh ‖ i (2 byte))`, mã AES-CBC riêng từng khối.
- Khối cuối ngắn hơn 240: đệm byte 0 tới bội 16 rồi mã; `doDaiAnh` vẫn là độ dài thật. 8192 chia hết 16 nên không tràn.
- Luật mới cho `WRITE_PHOTO` / `READ_PHOTO`:
  - Vị trí phải là bội của 240, sai → `6B00`.
  - Mỗi gói ghi tối đa 240 byte, quá → `6700`.
  - Đọc trả `min(240, doDaiAnh − vị trí)` byte rõ (tối đa Le).
  - Các luật cũ giữ nguyên: không để lỗ hổng, quá 8192 → `6A84`, gói rỗng ở vị trí 0 = xóa ảnh.
- Backend hiện đã chia gói 240 byte cả khi ghi lẫn đọc nên **web và backend không phải đổi** phần ảnh.

### 5.4 Backend (Spring Boot)

- `DichVuThe.phatHanh`: sau `ISSUE` gọi `GET_PUBKEY`, lưu `Map<mã thẻ, modulus>` trong RAM (đặt trong một lớp riêng, vd `SoKhoaThe`, để mốc 3 thay bằng MySQL).
- `xacThucThe()`: đọc mã thẻ (`GET_STATUS`) → sinh R bằng `SecureRandom` → `AUTHENTICATE` → kiểm chữ ký.
- `POST /api/xac-thuc-the` trả:
  - `{ok:true, thatThe:true, maThe}`
  - `{ok:true, thatThe:false, maThe, lyDo:"Thẻ chưa đăng ký với hệ thống"}` (không có khóa công khai)
  - `{ok:true, thatThe:false, maThe, lyDo:"Chữ ký sai — thẻ giả"}`
  - Lỗi thẻ (thẻ trắng…) trả như các API khác.
- Giới hạn mốc 2: tắt backend là mất danh sách khóa; ở chế độ JCIDE thẻ vẫn còn → báo "chưa đăng ký" cho tới khi phát hành lại. Mốc 3 sửa bằng MySQL.

### 5.5 Web (Angular, trang `/quay`)

- Nút **"Xác thực thẻ"** → gọi API, hiện "Thẻ thật ✅ (mã thẻ …)" hoặc "Không xác thực được ❌ — lý do".
- `the.service.ts` thêm `xacThucThe()`.

### 5.6 Test (TDD)

| Nơi | Test chính |
|---|---|
| `applet-test` | Chữ ký kiểm đúng bằng `SHA256withRSA` với khóa từ `GET_PUBKEY`; R khác → chữ ký khác; thẻ trắng 6985; Lc sai 6700; không cần PIN; không làm mất K (VERIFY rồi AUTHENTICATE rồi đọc hồ sơ vẫn được) |
| `applet-test` | Hồ sơ: ghi rồi đọc lại đúng; **mảng lưu trên thẻ không chứa chữ rõ** (đọc trường riêng bằng reflection trong test); ghi 2 lần cùng nội dung → bản mã khác (IV mới); đổi PIN / mở bằng PUK vẫn đọc được |
| `applet-test` | Ảnh: ghi/đọc 3000 byte và 8192 byte đúng; bộ nhớ không chứa ảnh rõ; vị trí không bội 240 → 6B00; gói > 240 → 6700; các test ảnh cũ sửa theo luật mới |
| `backend` | Xác thực thẻ thật → `thatThe:true`; xóa khóa khỏi sổ → "chưa đăng ký"; khóa sai (thẻ khác) → "chữ ký sai"; qua HTTP |
| `web` | Nút gọi service, hiện đúng 2 kết quả |

### 5.7 Tài liệu cập nhật

- `specs/001-phat-hanh-the/contracts/apdu.md`: thêm INS 30, luật ảnh mới.
- `applet/lenh-jcide.txt`: thêm lệnh `AUTHENTICATE` mẫu.
- `docs/luong-code.md`: thêm luồng "Xác thực thẻ" và đoạn mã hóa hồ sơ/ảnh.

## 6. Để người làm tự quyết

- Tên lớp, tên hàm cụ thể; vị trí vùng tạm trong `ram`/bộ đệm APDU (miễn không đè K).
- Dùng `Cipher.ALG_AES_BLOCK_128_CBC_NOPAD` có sẵn hay tự làm CBC bằng ECB (chọn cách chạy được trên cả JCIDE và jCardSim).
- Thứ tự các bước TDD.
