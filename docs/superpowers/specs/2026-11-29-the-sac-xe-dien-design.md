# Thiết kế: Hệ thống thẻ sạc xe điện thông minh

- Ngày: 2026-11-29. Trạng thái: **đã duyệt 2026-11-29**
- Đề tài gốc: `docs/de-tai-the-sac-xe-dien (1).md` (lớp L01, nhóm 18). File này không thay thế đề tài, mà ghi cách làm.
- Ký hiệu: **[Bạn chốt]** = người làm đồ án đã chọn. **[Đề xuất]** = Claude đề xuất, sửa được khi duyệt.

## 1. Mục đích

Đồ án môn Phát triển phần mềm trong thẻ thông minh: mô phỏng trọn vòng đời một thẻ sạc xe điện (cấp thẻ, nạp tiền, sạc, biên nhận ký số, đối soát, khóa, cấp lại) trên một máy tính.

**Thế nào là thành công**
1. Demo được trọn các kịch bản ở mục 12 trên JCIDE, ngồi trực tiếp tại máy.
2. Người làm **nắm được từng phần** và tự giải thích được khi bảo vệ. Làm chậm, xong phần nào hiểu phần đó. [Bạn chốt]

**Không làm:** thẻ thật và đầu đọc thật; cổng thanh toán ngân hàng thật; ECC; nhiều máy trạm; xác thực hai chiều trạm–thẻ (phần nâng cao nếu còn thời gian).

**Thất bại dù chạy được:** code không ai giải thích nổi; chủ thẻ tự nạp được tiền; một phiên sạc bị trừ tiền hai lần; server lưu PIN hoặc PUK.

## 2. Ràng buộc đã đo được (phần 0)

| Điều kiện | Kết quả trên JCIDE `Simulator:Default` |
|---|---|
| Java Card | Dùng **2.2.2**. Bản 2.2.1 (như `Bai1`) không có SHA-256 |
| AES-128, SHA-256 | Đúng giá trị chuẩn (FIPS-197, SHA-256("abc")) |
| `ALG_RSA_SHA_256_PKCS1` | **Không có** |
| SHA-256 + đệm PKCS#1 tự ghép + `ALG_RSA_NOPAD`, RSA-1024 | Ký được; `SHA256withRSA` của JDK xác minh đúng và từ chối dữ liệu bị sửa |
| RSA-2048 | Sinh khóa và ký với SHA-1 được; chưa thử với SHA-256 |
| `OwnerPIN` giới hạn 5 | Khóa ngay ở lần sai thứ 5; PIN đúng sau đó bị từ chối |
| RAM còn trống | 1.498 byte (khi applet thử đã giữ 256 byte). Đối tượng mật mã tốn RAM và không được dọn |
| Bộ nhớ lâu dài | Còn từ 32.767 byte trở lên; cấp phát được mảng 10.240 byte |
| Transaction | Tối đa **512 byte**; ghi 1.024 byte thì lỗi đầy bộ đệm |
| Le sai (T=0) | Thẻ trả `6C xx`, phải gửi lại với Le = xx |
| Stop → Run | Thẻ về như mới, **mất hết dữ liệu và khóa** |
| PC/SC trong Remote Desktop | Java và JCIDE đều **không thấy** đầu đọc ảo. Ngoài phiên RDP thì Java thấy cả hai đầu đọc JAVACOS |

**Chưa kiểm chứng, phải làm sớm:**
- JCIDE (bật *Enable PC/SC*) ↔ PC/SC ↔ Java trọn vẹn, trong phiên không RDP. Làm trước khi viết `card-bridge`.
- jCardSim chạy đúng `ALG_RSA_NOPAD`, AES, SHA-256. Làm đầu phần 1.
- Thẻ kiểm tra chữ ký server bằng `ALG_RSA_NOPAD` với khóa công khai, trên cả JCIDE và jCardSim. Làm đầu phần 1.
- Đủ RAM cho mọi đối tượng ở mục 5, kể cả băm ảnh qua nhiều APDU. Đo đầu phần 1.

**Nếu không đạt** [Đề xuất]

