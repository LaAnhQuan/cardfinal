# Thiết kế mốc 3 – bước 1: ví, nạp tiền (chưa ký), phiên sạc, MySQL

- Ngày: 2026-12-08. Trạng thái: **đã duyệt 2026-12-08**.
- Dựa trên: `docs/superpowers/specs/2026-11-29-the-sac-xe-dien-design.md` (gọi tắt **TK tổng**), mục 5–10.
- Ký hiệu: **[Bạn chốt]** = người làm đồ án đã chọn. **[Đề xuất]** = Claude đề xuất, sửa được khi duyệt.
- Thứ tự mốc 3 [Bạn chốt]: **bước 1** ví + phiên sạc + MySQL (file này) → **bước 2** gắn RSA (thẻ ký biên nhận, server ký `TOPUP`, kiểm chữ ký) → **bước 3** AES hồ sơ, ảnh. Thiết kế mốc 2 (`2026-12-07-moc-2-aes-rsa-design.md`) vẫn giữ, dùng lại ở bước 2–3.

## 1. Mục đích

Có trọn vòng tiền trên thẻ: nạp tiền tại quầy, sạc tại trạm, thẻ trừ tiền và xuất biên nhận, server lưu lại và đối chiếu. Đây là nghiệp vụ chính của đề tài; chữ ký và mã hóa gắn vào ở bước sau mà **không đổi định dạng lệnh, biên nhận hay bảng dữ liệu**.

## 2. Mục tiêu / không làm / thất bại nếu

