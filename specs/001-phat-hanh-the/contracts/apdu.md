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

## Lỗi chung

| SW | Khi nào |
|---|---|
| `6E00` | CLA khác `80` |
| `6D00` | INS không có |
| `6Cxx` | Le sai (T=0): gửi lại với Le = xx |