| Không đạt | Dự phòng |
|---|---|
| JCIDE ↔ PC/SC ↔ Java | Demo web bằng jCardSim; demo riêng applet trên JCIDE bằng `/send` |
| Kiểm tra chữ ký bằng `ALG_RSA_NOPAD` | Server ký bằng RSA + SHA-1 (`ALG_RSA_SHA_PKCS1`, đã chạy trên JCIDE); báo cáo nêu điểm yếu của SHA-1 |
| jCardSim thiếu thuật toán | Test phần đó trên JCIDE bằng `/send` |
| Thiếu RAM | Bỏ băm ảnh trên thẻ trước, rồi dùng chung bộ đệm |

## 3. Cách làm đã cân nhắc

**Giao diện** [Bạn chốt: cách 1]

| Cách | Đánh đổi |
|---|---|
| **1. Angular cho trạm, quầy, admin + `card-bridge`** | Một công nghệ giao diện; thêm một chương trình trung gian. Đề ghi "phần mềm desktop" nên phải giải thích khi bảo vệ |
| 2. Swing cho trạm/quầy, Angular cho admin | Đúng chữ "desktop"; phải học thêm Swing |

**Khóa mã hóa hồ sơ** [Bạn chốt: A]

| Cách | Đánh đổi |
|---|---|
| **A. Khóa K ngẫu nhiên, bọc bằng PIN và PUK** | Quên PIN vẫn giữ được hồ sơ; đổi PIN nhanh và an toàn. Khác nguyên văn mục 3.2 |
| B. Mã hóa thẳng bằng khóa từ PIN | Quên PIN là mất hồ sơ; mã hóa lại 10 KB vượt transaction 512 byte |

**Nạp tiền** [Bạn chốt: A]

| Cách | Đánh đổi |
|---|---|
| **A. PIN + chữ ký server trên số ngẫu nhiên của thẻ** | Chủ thẻ không tự nạp được; cần có server khi nạp |
| B. Chỉ PIN | Nhanh, nhưng ai biết PIN thẻ mình đều tự nạp được |

**Chạy thẻ** [Bạn chốt: B] — hằng ngày qua RDP dùng **jCardSim**; demo dùng **JCIDE + PC/SC**. Cùng một file applet.

**Thẻ mới khi demo cấp lại** [Bạn chốt: A]

| Cách | Đánh đổi |
|---|---|
| **A. Dùng lại một thẻ ảo: `REVOKE` rồi `ISSUE` với mã thẻ, khóa mới** | Đơn giản. Cảnh thẻ cũ xuất hiện lại chỉ có trong test jCardSim |
| B. Hai bản applet trong một JCIDE | Diễn được đủ; gấp đôi bộ nhớ, chưa chắc vừa RAM |

**Sửa hồ sơ, đổi ảnh** [Bạn chốt: A]

| Cách | Đánh đổi |
|---|---|
| **A. Trạm chỉ xem và đổi PIN; sửa tại quầy, ghi cả thẻ lẫn server; đổi ảnh cần chữ ký server** | Bản sao luôn mới; kẻ trộm biết PIN không thay được ảnh |
| B. Chủ thẻ tự sửa tại trạm | Tiện hơn, kém an toàn hơn |

## 4. Kiến trúc

```
Trình duyệt: Angular  /tram   /quay   /admin
      │ HTTP 127.0.0.1                │ HTTP
      v                               v
card-bridge (Java)            Backend Spring Boot ──> MySQL 8
      │ APDU                  (giữ khóa ký server)
      ├─ PC/SC ──> JCIDE      (demo)
      └─ jCardSim             (hằng ngày, test)
```

| Phần | Làm gì | Không làm gì |
|---|---|---|
| `applet/` (project JCIDE) | Giữ PIN/PUK, K, hồ sơ, ảnh, ví, counter, phiên; ký biên nhận | Không tính giá tiền |
| `card-bridge/` | Đổi HTTP ↔ APDU; chọn PC/SC hay jCardSim bằng cấu hình | Không lưu PIN, không ghi PIN vào log |
| `backend/` | Nghiệp vụ, ký lệnh, đối soát, nhật ký, phân quyền | **Không bao giờ nhận PIN/PUK** |
| `web/` | Ba nhóm màn hình; mô phỏng kWh; nén ảnh | Không giữ khóa |
| `database/` | Script tạo bảng | |

Một git repo tại `Card_Final`. [Đề xuất] spec-kit và OpenSpec đặt **một lần ở gốc**, vì bảng APDU là hợp đồng chung của applet và `card-bridge` (hướng dẫn mẫu đặt riêng từng project).