| Mục tiêu | Không làm ở bước 1 | Coi là thất bại nếu |
|---|---|---|
| Thẻ giữ số dư, tổng chi tiêu, hạng, counter, phiên, biên nhận gần nhất | Chữ ký thẻ trên biên nhận, `GET_CHALLENGE`, kiểm chữ ký → bước 2 | Một phiên sạc bị trừ tiền hai lần (kể cả khi gửi lại `END_SESSION`) |
| Lệnh `GET_BALANCE`, `TOPUP`, `BEGIN_SESSION`, `END_SESSION`, `GET_SESSION`, `GET_LAST_RECEIPT` | AES hồ sơ, ảnh → bước 3 | Một lệnh nạp được cộng hai lần |
| Chương trình mới `server\` (Spring Boot + JPA + MySQL) | Đăng nhập JWT, phân quyền, nhật ký chuỗi hash, danh sách đen, admin | Server nhận hoặc lưu PIN/PUK |
| Web: màn hình `/tram`; nút "Nạp tiền" ở `/quay` | `LOCK`/`UNLOCK`/`REVOKE`/`IMPORT`, cấp lại | Thẻ trả biên nhận ra trước khi transaction ghi xong |
| Thẻ phát hành được ghi vào MySQL | Bản sao ảnh trên server | Đổi định dạng biên nhận hoặc lệnh khi sang bước 2 |

**Chấp nhận tạm ở bước 1** (phải ghi rõ trong code và báo cáo): `TOPUP` chỉ cần PIN, nên chủ thẻ tự nạp được tiền. Bước 2 thêm chữ ký server vào chính lệnh này.

## 3. Ràng buộc

- Java Card 2.2.2; chạy trên **cả JCIDE và jCardSim**; code applet không dấu; mọi mảng, đối tượng tạo trong constructor.
- Không có `int` trên thẻ: số 4 byte không dấu, big-endian, cộng/trừ/so sánh bằng hàm tự viết. Số dư tối đa 50.000.000 đ.
- Transaction tối đa 512 byte (đo ở phần 0). Bước 2 sẽ thêm 128 byte chữ ký vào cùng transaction, nên bước 1 phải để dư chỗ.
- Thời điểm: giây Unix 4 byte không dấu. Thẻ không có đồng hồ.
- Phiên bản sẵn có: Spring Boot 3.5.15, Java 17 (như `backend\`), Angular 20, MySQL 8.0 (dịch vụ `MySQL80` đang chạy).
- Thẻ đã phát hành trước bước này phải phát hành lại (dữ liệu thẻ đổi, và thẻ cũ không có trong MySQL).
- Trước mỗi lần tạo/sửa file, cài đặt, tạo database: báo trước và chờ đồng ý. [Bạn chốt]

## 4. Các cách đã cân nhắc

### 4.1 Có tiền để sạc thử khi chưa có chữ ký — **[Bạn chốt] cách 1**

| Cách | Đánh đổi | Chọn |
|---|---|---|
| **1. Làm `TOPUP` ngay, tạm chỉ cần PIN** | Không có code bỏ đi; bước 2 chỉ thêm `GET_CHALLENGE` + chữ ký. Tạm thời chủ thẻ tự nạp được | ✅ |
| 2. Lệnh `NAP_THU` chỉ để test | Viết rồi xóa; demo không có nút nạp | |
| 3. Số dư ban đầu lúc `ISSUE` | Lệch TK tổng, phải sửa `ISSUE` sau | |

### 4.2 MySQL ngay ở bước 1 — **[Bạn chốt] có**

Không MySQL thì nhanh hơn nhưng phải chuyển lại ở bước 2. Đã chọn dựng MySQL ngay, dùng lại cho đối soát.

### 4.3 Cách truy cập MySQL — **[Bạn chốt] JPA / Hibernate**

| Cách | Đánh đổi | Chọn |
|---|---|---|
| **JPA / Hibernate (Spring Data)** | Code ngắn; SQL do Hibernate sinh, cần biết lúc nào nó ghi xuống | ✅ |
| `JdbcTemplate` + SQL tay | SQL thấy rõ, dài hơn | |

Để bù chỗ "SQL bị ẩn" [Đề xuất]: bảng do **Flyway** tạo (file SQL đọc được), Hibernate chỉ `validate`, không tự tạo bảng; bật `spring.jpa.show-sql` khi chạy dev để thấy câu lệnh; mỗi thao tác nghiệp vụ là một hàm `@Transactional` ở lớp dịch vụ.

### 4.4 Nghiệp vụ + MySQL đặt ở đâu — **[Bạn chốt] tách 2 chương trình**

| Cách | Đánh đổi | Chọn |
|---|---|---|
| **Tách: `backend\` (8090) là cầu nối thẻ; `server\` (8080) mới giữ MySQL** | Đúng TK tổng và nguyên tắc I ("PIN chỉ đi web → bridge → thẻ"); bước 2 khóa ký server nằm ở nơi không thấy PIN. Thêm một project | ✅ |
| Gộp vào `backend\` | Nhanh hơn; một chương trình vừa cầm PIN vừa giữ dữ liệu | |

Trong file này **"bridge"** là thư mục `backend\` hiện có (cổng 8090) — tên thư mục giữ nguyên để không phá mốc 1. **"server"** là thư mục mới `server\` (cổng 8080).

## 5. Kiến trúc

```
                 ┌── HTTP (PIN, lệnh thẻ) ──→ bridge  backend\  127.0.0.1:8090 ──APDU──→ thẻ
web :4300 ───────┤
                 └── HTTP (giá, phiên, biên nhận; KHÔNG PIN) ──→ server  server\  127.0.0.1:8080 ──JPA──→ MySQL the_sac_xe_dien
```

- **Web điều phối:** lấy dữ liệu từ server (mã phiên, số tiền phải trừ, mã lệnh nạp), đưa cho bridge để ghi xuống thẻ, rồi đưa biên nhận thẻ trả về cho server. Bridge và server **không gọi nhau**.
- **Ai tính tiền:** chỉ server. Thẻ không tính giá (TK tổng mục 4); bridge không tính gì.
- **Ai điền thời điểm:** bridge, bằng đồng hồ máy, lúc gửi lệnh có thời điểm. [Đề xuất] Vì bridge và server chạy cùng máy nên giờ khớp nhau.
- Server chỉ nghe `127.0.0.1`, CORS cho `http://localhost:4300` (giống `CauHinhCors` của bridge).

## 6. Thẻ (applet)

### 6.1 Dữ liệu mới (bộ nhớ lâu dài)

