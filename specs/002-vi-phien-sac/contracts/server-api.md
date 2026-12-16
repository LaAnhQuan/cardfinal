# Hợp đồng API server (`server\`, `http://127.0.0.1:8080/api`)

Server **không có API nào nhận PIN/PUK** (nguyên tắc I). Thành công `{ "ok": true, ... }`; lỗi
`{ "ok": false, "loi": "câu tiếng Việt" }`. Mã 8 byte (mã phiên, mã lệnh) là **chuỗi số thập phân**.
CORS: `http://localhost:4300`. Chỉ nghe `127.0.0.1`.

## Thẻ

| API | Vào | Ra | Lỗi |
|---|---|---|---|
| `POST /the` | `{ "maThe", "khoaCongKhai": "base64 128 byte", "hoSo": { "hoTen", "soDienThoai", "bienSo", "loaiXe", "congSac" } }` | `maThe` | 400 sai định dạng; 409 mã thẻ đã có |
| `GET /the/{maThe}` | – | `soDu, tongChi, hang, counterCuoi, phienDangMo` (mã phiên hoặc `null`) | 404 |

## Trạm

| API | Ra |
|---|---|
| `GET /tram/{maTram}` | `maTram, ten, loaiCong, congSuatToiDaW, giaKwh` (giá hiện hành), `soDuToiThieu` (50000). Mốc cảnh báo 20.000 đ do web tự cấu hình |

## Lệnh nạp

| API | Vào | Ra | Lỗi |
|---|---|---|---|
| `POST /lenh-nap` | `{ "maThe", "soTien", "hinhThuc": "TIEN_MAT" \| "QR" }` | `maLenh` | 404 thẻ lạ; 400 số tiền ≤ 0 hoặc số dư server + số tiền > 50.000.000 |
| `POST /lenh-nap/{maLenh}/huy` | – | – | 409 không ở `TAO` |

Tạo lệnh mới: các lệnh `TAO` cũ hơn của cùng thẻ → `HUY`.

## Phiên sạc

| API | Vào | Ra | Lỗi |
|---|---|---|---|
| `POST /phien` | `{ "maThe", "maTram" }` | `maPhien, giaKwh, phanTramGiam, soDu` | 404 thẻ/trạm lạ; 409 thẻ còn phiên `DANG_SAC`/`CHO_BIEN_NHAN`; 400 "Số dư dưới 50.000 đ, vui lòng nạp tiền tại quầy" |
| `GET /phien/{maPhien}` | – | `trangThai, maThe, maTram, giaKwh, phanTramGiam, whCuoi, soTien` | 404 |
| `POST /phien/{maPhien}/bat-dau` | – | – | 409 không ở `TAO` |
| `POST /phien/{maPhien}/tien-do` | `{ "wh" }` | `soTien` (theo công thức, chưa giới hạn) | 409 không ở `DANG_SAC`; 400 `wh` nhỏ hơn lần trước |
| `POST /phien/{maPhien}/ket-thuc` | `{ "wh" }` | `soTien` = min(công thức, số dư server) | 409 ở `KET_THUC`/`HUY`; gọi lại ở `CHO_BIEN_NHAN` trả đúng số cũ |
| `POST /phien/{maPhien}/huy` | – | – | 409 không ở `TAO` |

Tạo phiên: % giảm theo **hạng server** (0 / 5 / 10); giá = dòng `bang_gia` cùng loại cổng của trạm, mới nhất
có `hieu_luc_tu` ≤ bây giờ. Mã phiên ngẫu nhiên 63 bit.

Công thức: `soTien = floor(wh * giaKwh * (100 - phanTramGiam) / 100000)` — tính bằng số nguyên (`long`),
nhân hết rồi mới chia một lần.

## Biên nhận

| API | Vào | Ra |
|---|---|---|
| `POST /bien-nhan` | `{ "hex": "46 hoặc 174 byte" }` | `ketQua`: `HOP_LE` \| `DA_NHAN` \| `CAN_XEM`, `ghiChu`, `soDuServer` |

Lỗi 400: hex sai độ dài, phiên bản ≠ 1, loại lạ; 404: mã thẻ lạ. Thứ tự đối soát: TK bước 1 mục 8.5.
Chữ ký (128 byte cuối) bước 1 lưu `NULL` nếu toàn 0, không kiểm.

## Đăng nhập và phân quyền (thêm sau bước 1, theo TK tổng mục 10)

Mọi API `/api/**` (trừ `POST /api/dang-nhap` và `OPTIONS`) cần `Authorization: Bearer <JWT>`. Thiếu/sai/hết hạn
hoặc tài khoản bị khóa → 401; vai trò không đủ → 403. JWT HS256, hạn 8 giờ, khóa từ `THESAC_JWT_SECRET`.
Đây là mật khẩu **tài khoản nhân viên/máy trạm**, không liên quan PIN thẻ (PIN vẫn chỉ đi web → bridge → thẻ).

| API | Vào | Ra |
|---|---|---|
| `POST /dang-nhap` | `{ tenDangNhap, matKhau }` | `token, id, tenDangNhap, hoTen, vaiTro, hoatDong` (401 sai — cùng một câu cho sai tên và sai mật khẩu) |
| `GET /toi` | – | thông tin tài khoản đang đăng nhập |
| `GET /nguoi-dung` | – | `nguoiDung[]` |
| `POST /nguoi-dung` | `{ tenDangNhap, hoTen, matKhau (8–72), vaiTro }` | `id` (409 trùng tên) |
| `POST /nguoi-dung/{id}/khoa` \| `/mo` | – | – (409 tự khóa mình) |
| `GET /the` | – | `the[]`: `maThe, hoTen, soDu, tongChi, hang, counterCuoi, trangThai` |
| `GET /bien-nhan?ketQua=CAN_XEM` | – | `bienNhan[]` (500 mới nhất) |

| Đường dẫn | ADMIN | NHAN_VIEN | TRAM |
|---|:-:|:-:|:-:|
| `/nguoi-dung/**`, `GET /bien-nhan` | x | | |
| `POST /the`, `GET /the`, `/lenh-nap/**` | x | x | |
| `/phien/**` | x | | x |
| `GET /the/{maThe}`, `GET /tram/{maTram}`, `POST /bien-nhan`, `/toi` | x | x | x |