Cổng dự kiến: bridge 8090, backend 8080, web 4300 (4200 đang bị chương trình khác dùng). JDK 21, Spring Boot 3, Angular 20; kiểm tra lại phiên bản khi bắt đầu từng phần.

**An toàn của bridge** [Đề xuất]: chỉ nghe `127.0.0.1`; chỉ nhận header `Origin` và `Host` đúng danh sách cho phép, để trang web khác mở trong trình duyệt không điều khiển được thẻ.

## 5. Thẻ

### 5.1 Trạng thái

```
CHUA_PHAT_HANH --ISSUE--> CHO_DOI_PIN --CHANGE_PIN--> HOAT_DONG
HOAT_DONG <--LOCK / UNLOCK (server ký)--> KHOA
mọi trạng thái đã phát hành --REVOKE (server ký)--> CHUA_PHAT_HANH (xóa dữ liệu)
sai PUK 10 lần --> KHOA_HAN
```
PIN bị khóa (sai 5 lần) không phải trạng thái riêng: số lần thử còn 0, chỉ `UNBLOCK_PIN` mở được. `UNLOCK` của admin **không** mở PIN.

**Lệnh nào chạy ở trạng thái nào** (ngoài bảng này trả `6985`)

| Lệnh | CHUA_PHAT_HANH | CHO_DOI_PIN | HOAT_DONG | KHOA | KHOA_HAN |
|---|:-:|:-:|:-:|:-:|:-:|
| GET_STATUS | x | x | x | x | x |
| ISSUE | x | | | | |
| GET_PUBKEY, GET_CHALLENGE, GET_SESSION, GET_LAST_RECEIPT | | x | x | x | x |
| VERIFY_PIN, UNBLOCK_PIN | | x | x | x | |
| CHANGE_PIN, WRITE_PROFILE, PHOTO_BEGIN/WRITE/COMMIT | | x | x | | |
| IMPORT (một lần, khi counter = 0) | | x | | | |
| READ_PROFILE, PHOTO_READ | | | x | | |
| GET_BALANCE | | | x | x | |
| TOPUP, BEGIN_SESSION (khi không có phiên) | | | x | | |
| END_SESSION | | | x | x | |
| LOCK | | | x | | |
| UNLOCK | | | | x | |
| REVOKE (khi không có phiên; riêng KHOA_HAN thì luôn được) | | x | x | x | x |

- `UNBLOCK_PIN` ở `CHO_DOI_PIN` đặt PIN mới nhưng vẫn phải `CHANGE_PIN`.
- `END_SESSION` chạy được ở `KHOA` để phiên đang dở luôn kết thúc được. Thẻ bị đưa vào danh sách đen khi đang sạc: `END_SESSION` trước, `LOCK` sau.

### 5.2 Dữ liệu

| Dữ liệu | Byte | Ghi chú |
|---|---|---|
| Mã thẻ | 8 | Công khai |
| PIN (`OwnerPIN` 5 lần, 6 chữ số), PUK (`OwnerPIN` 10 lần, 12 chữ số) | – | Thẻ kiểm tra chỉ gồm chữ số |
| `saltPIN`, `saltPUK` | 16 + 16 | Ngẫu nhiên lúc phát hành |
| `hopPIN`, `hopPUK` | 16 + 16 | K đã bọc |
| Hồ sơ: họ tên 64, SĐT 16, biển số 16, loại xe 16, cổng sạc 16 | 128 + IV 16 | UTF-8, đệm byte 0, AES-CBC, IV mới mỗi lần ghi |
| Ảnh JPEG | ≤ 10.240 + IV 16 | Kèm độ dài, SHA-256 của ảnh và cờ hợp lệ |
| Số dư, tổng chi tiêu, counter | 4 + 4 + 4 | Không dấu, big-endian |
| Hạng | 1 | 0 Standard, 1 Silver, 2 Gold |
| Phiên sạc: trạng thái, mã phiên, mã trạm, thời điểm | 1+8+4+4 | |
| Mã lệnh nạp gần nhất | 8 | Chống nạp trùng |
| Biên nhận gần nhất + chữ ký | 46 + 128 | |
| Cặp khóa RSA-1024 của thẻ; khóa công khai RSA-1024 của server | – | Khóa riêng không có lệnh nào xuất ra |

Java Card không chắc có `int`, nên số 4 byte dùng hàm cộng/trừ/so sánh tự viết trên mảng byte. Số dư tối đa 50.000.000 đ. [Đề xuất]