| Trường | Byte | Ghi chú |
|---|---|---|
| Số dư | 4 | đ, không dấu |
| Tổng chi tiêu | 4 | đ, chỉ tăng |
| Hạng | 1 | 0 Standard, 1 Silver, 2 Gold |
| Counter | 4 | tăng 1 mỗi biên nhận |
| Mã lệnh nạp gần nhất | 8 | so sánh không dấu |
| Phiên: cờ 1, mã phiên 8, mã trạm 4, thời điểm bắt đầu 4 | 17 | cờ 0 = không có phiên |
| Mã phiên đã kết thúc gần nhất | 8 | để `END_SESSION` gửi lại không trừ lần hai |
| Biên nhận gần nhất | 46 | xem 6.3 |
| Chữ ký biên nhận | 128 | **bước 1 luôn là 0**; bước 2 điền |

Thêm vùng RAM tạm (`CLEAR_ON_DESELECT`, tạo trong constructor) để dựng biên nhận mới và tính số trước khi ghi. [Đề xuất] Tách phần ví/phiên ra lớp mới (ví dụ `Vi.java`) cho `TheSacApplet` không phình; tên lớp do người làm quyết.

### 6.2 Lệnh mới

Mã INS và dữ liệu đúng bảng TK tổng mục 5.4. Điều kiện trạng thái đúng bảng TK tổng mục 5.1. "PIN" = đã `VERIFY_PIN` đúng từ lần chọn applet gần nhất. Kiểm tra theo **đúng thứ tự trong bảng**; chưa ghi gì cho tới khi qua hết.

**`30` GET_BALANCE** — PIN; `HOAT_DONG`, `KHOA`. Không dữ liệu vào → `số dư 4 | tổng chi tiêu 4 | hạng 1` (9 byte).

**`32` TOPUP** (bước 1, chưa chữ ký) — dữ liệu 16 byte: `số tiền 4 | mã lệnh 8 | thời điểm 4` → 174 byte (biên nhận 46 + chữ ký 128).

| Thứ tự | Kiểm tra | Lỗi |
|---|---|---|
| 1 | Trạng thái `HOAT_DONG` và không có phiên | `6985` |
| 2 | Đã xác thực PIN | `6982` |
| 3 | Lc = 16 | `6700` |
| 4 | Mã lệnh **bằng** mã lệnh gần nhất: nếu biên nhận gần nhất là loại `01` với mã tham chiếu = mã lệnh → trả lại nó, **không cộng** (gửi lại an toàn); nếu biên nhận gần nhất đã là cái khác → `6A88`, không cộng | – / `6A88` |
| 5 | Mã lệnh nhỏ hơn mã lệnh gần nhất, hoặc số tiền = 0 | `6A80` |
| 6 | Số dư + số tiền > 50.000.000 | `6A84` |

Ghi: số dư += số tiền; counter += 1; mã lệnh gần nhất = mã lệnh; biên nhận loại `01`. Bước 2 chỉ thêm 128 byte chữ ký server vào cuối dữ liệu vào (Lc 144) và một bước kiểm chữ ký sau bước 3.

**`40` BEGIN_SESSION** — dữ liệu 16 byte: `mã phiên 8 | mã trạm 4 | thời điểm 4`. Không trả dữ liệu.

| Thứ tự | Kiểm tra | Lỗi |
|---|---|---|
| 1 | Trạng thái `HOAT_DONG` và không có phiên | `6985` |
| 2 | Đã xác thực PIN | `6982` |
| 3 | Lc = 16 | `6700` |
| 4 | Mã phiên khác 0 và khác mã phiên đã kết thúc gần nhất | `6A80` |
| 5 | Số dư > 0 | `6A84` |

Ghi trong một transaction: cờ phiên = 1, mã phiên, mã trạm, thời điểm. Không đổi tiền, không đổi counter, không tạo biên nhận.

**`41` END_SESSION** — dữ liệu 20 byte: `mã phiên 8 | số tiền 4 | Wh 4 | thời điểm 4` → 174 byte.

