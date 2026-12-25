# Hợp đồng APDU: mốc 3 – bước 1

> **Cập nhật 25/12/2026:** mã thẻ 12 chữ số → biên nhận **50 byte, phiên bản `02`**: `phiên bản 1 | loại 1 |
> mã thẻ 12 | counter 4 | mã tham chiếu 8 | mã trạm 4 | số tiền 4 | Wh 4 | số dư sau 4 | tổng chi sau 4 |
> thời điểm 4`; kèm chữ ký 128 = 178 byte (Le `B2`). Server từ chối biên nhận phiên bản 1 (400).

CLA `80`, P1 P2 = `00 00`. "PIN" = đã `VERIFY_PIN` đúng từ lần chọn applet gần nhất. Kiểm tra theo **đúng thứ
tự** trong mỗi bảng; lỗi ở dòng trên được báo trước. Chưa qua hết kiểm tra thì không ghi gì.

Mã lỗi mới: `6A84` (không đủ số dư / vượt số dư tối đa), `6A88` (lệnh đã làm, biên nhận gần nhất đã thay).
Lệnh 30–43 ở thẻ trắng (`CHUA_PHAT_HANH`): `6985`.

## GET_STATUS (`01`) — điền đủ

Bố cục 29 byte như 001. Bước này điền thêm: byte 3 hạng, byte 16 cờ phiên, byte 17–20 counter, byte 21–28 mã
lệnh nạp gần nhất.

## GET_BALANCE (`30`)

Lệnh: `80 30 00 00 09`. Trả 9 byte: `số dư 4 | tổng chi 4 | hạng 1`.

| Thứ tự | Kiểm tra | Lỗi |
|---|---|---|
| 1 | Trạng thái `HOAT_DONG` hoặc `KHOA` | `6985` |
| 2 | PIN | `6982` |

## TOPUP (`32`) — bước 1, chưa chữ ký

Lệnh: `80 32 00 00 10` + `số tiền 4 | mã lệnh 8 | thời điểm 4` + `B2`. Trả 178 byte.

| Thứ tự | Kiểm tra | Lỗi |
|---|---|---|
| 1 | Trạng thái `HOAT_DONG` | `6985` |
| 2 | Không có phiên | `6985` |
| 3 | PIN | `6982` |
| 4 | Lc = 16 | `6700` |
| 5 | Mã lệnh = mã lệnh gần nhất (khác 0): biên nhận gần nhất loại `01` và mã tham chiếu = mã lệnh → **trả biên nhận gần nhất, không cộng**; ngược lại | `6A88` |
| 6 | Mã lệnh < mã lệnh gần nhất, hoặc mã lệnh = 0, hoặc số tiền = 0 | `6A80` |
| 7 | Số dư + số tiền > 50.000.000 | `6A84` |

Ghi (một transaction): số dư, counter + 1, mã lệnh gần nhất, biên nhận (loại `01`, mã trạm 0, Wh 0) **và chữ ký
của thẻ** trên biên nhận đó.