### 5.3 Mật mã

- `KPIN = 16 byte đầu SHA-256(PIN ‖ saltPIN)`; `KPUK` tương tự. `hopPIN = AES-ECB(KPIN, K)`, `hopPUK = AES-ECB(KPUK, K)`.
- `VERIFY_PIN` đúng thì mở `hopPIN`, giữ K trong RAM `CLEAR_ON_DESELECT`.
- **Đổi PIN:** bọc lại K, thay `hopPIN`. **Quên PIN:** PUK mở `hopPUK` lấy K, đặt PIN mới. Hồ sơ và ảnh không mã hóa lại.
- **Ảnh:** chia khối 240 byte (bội của 16). Mỗi khối là một chuỗi CBC riêng với `IV khối = AES-ECB(K, 14 byte đầu IV ảnh ‖ số thứ tự khối)`.
- **Chữ ký (thẻ và server):** SHA-256, đệm PKCS#1 v1.5, RSA-1024. Thẻ tự băm và ghép đệm, dùng `ALG_RSA_NOPAD`.
- RSA-1024 được chọn vì lệnh kèm chữ ký 128 byte vừa một APDU. RSA-1024 **yếu so với chuẩn hiện nay**; báo cáo phải nêu. RSA-2048 là phần mở rộng.
- Mọi đối tượng mật mã và mảng RAM tạo **một lần trong constructor**.

**Giới hạn cần nêu khi bảo vệ:** ai trích được bộ nhớ thẻ thật thì dò được PIN 6 số qua `hopPIN`. An toàn dựa vào việc không đọc được bộ nhớ và thẻ khóa sau 5 lần sai.

**Giới hạn về PUK:** PUK không đổi được. Nhân viên quầy có thể nhìn thấy PUK lúc cấp thẻ; ai biết PUK và cầm thẻ thì đặt được PIN mới. Thiết kế tin nhân viên quầy lúc phát hành (thực tế in PUK trong phong bì kín).

### 5.4 Lệnh APDU (CLA `80`)

| INS | Lệnh | Điều kiện | Dữ liệu vào → ra |
|---|---|---|---|
| 01 | GET_STATUS | – | → trạng thái, số lần PIN, số lần PUK, hạng, mã thẻ, cờ phiên, counter, mã lệnh nạp gần nhất |
| 02 | ISSUE | CHUA_PHAT_HANH | mã thẻ 8, modulus server 128, PIN tạm 6, PUK 12 |
| 03 | GET_PUBKEY | đã phát hành | → modulus 128 (số mũ cố định 65537) |
| 10 | VERIFY_PIN | – | PIN 6 |
| 11 | CHANGE_PIN | PIN | PIN cũ 6, PIN mới 6 |
| 12 | UNBLOCK_PIN | – | PUK 12, PIN mới 6 |
| 20 | READ_PROFILE | PIN | → 128 |
| 21 | WRITE_PROFILE | PIN | 128 |
| 22 | PHOTO_BEGIN | PIN; ở HOAT_DONG thêm chữ ký | độ dài 2, SHA-256 của ảnh 32, [chữ ký 128] → xóa cờ hợp lệ, tạo IV |
| 23 | PHOTO_WRITE | PIN | P1P2 = số khối, ghi đúng thứ tự; ≤ 240 byte |
| 24 | PHOTO_COMMIT | PIN | đủ khối và SHA-256 khớp thì đặt cờ hợp lệ |
| 25 | PHOTO_READ | PIN | P1P2 = số khối → ≤ 240 byte |
| 30 | GET_BALANCE | PIN | → số dư 4, tổng chi tiêu 4, hạng 1 |
| 31 | GET_CHALLENGE | – | → R 16 byte |
| 32 | TOPUP | PIN + chữ ký | số tiền 4, mã lệnh 8, thời điểm 4, chữ ký 128 → biên nhận |
| 40 | BEGIN_SESSION | PIN | mã phiên 8, mã trạm 4, thời điểm 4 |
| 41 | END_SESSION | PIN | mã phiên 8, số tiền 4, Wh 4, thời điểm 4 → biên nhận |
| 42 | GET_SESSION | – | → trạng thái, mã phiên, mã trạm, thời điểm |
| 43 | GET_LAST_RECEIPT | – | → biên nhận 46 + chữ ký 128 |
| 50 | LOCK | chữ ký | chữ ký 128 |
| 51 | UNLOCK | chữ ký | chữ ký 128 |
| 52 | REVOKE | chữ ký | chữ ký 128 |
| 53 | IMPORT | PIN + chữ ký | số dư 4, tổng chi tiêu 4, chữ ký 128 |