| Thứ tự | Kiểm tra | Lỗi |
|---|---|---|
| 1 | Trạng thái `HOAT_DONG` hoặc `KHOA` | `6985` |
| 2 | Đã xác thực PIN | `6982` |
| 3 | Lc = 20 | `6700` |
| 4 | Không có phiên **và** mã phiên = mã phiên đã kết thúc gần nhất: nếu biên nhận gần nhất là loại `02` với mã tham chiếu = mã phiên → trả lại nó, **không trừ**; nếu biên nhận gần nhất đã là cái khác → `6A88`, không trừ | – / `6A88` |
| 5 | Không có phiên (mã phiên khác) | `6985` |
| 6 | Mã phiên khác phiên đang mở | `6A80` |

Tính trong RAM: tiền trừ = **min(số tiền, số dư)**. Đây chỉ là **lưới an toàn cuối**: web và server đã chặn trước để số tiền không bao giờ vượt số dư (9.3). Thẻ không từ chối vì từ chối thì phiên kẹt mãi; nếu xảy ra, server thấy số tiền trên biên nhận nhỏ hơn số đã tính và đánh dấu `CAN_XEM`. [Bạn chốt: phải chặn trước, có cảnh báo nạp tiền] Số dư −= tiền trừ; tổng chi tiêu += tiền trừ; nâng hạng theo TK tổng mục 7 (≥ 2.000.000 Silver, ≥ 5.000.000 Gold, không hạ); counter += 1. Biên nhận loại `02`: mã tham chiếu = mã phiên, mã trạm lấy từ phiên **trên thẻ**, số tiền = tiền trừ.

**`42` GET_SESSION** — không PIN; mọi trạng thái trừ `CHUA_PHAT_HANH` → `cờ 1 | mã phiên 8 | mã trạm 4 | thời điểm 4` (17 byte).

**`43` GET_LAST_RECEIPT** — không PIN; mọi trạng thái trừ `CHUA_PHAT_HANH` → 174 byte. Chưa có biên nhận nào thì toàn 0.

**`01` GET_STATUS** — điền nốt các ô đang để 0: hạng (byte 3), cờ phiên (12), counter (13–16), mã lệnh nạp gần nhất (17–24). Định dạng 25 byte không đổi.

**Vì sao `6A88` an toàn** [Đề xuất]: thẻ chỉ giữ một biên nhận. Biên nhận cũ đã bị thay chỉ khi có lệnh tiền mới sau đó, mà trước mỗi lệnh tiền web luôn gửi biên nhận gần nhất lên server (9.1, 9.2), nên server đã có biên nhận cũ. `6A88` nghĩa là "lệnh này đã làm rồi, biên nhận đã nằm trên server" — web đọc lại từ server, không gửi lại lệnh.

Mã lỗi ở bridge (`LoiThe`) [Đề xuất]: `6A84` hiện đang nghĩa "Ảnh quá lớn", nên câu báo đổi theo lệnh: lệnh ví/phiên → "Không đủ số dư hoặc vượt số dư tối đa". Thêm `6A88` → "Lệnh này đã thực hiện trước đó; xem biên nhận trên server".

### 6.3 Biên nhận 46 byte (TK tổng mục 5.6, giữ nguyên)

`phiên bản 1 (=01) | loại 1 (01 nạp, 02 sạc) | mã thẻ 8 | counter 4 | mã tham chiếu 8 | mã trạm 4 | số tiền 4 | Wh 4 | số dư sau 4 | tổng chi tiêu 4 | thời điểm 4`

Nạp: mã tham chiếu = mã lệnh nạp, mã trạm = 0, Wh = 0. Sạc: mã tham chiếu = mã phiên.

### 6.4 Thứ tự ghi (bắt buộc)

Kiểm tra hết → tính giá trị mới và dựng biên nhận trong RAM → **một** transaction ghi số dư, tổng chi tiêu, hạng, counter, mã lệnh/phiên, cờ phiên, biên nhận → commit → mới chép biên nhận ra bộ đệm APDU và gửi. Bước 2 chèn "ký" ngay trước transaction.

Ước lượng dữ liệu ghi trong transaction: `END_SESSION` ≈ 4+4+1+4+1+8+46 = 68 byte, bước 2 thêm 128 → ≈ 196 byte, dưới 512. **Đo lại trên JCIDE** (có phần chi phí của transaction không tính trong số này).

## 7. Bridge (`backend\`, 8090) — thêm API

