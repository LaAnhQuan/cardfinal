# Hợp đồng APDU: phần 1a

AID applet: `F0 45 56 43 41 52 44 01`. CLA `80`. P1, P2 không dùng.

## GET_STATUS (`01`)

Lệnh: `80 01 00 00 19`. Không cần PIN, mọi trạng thái.

| Vị trí | Byte | Nội dung | Thẻ trắng | Ngay sau ISSUE |
|---|---|---|---|---|
| 0 | 1 | Trạng thái | `00` | `01` |
| 1 | 1 | Số lần PIN còn lại | `00` | `05` |
| 2 | 1 | Số lần PUK còn lại | `00` | `0A` |
| 3 | 1 | Hạng | `00` | `00` |
| 4 | 8 | Mã thẻ | 0 | mã đã cấp |
| 12 | 1 | Cờ phiên | `00` | `00` |
| 13 | 4 | Counter | 0 | 0 |
| 17 | 8 | Mã lệnh nạp gần nhất | 0 | 0 |

## ISSUE (`02`)

Lệnh: `80 02 00 00 9A` + 154 byte. Không trả dữ liệu.

| Vị trí | Byte | Nội dung |
|---|---|---|
| 0 | 8 | Mã thẻ |
| 8 | 128 | Khóa công khai server (modulus; số mũ cố định 65537) |
| 136 | 6 | PIN tạm (ASCII) |
| 142 | 12 | PUK (ASCII) |

| Thứ tự | Kiểm tra | Lỗi |
|---|---|---|
| 1 | Trạng thái là CHUA_PHAT_HANH | `6985` |
| 2 | Lc = 154 | `6700` |
| 3 | Mã thẻ là `EV` + 6 chữ số | `6A80` |
| 4 | PIN tạm, PUK chỉ gồm chữ số | `6A80` |

Thứ tự ghi: mã thẻ → khóa server → PIN, PUK → salt, K, hộp khóa → cặp khóa RSA → **trạng thái**.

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