"PIN" nghĩa là đã `VERIFY_PIN` thành công từ lần chọn applet gần nhất.

| SW | Nghĩa |
|---|---|
| 9000 | Thành công |
| 63Cx | Sai PIN/PUK, còn x lần |
| 6982 | Chưa xác thực PIN, hoặc chữ ký server sai |
| 6983 | PIN hoặc PUK đã bị khóa |
| 6985 | Sai trạng thái (thẻ khóa, đang có phiên, chưa đổi PIN...) |
| 6A80 | Dữ liệu sai |
| 6A84 | Không đủ số dư hoặc vượt số dư tối đa |
| 6700 / 6D00 / 6E00 | Sai độ dài / INS / CLA |

### 5.5 Lệnh cần chữ ký server

1. Host xin `R` bằng `GET_CHALLENGE`.
2. Backend ký: `"EVC1" ‖ INS ‖ mã thẻ ‖ R ‖ tham số lệnh`.
3. Thẻ kiểm tra chữ ký. R **bị hủy sau một lần thử**, dù đúng hay sai, và khi deselect.

Tham số lệnh là dữ liệu vào trừ chữ ký.

**Chống nạp trùng:** mã lệnh nạp phải **lớn hơn** mã lệnh gần nhất trên thẻ. Bằng nhau thì thẻ trả lại biên nhận cũ (nếu vẫn là biên nhận gần nhất), không cộng tiền. Nhỏ hơn thì từ chối. Backend chỉ cho mỗi thẻ một lệnh nạp đang mở.

**Vòng đời lệnh nạp:** `MOI` → `DA_KY` → `HOAN_TAT` (khi có biên nhận), hoặc `HUY`.
- `MOI`: hủy tự do.
- `DA_KY`: ký lại với R mới được, vì mã lệnh không đổi nên thẻ chỉ cộng một lần. Muốn hủy phải có thẻ tại quầy: gọi `GET_CHALLENGE` (làm chữ ký cũ vô hiệu) và `GET_STATUS` cho thấy mã lệnh gần nhất nhỏ hơn lệnh này.
- Thẻ mất khi lệnh `DA_KY`: rút thẻ đã hủy R nên chữ ký cũ không dùng được nữa; admin hủy lệnh khi cấp lại, **sau khi** biên nhận gần nhất (nếu có) đã được đối soát.

`ISSUE` không cần chữ ký vì thẻ chưa có khóa server; nó dựa vào việc phát hành diễn ra tại quầy.

### 5.6 Biên nhận (46 byte)

`phiên bản 1 | loại 1 (01 nạp, 02 sạc) | mã thẻ 8 | counter 4 | mã tham chiếu 8 | mã trạm 4 | số tiền 4 | Wh 4 | số dư sau 4 | tổng chi tiêu 4 | thời điểm 4`

Thẻ không có đồng hồ, thời điểm do host đưa. Chống phát lại bằng counter.

**Thứ tự bắt buộc:** tính giá trị mới trong RAM → ký → một transaction ghi số dư, tổng chi tiêu, hạng, counter, phiên, biên nhận → mới trả dữ liệu ra. Không được trả chữ ký trước khi commit.

`END_SESSION` gọi lại với mã phiên **đã kết thúc gần nhất** thì trả biên nhận cũ, không trừ lần hai.

## 6. Các luồng chính

**Cấp thẻ (quầy):** nhập hồ sơ, chụp/chọn ảnh → bridge sinh PIN tạm và PUK → `ISSUE` → `GET_PUBKEY` gửi backend → ghi hồ sơ, ảnh → màn hình hiện PIN tạm và PUK **một lần để in**. Backend lưu bản sao hồ sơ, ảnh, khóa công khai.

**Nạp tiền:** gửi biên nhận gần nhất của thẻ lên backend → tạo lệnh nạp (tiền mặt, hoặc QR mô phỏng do nhân viên bấm xác nhận) → nhập PIN → `GET_CHALLENGE` → backend ký → `TOPUP` → biên nhận về backend.