Mỗi API gọi một lệnh, đổi byte ⇄ JSON, đổi SW thành câu tiếng Việt như mốc 1. Không tính tiền, không lưu gì.

| API | Lệnh | Vào → ra |
|---|---|---|
| `GET /api/trang-thai` (đã có) | GET_STATUS | thêm `hang`, `coPhien`, `counter` |
| `GET /api/vi` | GET_BALANCE | → `soDu, tongChi, hang` |
| `POST /api/nap` | TOPUP | `soTien, maLenh` → `bienNhan` (hex 174 byte) + các trường đã tách |
| `POST /api/phien/bat-dau` | BEGIN_SESSION | `maPhien, maTram` |
| `POST /api/phien/ket-thuc` | END_SESSION | `maPhien, soTien, wh` → `bienNhan` + các trường |
| `GET /api/phien` | GET_SESSION | → `coPhien, maPhien, maTram, thoiDiem` |
| `GET /api/bien-nhan` | GET_LAST_RECEIPT | → `bienNhan` hex hoặc `null` nếu toàn 0 |

Mã phiên, mã lệnh 8 byte đi trong JSON dạng **chuỗi số thập phân** [Đề xuất] (tránh mất chính xác số 64 bit trong JavaScript). Bridge điền thời điểm.

## 8. Server (`server\`, 8080) — mới

### 8.1 Project

Spring Boot 3.5.15, Java 17, Maven, gói `thesac.server`. Phụ thuộc: web, data-jpa, validation, flyway (+ flyway-mysql), mysql-connector-j, test. `spring.jpa.hibernate.ddl-auto=validate`. Có `chay.ps1` như bridge.

### 8.2 MySQL [Đề xuất]

- Database `the_sac_xe_dien`, `utf8mb4`. Tài khoản ứng dụng `thesac_app` chỉ có quyền trên database này. Script `database\tao-database.sql` chạy **một lần bằng tay** bằng `root` (tạo database, tài khoản, và database test `the_sac_xe_dien_test`).
- Mật khẩu `thesac_app` qua biến môi trường `THESAC_DB_PASSWORD`, không commit.
- Bảng do Flyway tạo: `server\src\main\resources\db\migration\V1__...sql`; dữ liệu mẫu (1 trạm, bảng giá) ở `V2__...sql`.

### 8.3 Bảng (bước 1)

| Bảng | Cột chính | Ghi chú |
|---|---|---|
| `chu_the` | id, ho_ten, so_dien_thoai, bien_so, loai_xe, cong_sac | Bản sao hồ sơ; chưa có ảnh |
| `the` | **ma_the** CHAR(8), chu_the_id, khoa_cong_khai VARBINARY(128), trang_thai, so_du, tong_chi, hang, counter_cuoi, tao_luc | Số dư, tổng chi, hạng, counter theo biên nhận mới nhất đã nhận |
| `tram` | **ma_tram** INT, ten, loai_cong, cong_suat_toi_da_w | |
| `bang_gia` | id, loai_cong, gia_kwh, hieu_luc_tu | Giá đ/kWh; lấy dòng có `hieu_luc_tu` mới nhất ≤ lúc tạo phiên |
| `phien_sac` | **ma_phien** BIGINT, ma_the, ma_tram, gia_kwh, phan_tram_giam, wh_cuoi, so_tien, trang_thai, tao_luc, ket_thuc_luc | Giá và % giảm **chốt lúc tạo** |
| `lenh_nap` | **ma_lenh** BIGINT AUTO_INCREMENT, ma_the, so_tien, hinh_thuc (`TIEN_MAT`, `QR`), trang_thai, tao_luc | Mã lệnh tăng dần toàn hệ thống ⇒ tăng dần trên từng thẻ |
| `bien_nhan` | id, ma_the, counter, loai, ma_tham_chieu, ma_tram, so_tien, wh, so_du_sau, tong_chi_sau, thoi_diem, du_lieu_goc VARBINARY(46), chu_ky VARBINARY(128) NULL, ket_qua, ghi_chu, nhan_luc | UNIQUE(ma_the, counter). `chu_ky` NULL ở bước 1 |

