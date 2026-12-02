# Research: phần 1a

## Đã thử

**jCardSim 3.0.6.0 (2026-12-01), trên JDK 8, 17, 21 — kết quả như nhau**

| Thử | Kết quả |
|---|---|
| AES-128 ECB | Đúng giá trị FIPS-197 |
| AES-128 CBC | Mã rồi giải ra đúng dữ liệu |
| SHA-256 | Khớp JDK |
| Số ngẫu nhiên | Hai lần khác nhau |
| Sinh khóa RSA-1024 | 0,1–0,2 giây; số mũ `010001` |
| Thẻ ký `ALG_RSA_NOPAD` + `MODE_DECRYPT` | JDK xác minh đúng, từ chối dữ liệu bị sửa |
| Thẻ ký `ALG_RSA_NOPAD` + `MODE_ENCRYPT` | Được, **nếu dữ liệu vào bắt đầu từ vị trí ≥ 1** (xem dưới) |
| Thẻ kiểm tra chữ ký server, khóa công khai + `MODE_ENCRYPT` | Đúng; từ chối khi sửa dữ liệu hoặc chữ ký |
| `OwnerPIN` giới hạn 5 | Khóa sau lần sai thứ 5 |

**Lỗi của jCardSim:** ở `MODE_ENCRYPT`, nó so `độ dài − vị trí bắt đầu` với 127 byte, nên dữ liệu 128 byte bắt
đầu ở vị trí 0 bị từ chối (`CryptoException ILLEGAL_USE`, hiện ra `6F00` hoặc `6F15`). Bắt đầu từ vị trí 1 trở
đi thì chạy đúng. Code applet MUST để dữ liệu vào của `MODE_ENCRYPT` ở vị trí ≥ 1 (ví dụ chữ ký nằm trong bộ
đệm APDU ở vị trí 5).

**JCIDE (2026-11-29):** ký `ALG_RSA_NOPAD` với khóa riêng, cả hai chế độ cho cùng một chữ ký. Chi tiết khác ở
mục 2 của bản thiết kế.

**JCIDE (2026-12-02), `Spike0/DoApplet`, tạo đủ 18 đối tượng của applet thật trong constructor:**

| Đo | Kết quả |
|---|---|
| RAM trước / sau khi tạo đối tượng | 1.498 → **777 byte** còn trống (cả RESET và DESELECT) |
| Lỗi khi tạo | Không; tạo đủ 18/18 |
| Bộ nhớ lâu dài còn | ≥ 32.767 byte (đã cấp ảnh 10.240 byte) |
| Bộ đệm APDU | **261 byte** |
| Sinh khóa RSA-1024 | Được (chưa bấm giờ) |
| Thẻ ký (`MODE_DECRYPT`, khóa riêng) rồi tự kiểm (`MODE_ENCRYPT`, khóa công khai) | Đúng (`01`) |

Lệnh dài bị lỗi khi dán vào JCIDE: chép từ khung chat làm chèn dấu cách giữa dòng, JCIDE báo
`the length should be less than 2`. Lệnh viết **cách nhau từng byte** (`80 02 00 00 9A 45 56 ...`) thì dấu cách
thừa không làm hỏng.

## Quyết định

### 1. Chế độ RSA
- **Decision**: ký bằng khóa riêng + `MODE_DECRYPT`; kiểm tra bằng khóa công khai + `MODE_ENCRYPT`.
- **Rationale**: chạy ở cả jCardSim và JCIDE (JCIDE: lệnh tự ký, tự kiểm trả `01`).
- **Alternatives**: ký bằng `MODE_ENCRYPT` — cũng chạy, nhưng vướng lỗi vị trí 0 của jCardSim.

### 2. Loại khóa
- **Decision**: `KeyPair.ALG_RSA`, 1024 bit.
- **Rationale**: đã chạy trên cả hai nơi.
- **Alternatives**: `ALG_RSA_CRT` — mới thử trên jCardSim.

### 3. Thư viện test
- **Decision**: để jar trong `applet-test/lib`, chạy bằng script PowerShell.
- **Rationale**: Maven trên máy lấy qua kho nội bộ, kho này không có jCardSim.
- **Alternatives**: Maven với cấu hình riêng.

### 4. Sinh K và cặp khóa lúc nào
- **Decision**: trong ISSUE. Đối tượng `KeyPair` tạo trong constructor, `genKeyPair()` gọi ở ISSUE.
- **Rationale**: mỗi lần phát hành có khóa mới, dùng được cho cấp lại sau REVOKE.
- **Alternatives**: sinh lúc cài applet — cấp lại sẽ trùng khóa.

### 5. Bộ đệm RAM
- **Decision**: một mảng 128 byte `CLEAR_ON_DESELECT`, dùng chung; xóa phần chứa bí mật sau khi dùng.
- **Rationale**: 1a cần nhiều nhất 76 byte (K 16 + hash 32 + PUK‖salt 28); 128 byte đủ cho đệm chữ ký sau này.
- **Alternatives**: nhiều mảng riêng — tốn RAM.

### 6. Thẻ trắng trả gì
- **Decision**: GET_STATUS trên thẻ trắng luôn trả mọi trường 0, không đọc dữ liệu đã lưu.
- **Rationale**: ISSUE dở dang có thể để lại dữ liệu; thẻ trắng không được lộ ra.
- **Alternatives**: xóa dữ liệu dở dang khi khởi động — phức tạp hơn.

### 7. Mất điện giữa ISSUE
- **Decision**: không bọc cả ISSUE trong transaction; trạng thái đổi sau cùng, mọi bước trước ghi đè lại được.
- **Rationale**: sinh khóa RSA và cập nhật `OwnerPIN` không phù hợp để gom trong transaction 512 byte.
- **Cách kiểm tra**: review thứ tự ghi; test "ISSUE lỗi rồi ISSUE lại thành công". Không mô phỏng được mất điện
  thật: Stop trong JCIDE xóa luôn thẻ.

## Đo trên JCIDE (bước 0) — dừng ngày 2026-12-02, người làm đồng ý

| # | Câu hỏi | Kết quả | Kiểm chứng nốt ở |
|---|---|---|---|
| J1 | Nhận được 154 / 240 byte một lần? | Bộ đệm 261 byte; chưa gửi được lệnh dài | ISSUE trên JCIDE, cuối 1a |
| J2 | Thẻ kiểm tra chữ ký server? | Tự ký, tự kiểm đúng: cùng phép tính | TOPUP, phần 1d |
| J3 | RAM khi đủ đối tượng? | ✅ Còn 777 byte | – |
| J4 | Sinh khóa RSA-1024 mất bao lâu? | Chạy được, chưa bấm giờ | ISSUE trên JCIDE, cuối 1a |

Nếu J1 không đạt: nhận từng đoạn, giảm khối ảnh. Nếu J2 không đạt: dự phòng ở mục 2 bản thiết kế.