**Ký biên nhận (sau họp 16/12, cả TOPUP và END_SESSION):** thẻ ký 50 byte biên nhận bằng khóa riêng RSA-1024 sinh trên
thẻ, SHA256withRSA (PKCS#1 v1.5), chữ ký 128 byte ở byte 50..177 của dữ liệu trả về. Thẻ ký trước khi mở transaction
(vùng tạm `[128..256)` của bộ đệm APDU), rồi chép biên nhận và chữ ký trong cùng transaction, nên biên nhận và chữ ký
lưu trên thẻ luôn khớp nhau. Server kiểm bằng khóa công khai (GET_PUBKEY) đã đăng ký lúc phát hành.

## BEGIN_SESSION (`40`)

Lệnh: `80 40 00 00 10` + `mã phiên 8 | mã trạm 4 | thời điểm 4`. Không trả dữ liệu.

| Thứ tự | Kiểm tra | Lỗi |
|---|---|---|
| 1 | Trạng thái `HOAT_DONG` | `6985` |
| 2 | Không có phiên | `6985` |
| 3 | PIN | `6982` |
| 4 | Lc = 16 | `6700` |
| 5 | Mã phiên ≠ 0 và ≠ mã phiên đã kết thúc gần nhất | `6A80` |
| 6 | Số dư > 0 | `6A84` |

Ghi (một transaction): cờ phiên = 1, mã phiên, mã trạm, thời điểm.

## END_SESSION (`41`)

Lệnh: `80 41 00 00 14` + `mã phiên 8 | số tiền 4 | Wh 4 | thời điểm 4` + `B2`. Trả 178 byte.

| Thứ tự | Kiểm tra | Lỗi |
|---|---|---|
| 1 | Trạng thái `HOAT_DONG` hoặc `KHOA` | `6985` |
| 2 | PIN | `6982` |
| 3 | Lc = 20 | `6700` |
| 4 | Không có phiên, mã phiên = mã phiên đã kết thúc gần nhất (khác 0): biên nhận gần nhất loại `02` và mã tham chiếu = mã phiên → **trả biên nhận gần nhất, không trừ**; ngược lại | `6A88` |
| 5 | Không có phiên (mã phiên khác) | `6985` |
| 6 | Mã phiên ≠ phiên đang mở | `6A80` |

Tính: tiền trừ = min(số tiền, số dư); số dư −; tổng chi +; hạng = max(hạng cũ, theo ngưỡng); counter + 1.
Ghi (một transaction): số dư, tổng chi, hạng, counter, cờ phiên = 0, mã phiên đã kết thúc gần nhất, biên nhận
(loại `02`, mã tham chiếu = mã phiên, mã trạm từ phiên trên thẻ, số tiền = tiền trừ).

## GET_SESSION (`42`)

Lệnh: `80 42 00 00 11`. Không cần PIN. Trả 17 byte: `cờ 1 | mã phiên 8 | mã trạm 4 | thời điểm 4`
(không có phiên: toàn 0). Thẻ trắng: `6985`.

## GET_LAST_RECEIPT (`43`)

Lệnh: `80 43 00 00 B2`. Không cần PIN. Trả 178 byte: biên nhận 50 + chữ ký 128 của thẻ. Chưa có biên
nhận: toàn 0. Thẻ trắng: `6985`.

## Bảng trạng thái cho lệnh mới

| Lệnh | CHO_DOI_PIN | HOAT_DONG | KHOA | KHOA_HAN |
|---|:-:|:-:|:-:|:-:|
| GET_BALANCE | | x | x | |
| TOPUP, BEGIN_SESSION | | x | | |
| END_SESSION | | x | x | |
| GET_SESSION, GET_LAST_RECEIPT | x | x | x | x |

## Thu hồi thẻ (7b, 25/12/2026)

### GET_REVOKE_NONCE (`52`)

Lệnh: `80 52 00 00 10`. Không cần PIN. Trả 16 byte nonce ngẫu nhiên (RAM, dùng một lần). Thẻ trắng: `6985`.

### REVOKE (`53`)

Lệnh: `80 53 00 00 80` + chữ ký server 128 byte, SHA256withRSA trên `"EVX1" | mã thẻ 12 | nonce 16`, kiểm bằng
khóa công khai server nạp lúc ISSUE. Không cần PIN (chủ thẻ có thể vắng mặt hoặc đã khóa PIN).

| Thứ tự | Kiểm tra | Lỗi |
|---|---|---|
| 1 | Trạng thái khác `CHUA_PHAT_HANH` | `6985` |
| 2 | Lc = 128 | `6700` |
| 3 | Đã xin nonce (nonce bị xóa ngay, đúng hay sai đều phải xin lại) | `6985` |
| 4 | Chữ ký server đúng | `6982` |

Ghi: trạng thái → `CHUA_PHAT_HANH` trước (một byte, nguyên tử), rồi xóa hộp K + bản dự phòng (hồ sơ, ảnh đã mã
không còn mở được), PIN, khóa riêng RSA, ví, biên nhận, hồ sơ, mã thẻ. Thẻ thành thẻ trắng, ISSUE lại được với mã
mới. Server chỉ ký khi admin thu hồi và số dư trên server bằng 0 (đã cấp lại, hoặc hoàn tiền mặt).
