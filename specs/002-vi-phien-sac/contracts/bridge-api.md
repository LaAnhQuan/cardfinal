# Hợp đồng API bridge (`backend\`, `http://127.0.0.1:8090/api`) — phần thêm ở bước 1

Như mốc 1: thành công `{ "ok": true, ... }`; lỗi `{ "ok": false, "loi": "câu tiếng Việt", "sw": "6A84",
"conLai": null }` với mã HTTP 400/409/... do `XuLyLoi`. Bridge điền thời điểm (giây Unix). Mã 8 byte là
**chuỗi số thập phân**. Bridge không tính tiền, không lưu gì.

Đối tượng `bienNhan` (dùng chung):

```json
{
  "hex": "0202303031...",          // 178 byte (356 ký tự hex): 50 biên nhận + 128 chữ ký
  "loai": 2, "maThe": "001260000011", "counter": 3,
  "maThamChieu": "8146...", "maTram": 1,
  "soTien": 12500, "wh": 3500, "soDuSau": 487500, "tongChiSau": 12500, "thoiDiem": 1765180800
}
```

| Phương thức, đường dẫn | Lệnh | Vào | Ra (ngoài `ok`) |
|---|---|---|---|
| `GET /trang-thai` (đã có) | GET_STATUS | – | thêm `hang`, `coPhien` (bool), `counter`, `maLenhCuoi` (chuỗi) |
| `GET /vi` | GET_BALANCE | – | `soDu`, `tongChi`, `hang` |
| `POST /nap` | TOPUP | `{ "soTien": 500000, "maLenh": "12" }` | `bienNhan` |
| `POST /phien/bat-dau` | BEGIN_SESSION | `{ "maPhien": "8146...", "maTram": 1 }` | – |
| `POST /phien/ket-thuc` | END_SESSION | `{ "maPhien": "8146...", "soTien": 12500, "wh": 3500 }` | `bienNhan` |
| `GET /phien` | GET_SESSION | – | `coPhien`, `maPhien`, `maTram`, `thoiDiem` (không phiên: `coPhien=false`, còn lại `null`) |
| `GET /bien-nhan` | GET_LAST_RECEIPT | – | `bienNhan` hoặc `null` nếu toàn 0 |

Kiểm tra phía bridge trước khi gửi thẻ (HTTP 400): `soTien` 1..50.000.000, `wh` ≥ 0 và < 2³², mã là số
nguyên dương ≤ 2⁶³−1, `maTram` 1..2³¹−1.

Câu báo lỗi mới trong `LoiThe`:

| SW | Lệnh | Câu |
|---|---|---|
| `6A84` | ảnh (mốc 1) | Ảnh quá lớn so với bộ nhớ thẻ (giữ nguyên) |
| `6A84` | nạp | Số dư sau khi nạp vượt mức tối đa 50.000.000 đ |
| `6A84` | bắt đầu phiên | Số dư bằng 0, không thể bắt đầu sạc |
| `6A88` | nạp, kết thúc phiên | Lệnh này đã thực hiện trước đó; xem biên nhận trên server |
| `6985` | các lệnh ví/phiên | Thẻ không ở trạng thái cho phép, hoặc đang/không có phiên sạc |
| `6A80` | nạp | Mã lệnh nạp cũ hoặc số tiền bằng 0 |
| `6A80` | phiên | Mã phiên không khớp |

## Ký challenge của server (sau họp 16/12)

| API | Vào | Ra | Lỗi |
|---|---|---|---|
| `POST /api/ky-thach-thuc` | `{ "thachThuc": "32 ký tự hex" }` | `maThe`, `chuKy` (hex 128 byte) | 400 không phải 16 byte hex; 409 thẻ trắng |

- Bridge chỉ chuyển R xuống thẻ (lệnh `AUTHENTICATE 04`) và trả chữ ký lên. Bridge **không tự kiểm**: server kiểm.
- Không cần PIN.
- `POST /api/xac-thuc-the` cũ vẫn còn: bridge tự sinh R và tự kiểm bằng khóa giữ trong RAM. Cách này chỉ dùng khi không có server.

## Phát hành bằng khóa server thật, khôi phục khi quên PIN (đợt 2)

| API | Vào | Ra | Lỗi |
|---|---|---|---|
| `POST /api/phat-hanh` | `{ "maThe", "khoaServer": "hex 128" }` | thêm trường `coKhoiPhuc` (true khi có `khoaServer`) | 400 khóa server không phải modulus RSA-1024 |
| `POST /api/khoi-phuc/du-lieu` | – | `maThe`, `duLieuThe` (hex 144: nonce \| bản dự phòng) | 409 thẻ trắng |
| `POST /api/khoi-phuc/nap` | `{ "khoaMoi", "chuKy" }` (mỗi trường hex 128) | – | 400 sai định dạng; 409 chữ ký server sai (`6982`), hoặc thẻ chưa sẵn sàng (`6985`): lấy lại dữ liệu rồi làm lại |

Thiếu `khoaServer` thì bridge dùng khóa tạm. Thẻ phát hành theo cách đó **không khôi phục được**. Web luôn gửi khóa server thật.

## Mã thẻ 12 số, thu hồi thẻ (7b, 25/12/2026)

- `POST /api/phat-hanh`: `maThe` là 12 chữ số, số cuối đúng Luhn (400 nếu sai). Mã do server cấp (`POST /api/the/cap-ma`
  trên server), bridge chỉ kiểm định dạng.

| API | Vào | Ra | Lỗi |
|---|---|---|---|
| `POST /api/thu-hoi/nonce` | – | `maThe`, `nonce` (hex 16) | 409 thẻ trắng |
| `POST /api/thu-hoi` | `{ "chuKy": "hex 128" }` (server ký `"EVX1" \| mã thẻ \| nonce`) | – | 400 sai định dạng; 409 chữ ký sai (`6982`) hoặc chưa xin nonce (`6985`) |

Thu hồi xong thẻ là thẻ trắng (`GET /trang-thai` → `trangThai = 0`).