**Sạc:** gửi biên nhận gần nhất → backend kiểm tra danh sách đen, trạng thái thẻ, giá; tạo phiên → nhập PIN, hiện ảnh để đối chiếu → `BEGIN_SESSION` → mô phỏng kWh, báo tiến độ cho backend mỗi 5 giây → dừng khi người dùng bấm hoặc **chi phí chạm số dư** → `END_SESSION` → biên nhận về backend.

Chi phí = Wh × giá/kWh ÷ 1000 × (100 − % giảm) ÷ 100, làm tròn xuống đồng. Giá và % giảm **chốt lúc bắt đầu phiên**.

**Mất kết nối / phiên dở:** khi cắm thẻ, trạm gọi `GET_SESSION`. Nếu đang có phiên, nhập PIN rồi `END_SESSION`:
- Trạm còn giữ số đếm của phiên đó: dùng Wh tại trạm.
- Trạm đã mất số đếm: dùng Wh cuối cùng backend nhận được.
- Backend không biết phiên này: kết thúc với 0 Wh, 0 đ, và đánh dấu để admin xem.

Phiên backend đã tạo nhưng thẻ chưa `BEGIN_SESSION`: tự hủy ở lần cắm thẻ kế tiếp, khi `GET_SESSION` không có phiên đó. Mất phản hồi của `END_SESSION` thì đọc `GET_LAST_RECEIPT`. Mô phỏng bằng ngắt kết nối phía phần mềm, **không** Stop simulator.

**Sửa hồ sơ, đổi ảnh (quầy):** có PIN của chủ thẻ. Ghi thẻ trước rồi cập nhật server; server lỗi thì quầy gửi lại từ dữ liệu trên thẻ. Đổi ảnh: backend ký độ dài và SHA-256 của ảnh mới.

**Quên PIN:** `UNBLOCK_PIN` tại quầy. Mất cả PIN và PUK thì cấp thẻ mới.

**Báo mất:** admin đưa thẻ vào danh sách đen, có hiệu lực ngay ở lần nạp/sạc kế tiếp; phiên đang chạy vẫn được kết thúc. Nếu thẻ xuất hiện lại, trạm/quầy thực hiện `LOCK` do server ký (sau `END_SESSION` nếu có phiên dở).

**Cấp lại:** admin xử lý xong mọi biên nhận bị đánh dấu của thẻ cũ → thẻ cũ vào danh sách đen → đóng phiên đang mở trên server, trừ tiền theo Wh cuối → `ISSUE` thẻ mới với **mã thẻ và khóa mới** → `IMPORT` số dư, tổng chi tiêu → ghi hồ sơ, ảnh từ bản sao trên server → đổi PIN. Biên nhận của thẻ cũ đến sau đó chỉ lưu với nhãn `DEN_SAU_CAP_LAI`, không đổi số dư thẻ mới.

Khi demo trên JCIDE: thẻ ảo được `REVOKE` rồi `ISSUE` lại, đóng vai thẻ mới.

**Thu hồi để tái sử dụng:** chuyển hoặc hoàn số dư trên server trước → `REVOKE` xóa K, hồ sơ, ảnh, số dư, khóa → thẻ về `CHUA_PHAT_HANH`.

**Giới hạn:** biên nhận ký khi server mất kết nối, rồi thẻ bị mất trước khi gửi, thì bản sao số dư trên server cao hơn thực tế.

## 7. Hạng thành viên [Bạn chốt theo đề xuất]

| Hạng | Tổng chi tiêu | Giảm |
|---|---|---|
| Standard | dưới 2.000.000 đ | 0% |
| Silver | từ 2.000.000 đ | 5% |
| Gold | từ 5.000.000 đ | 10% |

Thẻ tự nâng hạng trong `END_SESSION`. Ngưỡng là hằng số trong applet. Không hạ hạng.

## 8. Đối soát

Khi nhận biên nhận, backend kiểm tra theo thứ tự:
1. **Trùng khớp từng byte** với biên nhận đã có → trả `DA_NHAN`, không tính lần hai, ghi nhật ký. (Trạm và quầy luôn gửi lại biên nhận gần nhất nên đây là việc bình thường.)
2. **Chữ ký** đúng với khóa công khai của thẻ. Sai → `NGHI_NGO`, không tính vào số dư.
3. **Counter:** lớn hơn counter cuối → nhận; nếu nhảy cóc thì ghi các số bị thiếu. Nhỏ hơn: đúng một số đang thiếu → nhận là biên nhận đến muộn; không thì `NGHI_NGO`, không tính.
4. Phiên/lệnh nạp tồn tại và đúng thẻ, đúng trạm.
5. Sạc: số tiền khớp Wh, giá, % giảm; Wh không nhỏ hơn tiến độ cuối đã báo và không vượt công suất tối đa của trạm × thời gian. Nạp: số tiền khớp lệnh nạp.
6. Số dư sau khớp với số dư server (khi counter liền kề).