Trạng thái phiên: `TAO` (server đã tạo, thẻ chưa bắt đầu) → `DANG_SAC` (đã có báo tiến độ hoặc web báo đã `BEGIN_SESSION`) → `CHO_BIEN_NHAN` (server đã tính số tiền cuối) → `KET_THUC` (đã nhận biên nhận); hoặc `HUY`. Trạng thái lệnh nạp: `TAO` → `DA_NAP` hoặc `HUY`.

Mã phiên [Đề xuất]: server sinh số ngẫu nhiên 63 bit (khác 0), không tăng dần, để không đoán được.

### 8.4 API

| API | Làm gì |
|---|---|
| `POST /api/the` | Đăng ký thẻ vừa phát hành: `maThe`, `khoaCongKhai` (base64), hồ sơ. Mã thẻ đã có → `409` |
| `GET /api/the/{maThe}` | Số dư, tổng chi, hạng, counter theo server |
| `GET /api/tram/{maTram}` | Tên, loại cổng, công suất, giá hiện tại |
| `POST /api/lenh-nap` | `maThe, soTien, hinhThuc` → `maLenh`. Kiểm: thẻ có, số dư server + số tiền ≤ 50.000.000. Lệnh `TAO` cũ hơn của cùng thẻ tự chuyển `HUY` [Đề xuất] |
| `POST /api/lenh-nap/{maLenh}/huy` | Hủy lệnh `TAO` (khách đổi ý trước khi cắm thẻ) |
| `POST /api/phien` | `maThe, maTram` → `maPhien, giaKwh, phanTramGiam, soDu`. Từ chối nếu thẻ lạ, số dư server **< 50.000 đ** (cấu hình `thesac.so-du-toi-thieu`, 9.3), hoặc thẻ còn phiên `DANG_SAC`/`CHO_BIEN_NHAN` |
| `POST /api/phien/{maPhien}/bat-dau` | Web báo thẻ đã `BEGIN_SESSION` xong: `TAO` → `DANG_SAC` |
| `GET /api/phien/{maPhien}` | Trạng thái, `wh_cuoi`, giá, % giảm — dùng khi xử lý phiên dở |
| `POST /api/phien/{maPhien}/tien-do` | `wh` → `soTien` hiện tại. Chỉ ở `DANG_SAC`. Lưu `wh_cuoi`; từ chối `wh` nhỏ hơn lần trước |
| `POST /api/phien/{maPhien}/ket-thuc` | `wh` → `soTien` cuối (đã giới hạn ≤ số dư server). Được ở `TAO`, `DANG_SAC`; gọi lại ở `CHO_BIEN_NHAN` trả lại đúng số cũ. Chuyển `CHO_BIEN_NHAN` |
| `POST /api/phien/{maPhien}/huy` | Hủy phiên `TAO` (thẻ chưa bắt đầu) |

**Trước khi gọi `/huy`** [Đề xuất]: nếu lời gọi bridge trước đó không rõ kết quả (mất phản hồi), web đọc `GET_STATUS`/`GET_SESSION` trước — thẻ đã nhận mã lệnh/mã phiên đó thì **không** hủy mà đi tiếp.
| `POST /api/bien-nhan` | `bienNhan` hex (46 hoặc 174 byte) → `ketQua` |

Chi phí = Wh × giá/kWh ÷ 1000 × (100 − % giảm) ÷ 100, làm tròn xuống đồng (TK tổng mục 6). % giảm theo **hạng trên server** (tính từ tổng chi của biên nhận mới nhất), không tin hạng do web gửi.

### 8.5 Nhận biên nhận (đối soát bước 1)

Theo thứ tự, trong một transaction:

