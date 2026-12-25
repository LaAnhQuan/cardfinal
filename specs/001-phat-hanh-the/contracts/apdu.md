# Hợp đồng APDU: phần 1a

> **Cập nhật 25/12/2026 (7b):** mã thẻ đổi từ `EV` + 6 số sang **12 chữ số** `TTT NN SSSSSS K` (mã tỉnh theo CCCD
> 3 số, năm cấp 2 số, số thứ tự 6 số, số kiểm Luhn 1 số; server cấp). Kéo theo ISSUE 140 byte, GET_STATUS 29 byte,
> biên nhận 50 byte (phiên bản 2). Thêm GET_REVOKE_NONCE (`52`) và REVOKE (`53`), xem 002/apdu.md mục "Thu hồi".

AID applet: `F0 45 56 43 41 52 44 01`. CLA `80`. P1, P2 không dùng.

## GET_STATUS (`01`)

Lệnh: `80 01 00 00 1D` (29 byte, từ 25/12). Không cần PIN, mọi trạng thái.

| Vị trí | Byte | Nội dung | Thẻ trắng | Ngay sau ISSUE |
|---|---|---|---|---|
| 0 | 1 | Trạng thái | `00` | `01` |
| 1 | 1 | Số lần PIN còn lại | `00` | `05` |
| 2 | 1 | Giữ chỗ, luôn `00` (trước là số lần PUK; đã bỏ PUK sau họp 16/12) | `00` | `00` |
| 3 | 1 | Hạng | `00` | `00` |
| 4 | 12 | Mã thẻ (12 chữ số ASCII) | 0 | mã đã cấp |
| 16 | 1 | Cờ phiên | `00` | `00` |
| 17 | 4 | Counter | 0 | 0 |
| 21 | 8 | Mã lệnh nạp gần nhất | 0 | 0 |

## ISSUE (`02`)

Lệnh: `80 02 00 00 8C` + 140 byte. Không trả dữ liệu. **Sau họp 16/12:** host không gửi PIN; thẻ tự đặt
**PIN mặc định `111111`** và vào trạng thái `CHO_DOI_PIN` (bắt buộc đổi PIN ở lần dùng đầu). **Không có PUK.**

| Vị trí | Byte | Nội dung |
|---|---|---|
| 0 | 12 | Mã thẻ |
| 12 | 128 | Khóa công khai server (modulus; số mũ cố định 65537) |

| Thứ tự | Kiểm tra | Lỗi |
|---|---|---|
| 1 | Trạng thái là CHUA_PHAT_HANH | `6985` |
| 2 | Lc = 140 | `6700` |
| 3 | Mã thẻ 12 chữ số, số cuối đúng Luhn | `6A80` |

Thứ tự ghi: mã thẻ → khóa server → PIN `111111` → salt, K, hộp khóa (K bọc bằng khóa từ PIN) → cặp khóa RSA →
**trạng thái**.

## PIN sau họp 16/12

- `VERIFY_PIN (10)`: PIN 6 số; sai trả `63Cx` (còn x lần); hết 5 lần trả `6983`.
- `CHANGE_PIN (11)`: PIN cũ 6 | PIN mới 6, cần đã VERIFY. PIN mới phải là 6 chữ số, **khác PIN cũ và khác
  `111111`**, sai → `6A80`. Lần đầu đổi: `CHO_DOI_PIN` → `HOAT_DONG`. Đổi PIN chỉ bọc lại K bằng khóa từ PIN
  mới (salt mới, ghi trong một giao dịch); dữ liệu không phải mã hóa lại.
- `UNBLOCK_PIN (12)` **đã bỏ** → `6D00`. PIN bị khóa thì chủ thẻ ra quầy, admin khôi phục (thiết kế ở đợt 2).

## Quên PIN: admin khôi phục master key (đợt 2)

Lúc `ISSUE`, thẻ tạo **bản dự phòng** `RSA-PKCS1(khóa công khai server, K)` (128 byte). Bản này lưu **trên thẻ**, không lưu ở CSDL.

| Lệnh | Vào | Ra | Ghi chú |
|---|---|---|---|
| `GET_RECOVERY 50` | – (Le `90`) | nonce 16 \| bản dự phòng 128 | Không cần PIN, chạy cả khi PIN đã khóa. Mỗi lần gọi sinh nonce mới, giữ trong RAM |
| `RESTORE_KEY 51`, P1=`01` | K mã bằng khóa công khai **của thẻ** (128) | – | Cần đã gọi `50`, không thì `6985` |
| `RESTORE_KEY 51`, P1=`02` | chữ ký server (128) | – | Cần đã gửi P1=`01`, không thì `6985` |

- Chữ ký server ký trên `"EVR1" | mã thẻ 8 | nonce 16 | gói P1=01 128`, chuẩn SHA256withRSA, kiểm bằng khóa server nạp lúc ISSUE.
- **Chữ ký đúng:** thẻ giải ra K, rồi trong **một giao dịch**: bọc lại K bằng PIN `111111` với salt mới, mở khóa PIN (về 5 lần), chuyển trạng thái sang `CHO_DOI_PIN`. Dữ liệu không đổi.
- **Chữ ký sai hoặc giải không ra 16 byte:** trả `6982`. Nonce bị hủy, phải gọi lại `50`.
- P1 khác `01`/`02` trả `6A86`. Lc khác 128 trả `6700`. Rút thẻ giữa chừng thì nonce mất, phải làm lại từ `50`.

## GET_PUBKEY (`03`)

Lệnh: `80 03 00 00 80`. Trả modulus 128 byte. Thẻ trắng: `6985`.

## AUTHENTICATE (`04`) — mốc 2

Lệnh: `80 04 00 00 10` + R (16 byte ngẫu nhiên) + `80`. Trả chữ ký 128 byte.
Thông điệp ký `M = "EVA1" | mã thẻ 8 | R 16` (28 byte), chuẩn `SHA256withRSA` (PKCS#1 v1.5) bằng khóa riêng
của thẻ; kiểm bằng khóa công khai từ `GET_PUBKEY` (số mũ 65537). **Không cần PIN**, mọi trạng thái đã phát
hành. Thẻ trắng: `6985`; Lc ≠ 16: `6700`.
(Thiết kế mốc 2 ghi INS `30`; đổi sang `04` vì `30` là `GET_BALANCE` của mốc 3.)

## Mốc 2: hồ sơ và ảnh lưu dạng mã AES

- Hồ sơ: lưu `IV 16 | AES-CBC(K, hồ sơ 128)`, IV mới mỗi lần ghi; lệnh `20`/`21` không đổi.
- Ảnh (`22`/`23`): vị trí P1P2 phải là **bội của 240**, sai → `6B00`; mỗi gói ghi tối đa 240 byte, quá →
  `6700`. Mỗi khối 240 byte là một chuỗi CBC riêng, `IV_i = AES-ECB(K, 14 byte đầu ivAnh | i)`.
  Đọc trả `min(240, độ dài ảnh − vị trí, Le)` byte rõ.

## Lỗi chung

| SW | Khi nào |
|---|---|
| `6E00` | CLA khác `80` |
| `6D00` | INS không có |
| `6Cxx` | Le sai (T=0): gửi lại với Le = xx |