**Số dư nào là đúng?** Biên nhận qua bước 2 và 3 nghĩa là tiền trên thẻ **đã** thay đổi, nên server cập nhật counter, số dư, tổng chi tiêu theo biên nhận mới nhất. Sai ở bước 4–6 thì đánh dấu `CAN_XEM`: thẻ vẫn dùng được, nhưng **không được cấp lại** cho tới khi admin xử lý. Biên nhận đến muộn chỉ lấp chỗ thiếu, không ghi đè số dư mới hơn.

**Giới hạn:** chữ ký không chứng minh trạm đã cấp đủ điện. Số Wh do trạm báo; bước 5 chỉ phát hiện khai khống vô lý.

## 9. Backend và MySQL

Database `the_sac_xe_dien` [Đề xuất], tạo bằng Flyway.

| Bảng | Nội dung |
|---|---|
| `nguoi_dung` | Tài khoản, mật khẩu BCrypt, vai trò `ADMIN` / `NHAN_VIEN` / `TRAM` |
| `chu_the` | Họ tên, SĐT, biển số, loại xe, cổng sạc, ảnh |
| `the` | Mã thẻ, chủ thẻ, khóa công khai, trạng thái, số dư, tổng chi tiêu, counter cuối, thẻ thay thế |
| `tram`, `bang_gia` | Trạm, công suất tối đa; giá/kWh theo loại cổng, có ngày hiệu lực |
| `phien_sac` | Mã phiên, thẻ, trạm, giá, % giảm, Wh cuối, trạng thái |
| `lenh_nap` | Mã lệnh tăng dần, thẻ, số tiền, hình thức, trạng thái |
| `bien_nhan` | 46 byte gốc, chữ ký, các trường tách ra, kết quả đối soát |
| `danh_sach_den` | Thẻ, lý do, thời điểm |
| `nhat_ky` | Thao tác, người làm, nội dung, hash dòng trước, hash dòng này |

**Nhật ký chỉ ghi thêm:** trigger chặn `UPDATE`/`DELETE`; mỗi dòng chứa SHA-256 của dòng trước nên sửa lén bị phát hiện; trang admin có nút kiểm tra chuỗi.

**Tài khoản MySQL** [Đề xuất]: `root` chỉ dùng để tạo database và chạy migration. Ứng dụng dùng tài khoản riêng, không có quyền `UPDATE`/`DELETE` trên `nhat_ky`. Mật khẩu đặt trong biến môi trường hoặc file cấu hình local không commit.

**Phân quyền:** đăng nhập JWT. `TRAM` chỉ gọi API phiên sạc; `NHAN_VIEN` cấp thẻ, nạp, cấp lại, sửa hồ sơ/ảnh; `ADMIN` mọi thứ. Backend ký `REVOKE`, `UNLOCK` chỉ cho `ADMIN` (thao tác ở `/quay`, nơi có đầu đọc); ký `LOCK` cho mọi vai trò nhưng **chỉ khi thẻ đang trong danh sách đen**. Ảnh và hồ sơ: `NHAN_VIEN`, `ADMIN`; `TRAM` xem ảnh đọc từ thẻ, không lấy từ server.

**Khóa ký server:** RSA-1024, lưu keystore PKCS12 ngoài git, mật khẩu qua biến môi trường.

## 10. Màn hình

```
/tram   Cắm thẻ → PIN + ảnh → đang sạc (kWh, tiền, còn lại) → biên nhận
        Chủ thẻ: xem hồ sơ, đổi PIN
/quay   Cấp thẻ | Nạp tiền | Sửa hồ sơ, ảnh | Mở khóa PUK | Cấp lại
        (cần ADMIN: Thu hồi | Mở khóa thẻ)
/admin  Thẻ | Người dùng | Trạm | Bảng giá | Danh sách đen | Đối soát | Thống kê | Nhật ký
```
Thống kê: doanh thu, sản lượng điện, số phiên, lọc theo ngày và trạm. Bố cục chi tiết bàn khi tới phần 4.