1. Tách 46 byte đầu. Phiên bản ≠ 1, loại lạ, mã thẻ không có → `400`.
2. Đã có dòng cùng (mã thẻ, counter): **trùng từng byte** → `DA_NHAN`, không đổi gì; khác → lưu ghi chú, trả `CAN_XEM`, không tính.
3. Lưu biên nhận. Kiểm: phiên/lệnh nạp tồn tại, đúng thẻ (sạc: đúng trạm); số tiền khớp (nạp: bằng lệnh; sạc: bằng `so_tien` server đã tính). Sai → `ket_qua = CAN_XEM`, ghi lý do. Phiên/lệnh đang ở `HUY` → vẫn tính (tiền trên thẻ đã đổi) nhưng `CAN_XEM`, ghi "đến sau khi đã hủy" [Đề xuất]: với nạp tiền, nghĩa là thẻ đã được cộng mà quầy tưởng đã hủy — nhân viên phải thu tiền hoặc xử lý.
4. Counter > `counter_cuoi`: cập nhật số dư, tổng chi, hạng, counter của `the` theo biên nhận (biên nhận qua được bước 1–2 nghĩa là tiền trên thẻ **đã** đổi). Nhảy cóc thì ghi chú các counter thiếu. Counter nhỏ hơn: chỉ lưu, không ghi đè số dư mới hơn.
5. Phiên → `KET_THUC`; lệnh nạp → `DA_NAP`. Kết quả `HOP_LE` nếu không có gì sai.

Bước 2 chèn "kiểm chữ ký → sai thì `NGHI_NGO`" giữa bước 1 và 2.

## 9. Web

### 9.1 `/quay` (sửa)

- **Phát hành thẻ:** sau `ISSUE` + ghi hồ sơ thành công, web gọi bridge `GET /api/khoa-cong-khai` rồi server `POST /api/the`. Server lỗi thì hiện nút "Gửi lại lên server" (thẻ đã phát hành rồi, không `ISSUE` lại).
- **Nạp tiền** (mục mới): nhập số tiền, chọn hình thức (Tiền mặt / QR mô phỏng — QR chỉ là nút "Nhân viên xác nhận đã nhận tiền") → gửi biên nhận gần nhất của thẻ lên server → server tạo lệnh → khách nhập PIN → bridge `VERIFY_PIN` → bridge `/nap` → gửi biên nhận lên server → hiện số dư mới và kết quả đối soát.

### 9.2 `/tram` (mới)

Mã trạm cố định từ cấu hình web (trạm mẫu số 1).

```
[1 Cắm thẻ]  đọc trạng thái + GET_SESSION + gửi biên nhận gần nhất lên server
     │  có phiên dở? ──yes──→ [Phiên dở] nhập PIN → kết thúc (9.4)
     ▼
[2 PIN]      nhập PIN → hiện ảnh trên thẻ để đối chiếu, số dư, hạng
             số dư < 50.000 đ? → dừng ở đây: "vui lòng nạp tiền tại quầy"
     ▼
[3 Bắt đầu]  server tạo phiên → bridge BEGIN_SESSION
     ▼
[4 Đang sạc] Wh tăng mô phỏng; mỗi 5 giây báo tiến độ; hiện kWh, tiền, số dư còn lại
             dừng khi bấm "Dừng" hoặc tiền chạm số dư
     ▼
[5 Kết thúc] server ket-thuc → bridge END_SESSION → biên nhận lên server → hiện biên nhận
```

Chủ thẻ ở trạm cũng xem được hồ sơ và đổi PIN (dùng lại phần mốc 1). Tốc độ mô phỏng kWh do người làm chọn.

### 9.3 Không để tiền sạc vượt số dư [Bạn chốt]

| Lớp | Ở đâu | Làm gì |
|---|---|---|
| 1. Trước khi sạc | web `/tram`, bước 2 **và** server `POST /api/phien` | Số dư < **50.000 đ** → **không cho bắt đầu**, báo "Số dư dưới 50.000 đ, vui lòng nạp tiền tại quầy". Server cũng từ chối, nên gọi thẳng API không lách được |
| 2. Trong khi sạc | web `/tram`, bước 4 | Còn lại < **20.000 đ** → cảnh báo vàng "Sắp hết tiền". Trước mỗi lần tăng Wh, nếu chi phí mới sẽ vượt số dư thì dừng ở Wh lớn nhất còn đủ tiền, báo "Đã dừng vì hết số dư" |
| 3. Kết thúc | server `/ket-thuc` | Số tiền cuối giới hạn ≤ số dư server biết |
| 4. Lưới an toàn | thẻ `END_SESSION` | Trừ tối đa bằng số dư (6.2); chỉ chạm tới khi có lỗi/can thiệp → `CAN_XEM` |

