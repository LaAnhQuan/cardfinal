# Data Model: phần 1a

## Lưu lâu dài trên thẻ

| Tên | Kiểu | Byte | Ghi ở | Nằm ở class |
|---|---|---|---|---|
| `trangThai` | byte | 1 | ISSUE (sau cùng) | TheSacApplet |
| `maThe` | byte[] | 8 | ISSUE | TheSacApplet |
| `pin` | OwnerPIN (5 lần, dài 6) | – | ISSUE | QuanLyPin |
| `puk` | OwnerPIN (10 lần, dài 12) | – | ISSUE | QuanLyPin |
| `saltPin`, `saltPuk` | byte[] | 16 + 16 | ISSUE | QuanLyPin |
| `hopPin`, `hopPuk` | byte[] | 16 + 16 | ISSUE | QuanLyPin |
| `khoaThe` | KeyPair RSA-1024 | – | ISSUE | MatMa |
| `khoaServer` | RSAPublicKey 1024 | 128 + 3 | ISSUE | MatMa |

Hạng, cờ phiên, counter, mã lệnh nạp: phần 1a trả 0, sẽ thêm ở 1d và 1e.

## RAM

| Tên | Byte | Loại |
|---|---|---|
| `ram` (dùng chung) | 128 | CLEAR_ON_DESELECT |

## Trạng thái

```text
00 CHUA_PHAT_HANH --ISSUE thành công--> 01 CHO_DOI_PIN
```

Phần 1a chỉ tới được `00` và `01`. Các trạng thái `02`, `03`, `04` thuộc 1b và 1f.

## Quy tắc kiểm tra

| Dữ liệu | Quy tắc |
|---|---|
| Mã thẻ | byte 0–1 là `45 56` ("EV"), byte 2–7 trong `30`–`39` |
| PIN tạm | 6 byte trong `30`–`39` |
| PUK | 12 byte trong `30`–`39` |
| Khóa server | không kiểm tra |

## Bọc khóa K

```text
K     = 16 byte ngẫu nhiên
KPIN  = 16 byte đầu của SHA-256(PIN 6 ‖ saltPin 16)      hopPin = AES-ECB(KPIN, K)
KPUK  = 16 byte đầu của SHA-256(PUK 12 ‖ saltPuk 16)     hopPuk = AES-ECB(KPUK, K)
```

Xong thì xóa K, KPIN, KPUK trong `ram`, và PIN, PUK trong bộ đệm APDU.