## 11. Kiểm thử và quy trình

- **Applet:** JUnit + jCardSim, viết test trước. Cuối mỗi nhóm chức năng thử lại trên JCIDE bằng `/send`.
- **Bridge:** test với jCardSim; thử PC/SC khi ngồi tại máy. jCardSim tắt là mất thẻ, nên có script cấp thẻ mẫu và đặt lại dữ liệu test.
- **Cảnh thẻ cũ xuất hiện lại sau cấp lại:** chỉ test bằng jCardSim (hai thẻ).
- **Backend:** JUnit, test đối soát với biên nhận đúng, giả, trùng, nhảy cóc.
- **Quy trình:** bản thiết kế này → spec-kit (constitution một lần; mỗi phần: specify → clarify → plan → tasks) → Superpowers (TDD, review từng task) → OpenSpec (lưu trữ). spec-kit đảm nhận phần lập kế hoạch; không lập kế hoạch lần hai bằng Superpowers.
- **Trước mỗi lần tạo/sửa file, cài đặt, tạo database:** báo trước và chờ đồng ý. [Bạn chốt]

| Phần | Nội dung | Xong khi |
|---|---|---|
| 1 | Applet: 1a khung + phát hành, 1b PIN/PUK, 1c hồ sơ + ảnh, 1d ví + lệnh ký, 1e phiên + biên nhận, 1f khóa/thu hồi/cấp lại | Test qua, thử lại trên JCIDE |
| 2 | `card-bridge` | Gọi đủ lệnh qua HTTP, cả jCardSim và PC/SC |
| 3 | Backend + MySQL | Đối soát phát hiện biên nhận giả, trùng |
| 4 | Angular: quầy → trạm → admin | Chạy hết kịch bản mục 12 |

## 12. Kịch bản demo

1. Cấp thẻ, đổi PIN lần đầu.
2. Nạp tiền mặt và QR; thử tự gửi `TOPUP` không có chữ ký → bị từ chối.
3. Sạc, trừ tiền, biên nhận, đối soát hợp lệ; nâng hạng Silver và được giảm giá.
4. Sai PIN 5 lần → khóa → PUK → hồ sơ và ảnh còn nguyên.
5. Ngắt kết nối giữa phiên → nối lại → hoàn tất, không trừ hai lần.
6. Gửi lại biên nhận cũ → `DA_NHAN`, không tính tiền lần hai. Biên nhận bị sửa → `NGHI_NGO`.
7. Báo mất → trạm từ chối và `LOCK` → `REVOKE`, cấp lại trên cùng thẻ ảo với mã thẻ, khóa mới → đủ số dư, hồ sơ, ảnh.
8. Sửa trực tiếp một dòng nhật ký → nút kiểm tra báo chuỗi bị phá.

Khi demo: bật Enable PC/SC, Run **một lần**, không Stop. Kịch bản 8 cần tài khoản MySQL có quyền tắt trigger.

## 13. Khác với đề gốc

| Đề | Thiết kế | Lý do |
|---|---|---|
| 3.2: đổi PIN thì mã hóa lại toàn bộ | K ngẫu nhiên, chỉ bọc lại K | Transaction 512 byte; PUK không làm mất hồ sơ |
| 3.1: sai quá 5 lần | Khóa ở lần sai thứ 5 | Cách `OwnerPIN` đếm |
| 3.3: nạp cần PIN | PIN + chữ ký server | Chủ thẻ biết PIN của mình |
| 3.2, 6: chủ thẻ sửa hồ sơ, ảnh bằng PIN | Sửa tại quầy; đổi ảnh thêm chữ ký server | Bản sao server luôn mới; chống thay ảnh |
| 4: từ chối mọi counter nhỏ hơn hoặc bằng | Trùng khít thì báo đã nhận; counter nhỏ hơn chỉ nhận nếu lấp đúng số đang thiếu | Gửi lại an toàn khi mất kết nối |
| 2, 7: phần mềm desktop | Giao diện web + `card-bridge` chạy trên máy | Dùng Angular |
| `ke-hoach-the-sac-xe-dien.md`: C#, SQL Server | Spring Boot, Angular, MySQL | Người làm chọn |

## 14. Để người làm tự quyết

Cấu trúc gói Java, tên lớp, dạng JSON của API, bố cục màn hình, thư viện giao diện, tốc độ kWh mô phỏng, dữ liệu mẫu.