Mốc tối thiểu 50.000 đ [Bạn chốt] đặt trong cấu hình server; web lấy từ server (`GET /api/tram/{maTram}` trả kèm). Mốc cảnh báo 20.000 đ [Đề xuất] đặt trong cấu hình web. Thẻ vẫn chỉ kiểm số dư > 0 ở `BEGIN_SESSION` (mức tối thiểu là chính sách kinh doanh, để ở server).

### 9.4 Phiên dở (TK tổng mục 6)

Cắm thẻ thấy cờ phiên = 1 → nhập PIN → `END_SESSION` với:
- web còn giữ số Wh của phiên đó (chưa tải lại trang): dùng số đó;
- không còn: dùng `wh_cuoi` server nhận được;
- server không biết mã phiên: kết thúc với 0 Wh, 0 đ, biên nhận vào `CAN_XEM`.

Phiên server ở `TAO` mà thẻ không có phiên đó → web gọi `/huy`. Mất phản hồi `END_SESSION` → đọc `GET_LAST_RECEIPT` rồi gửi server. Thử bằng ngắt kết nối phía phần mềm, không Stop simulator.

## 10. Kiểm thử

- **Applet** (`applet-test`, JUnit + jCardSim, viết test trước): từng dòng kiểm tra trong các bảng ở 6.2 (đúng mã lỗi, đúng thứ tự); nạp rồi đọc số dư; gửi lại cùng mã lệnh không cộng lần hai; `END_SESSION` gửi lại không trừ lần hai; số tiền lớn hơn số dư → trừ đúng bằng số dư; nâng hạng ở đúng ngưỡng; counter tăng đúng; biên nhận đúng từng byte; `GET_STATUS` điền đủ ô; deselect giữa chừng không làm hỏng dữ liệu. Cuối cùng thử lại trên JCIDE bằng `/send`, đo transaction.
- **Bridge** (JUnit + jCardSim như `DichVuTheTest`): từng API mới, đổi lỗi `6A84`.
- **Server** (JUnit + Spring Boot test trên database `the_sac_xe_dien_test` của MySQL local): tính tiền, giới hạn số dư, chốt giá lúc tạo phiên, các nhánh đối soát 8.5 (đúng, trùng byte, cùng counter khác byte, sai số tiền, nhảy cóc, đến muộn).
- **Web:** kiểm thử tay theo kịch bản 11.

## 11. Xong bước 1 khi

1. Cấp thẻ → thẻ có trong MySQL.
2. Nạp 500.000 đ tại quầy → số dư thẻ và server đều 500.000, biên nhận `HOP_LE`.
3. Sạc tại `/tram` đến khi bấm dừng → thẻ trừ đúng, biên nhận `HOP_LE`.
4. Sạc đến khi chạm số dư → phiên tự dừng, số dư không âm. Số dư < 50.000 đ → `/tram` không cho bắt đầu, server cũng từ chối.
5. Sạc cho tổng chi tiêu vượt 2.000.000 đ → hạng Silver, phiên sau giảm 5%. Hạng tính theo **chi tiêu khi sạc**, nạp tiền không tính (TK tổng mục 7). Để demo nhanh, web `/tram` có ô chọn tốc độ mô phỏng (ví dụ ×1, ×100) [Đề xuất].
6. Ngắt giữa phiên → cắm lại → hoàn tất, không trừ hai lần.
7. Gửi lại biên nhận cũ → `DA_NHAN`.
8. Mọi test applet, bridge, server qua; lệnh mới chạy được trên JCIDE.

## 12. Ghi chú cho bước 2

Bridge hiện **sinh khóa server ngẫu nhiên mỗi lần khởi động** (`CauHinhThe.taoModulusServer`) và ghi vào thẻ lúc `ISSUE`. Bước 1 chưa dùng khóa này nên không sao. Bước 2 phải đổi sang khóa thật của server (keystore ở `server\`); thẻ cấp ở bước 1 khi đó phải cấp lại.

## 13. Để người làm tự quyết

Tên lớp, gói con, dạng JSON chi tiết, bố cục màn hình, tốc độ mô phỏng kWh, dữ liệu mẫu (tên trạm, giá), cách tổ chức component Angular.
