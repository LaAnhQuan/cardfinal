# Hợp đồng API server (`server\`, `http://127.0.0.1:8080/api`)

Server **không có API nào nhận PIN/PUK** (nguyên tắc I). Thành công `{ "ok": true, ... }`; lỗi
`{ "ok": false, "loi": "câu tiếng Việt" }`. Mã 8 byte (mã phiên, mã lệnh) là **chuỗi số thập phân**.
CORS: `http://localhost:4300`. Chỉ nghe `127.0.0.1`.

## Thẻ

| API | Vào | Ra | Lỗi |
|---|---|---|---|
| `POST /the` | `{ "maThe", "khoaCongKhai": "base64 128 byte", "hoSo": { "hoTen", "soDienThoai", "bienSo", "loaiXe", "congSac" } }` | `maThe` | 400 sai định dạng; 409 mã thẻ đã có |
| `GET /the/{maThe}` | – | `soDu, tongChi, hang, counterCuoi, phienDangMo` (mã phiên hoặc `null`) | 404 |

## Xác thực thẻ: challenge–response (sau họp 16/12)

Vai trò: ADMIN, NHAN_VIEN, TRAM. Bảng `thach_thuc` (migration V6).

| API | Vào | Ra | Lỗi |
|---|---|---|---|
| `POST /xac-thuc-the/thach-thuc` | `{ "maThe" }` | `maThachThuc`, `thachThuc` (R, 32 ký tự hex = 16 byte ngẫu nhiên), `hanGiay` (60) | 400 sai mã thẻ; 404 thẻ chưa đăng ký |
| `POST /xac-thuc-the/kiem` | `{ "maThachThuc", "chuKy": "hex 128 byte" }` | `thatThe`, `maThe`, `trangThai` (`HOAT_DONG`/`BAO_MAT`), `lyDo` khi sai | 400 chữ ký sai định dạng (challenge vẫn còn dùng được); 404 không có challenge; 409 challenge đã dùng |

- Thẻ ký `M = "EVA1" | mã thẻ 8 | R 16` theo SHA256withRSA.
- Server kiểm chữ ký bằng `the.khoa_cong_khai`.
- Mỗi challenge chỉ được kiểm **một lần**, dù kết quả đúng hay sai. Challenge quá 60 giây thì trả `thatThe: false`.

## Khóa server và khôi phục khi quên PIN (đợt 2)

| API | Vai trò | Vào | Ra | Lỗi |
|---|---|---|---|---|
| `GET /khoa-server` | QUAY | – | `modulus` (hex 128 byte), `soMu` `010001` | 503 chưa có khóa |
| `POST /khoi-phuc` | QUAY | `{ "maThe", "lyDo" }` | yêu cầu, trạng thái `CHO_DUYET` | 400; 404 thẻ; 409 thẻ đã có yêu cầu đang mở |
| `GET /khoi-phuc?trangThai=` | QUAY | – | `yeuCau[]` (100 mới nhất) | 400 trạng thái lạ |
| `POST /khoi-phuc/{id}/duyet` | ADMIN | `{ "ghiChu" }` | `DA_DUYET` | 409 không chờ duyệt; 409 **người duyệt trùng người tạo** |
| `POST /khoi-phuc/{id}/tu-choi` | ADMIN | `{ "ghiChu" }` | `TU_CHOI` | 409 |
| `POST /khoi-phuc/{id}/thuc-hien` | QUAY | `{ "duLieuThe": "hex 144 byte" }` (nonce \| bản dự phòng) | `maThe`, `khoaMoi` (hex 128), `chuKy` (hex 128) | 400; 409 chưa duyệt; 409 bản dự phòng không mở được (cấp thẻ mới); 503 |
| `POST /khoi-phuc/{id}/hoan-tat` | QUAY | – | `DA_XONG` | 409 chưa thực hiện |

- **Gọi `thuc-hien`:** server giải bản dự phòng bằng khóa riêng để lấy K. Sau đó mã K bằng `the.khoa_cong_khai` (RSA-PKCS1) và ký `"EVR1" | mã thẻ | nonce | khoaMoi`. Server không lưu K, không nhận PIN.
- **Gọi lại `thuc-hien`:** được phép khi bước trên thẻ lỗi. Mỗi lần thẻ gửi nonce mới. Bảng `yeu_cau_khoi_phuc` (V7) ghi người tạo, người duyệt, người thực hiện, số lần và thời gian.

## Trạm

| API | Ra |
|---|---|
| `GET /tram/{maTram}` | `maTram, ten, loaiCong, congSuatToiDaW, giaKwh` (giá hiện hành), `soDuToiThieu` (50000). Mốc cảnh báo 20.000 đ do web tự cấu hình |

Trạm `hoatDong = false` (admin tạm ngừng): `POST /phien` trả 409 "Trạm … đang tạm ngừng".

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
| `POST /bien-nhan` | `{ "hex": "50 hoặc 178 byte" }` (phiên bản 2) | `ketQua`: `HOP_LE` \| `DA_NHAN` \| `CAN_XEM`, `ghiChu`, `soDuServer` |

Lỗi 400: hex sai độ dài, phiên bản ≠ 1, loại lạ; 404: mã thẻ lạ. Thứ tự đối soát: TK bước 1 mục 8.5.
Chữ ký (128 byte cuối) **bắt buộc** (sau họp 16/12): server kiểm SHA256withRSA bằng khóa công khai của thẻ ngay sau
khi tìm thấy thẻ. Thiếu (46 byte, hoặc 128 byte 0) hoặc sai → `CAN_XEM`, ghi chú "Chữ ký …: không ghi nhận", **không
lưu biên nhận, không đổi số dư**, ghi nhật ký `CANH_BAO`. Biên nhận hợp lệ lưu cả chữ ký.

## Quản trị (chỉ ADMIN; đợt 3 sau họp 16/12)

| API | Vào | Ra / ghi chú |
|---|---|---|
| `GET /tram` | – | `tram[]`: `maTram, ten, loaiCong, congSuatToiDaW, hoatDong, giaKwh` |
| `POST /tram` | `{ maTram, ten, loaiCong, congSuatToiDaW, hoatDong? }` | thêm; 409 trùng mã; 400 tên 1–64, công suất 1.000–400.000 W, cổng `[A-Z0-9_]{2,16}` |
| `POST /tram/{maTram}` | `{ ten, loaiCong, congSuatToiDaW, hoatDong? }` | sửa / tạm ngừng; 404 |
| `GET /bang-gia` | – | `gia[]`: `id, loaiCong, giaKwh, hieuLucTu, dangApDung` (mới nhất trước) |
| `POST /bang-gia` | `{ loaiCong, giaKwh (500–50.000), hieuLucTu? "yyyy-MM-ddTHH:mm", trống = ngay }` | **chỉ thêm**, không sửa dòng cũ (giữ lịch sử; phiên chốt giá lúc tạo) |
| `GET /danh-sach-den` | – | `the[]`: `maThe, hoTen, trangThai (KHOA \| BAO_MAT), lyDo, soDu` |
| `POST /the/{maThe}/khoa` | `{ lyDo }` (1–200 ký tự) | trạng thái `KHOA`: không nạp, không mở phiên, trạm chặn; 409 đã khóa |
| `POST /the/{maThe}/mo-khoa` | – | QUẦY mở thẻ `BAO_MAT`; thẻ `KHOA` chỉ ADMIN mở (403); 409 thẻ đang hoạt động |
| `GET /thong-ke?tu=&den=` | ngày `yyyy-MM-dd`, trống = 30 ngày gần nhất | `soPhien, doanhThu, sanLuongWh` (phiên `KET_THUC`, tức đã có biên nhận ký số), `soLanNap, tienNap` (lệnh `DA_NAP`), `theMoi`, `theoNgay[]`, `theoTram[]` |
| `GET /nhat-ky?maThe=&loai=` | – | 200 dòng mới nhất: `id, luc, loai, maThe, nguoi, noiDung` |
| `GET /nhat-ky/kiem` | – | `hopLe, soDong, dongSai?, lyDo?` |

**Nhật ký (bảng `nhat_ky`, V8):** chỉ thêm, không có API sửa/xóa. Ghi trong cùng transaction với nghiệp vụ. Loại:
`PHAT_HANH, TAO_LENH_NAP, HUY_LENH_NAP, NAP, SAC, NANG_HANG, KHOA_THE, MO_THE, KHOI_PHUC, CAP_LAI, THU_HOI, HOAN_TIEN,
TAI_KHOAN, TRAM, BANG_GIA, CANH_BAO`. Chuỗi băm `hash = SHA-256(hash dòng trước ‖ lúc ‖ loại ‖ mã thẻ ‖ người ‖ nội dung)`, dòng đầu nối với 64 số
0; `nhat_ky_dau.hash_cuoi` giữ hash dòng cuối (phát hiện xóa đuôi) và là khóa `SELECT … FOR UPDATE` để ghi đồng thời
không rẽ nhánh. Sửa/xóa thẳng trong CSDL → `/nhat-ky/kiem` báo dòng đầu tiên sai.

## Đăng nhập và phân quyền (thêm sau bước 1, theo TK tổng mục 10)

Mọi API `/api/**` (trừ `POST /api/dang-nhap` và `OPTIONS`) cần `Authorization: Bearer <JWT>`. Thiếu/sai/hết hạn
hoặc tài khoản bị khóa → 401; vai trò không đủ → 403. JWT HS256, hạn 8 giờ, khóa từ `THESAC_JWT_SECRET`.
Đây là mật khẩu **tài khoản nhân viên/máy trạm**, không liên quan PIN thẻ (PIN vẫn chỉ đi web → bridge → thẻ).

| API | Vào | Ra |
|---|---|---|
| `POST /dang-nhap` | `{ tenDangNhap, matKhau }` | `token, id, tenDangNhap, hoTen, vaiTro, hoatDong` (401 sai — cùng một câu cho sai tên và sai mật khẩu) |
| `GET /toi` | – | thông tin tài khoản đang đăng nhập |
| `GET /nguoi-dung` | – | `nguoiDung[]` |
| `POST /nguoi-dung` | `{ tenDangNhap, hoTen, matKhau (8–72), vaiTro, maThe? }` (`CHU_THE` bắt buộc `maThe`; `hoTen` trống thì lấy theo hồ sơ) | `id` (409 trùng tên hoặc chủ thẻ đã có tài khoản; 404 thẻ lạ) |
| `POST /nguoi-dung/{id}/khoa` \| `/mo` | – | – (409 tự khóa mình) |
| `GET /the` | – | `the[]`: `maThe, hoTen, soDu, tongChi, hang, counterCuoi, trangThai` |
| `GET /bien-nhan?ketQua=CAN_XEM` | – | `bienNhan[]` (500 mới nhất) |
| `POST /the/{maThe}/tai-khoan` | `{ tenDangNhap, matKhau }` | `id` — quầy tạo tài khoản `CHU_THE` cho chủ thẻ của thẻ này |
| `POST /the/{maThe}/mo-khoa` | – | – — quầy mở lại thẻ đã báo mất |
| `GET /cua-toi/the` | – | `hoSo{hoTen, soDienThoai, bienSo, loaiXe, congSac}`, `the[]{maThe, trangThai, soDu, tongChi, hang, phanTramGiam, taoLuc}` |
| `GET /cua-toi/phien` | – | `phien[]` (50 mới nhất): `maPhien, maThe, maTram, tenTram, giaKwh, phanTramGiam, wh, soTien, trangThai, taoLuc, ketThucLuc` |
| `GET /cua-toi/nap` | – | `nap[]` (50 mới nhất): `maLenh, maThe, soTien, hinhThuc, trangThai, taoLuc` |
| `POST /cua-toi/the/{maThe}/bao-mat` | – | – (404 nếu không phải thẻ của mình). Thẻ `BAO_MAT`: `POST /lenh-nap` và `POST /phien` trả 409 |

Chủ thẻ được xác định **từ token** (`nguoi_dung.chu_the_id`, migration V5), không từ tham số, nên không xem được thẻ người khác.
Biên nhận của thẻ đã báo mất vẫn được đối soát (tiền đã trừ trên thẻ).

| Đường dẫn | ADMIN | NHAN_VIEN | TRAM | CHU_THE |
|---|:-:|:-:|:-:|:-:|
| `/nguoi-dung/**`, `GET /bien-nhan` | x | | | |
| `POST /the`, `GET /the`, `/lenh-nap/**`, `POST /the/{maThe}/tai-khoan`, `POST /the/{maThe}/mo-khoa` | x | x | | |
| `/phien/**` | x | | x | |
| `GET /the/{maThe}`, `POST /bien-nhan` | x | x | x | |
| `/cua-toi/**` | | | | x |
| `GET /tram/{maTram}`, `/toi` | x | x | x | x |

## Mã thẻ 12 số, cấp lại và thu hồi thẻ (7b, 25/12/2026; Flyway V9, V10)

**Mã thẻ** `TTT NN SSSSSS K`: mã tỉnh theo CCCD (bảng `tinh`, 34 tỉnh/thành), năm cấp 2 số, số thứ tự 6 số theo
(tỉnh, năm) trong bảng `cap_ma_the` (khóa dòng `FOR UPDATE`, không trùng, không dùng lại), số kiểm Luhn. Mã cũ `EV…`
không còn hợp lệ (400).

| API | Vào | Ra / quy tắc | Vai trò |
|---|---|---|---|
| `GET /the/tinh` | – | `tinh[]`: `maTinh, ten` | nội bộ |
| `POST /the/cap-ma` | `{ maTinh }` | `maThe` (400 tỉnh lạ; 409 hết số trong năm) | QUẦY |
| `POST /cap-lai` | `{ maTheCu, lyDo }` | tạo yêu cầu `CHO_DUYET`; 409 thẻ đã cấp lại/thu hồi hoặc đã có yêu cầu mở; 400 lý do trống | QUẦY |
| `GET /cap-lai?trangThai=` | `CHO_DUYET \| DA_DUYET \| TU_CHOI \| DA_XONG` | `yeuCau[]`: `id, maTheCu, lyDo, trangThai, nguoiTao, taoLuc, nguoiDuyet, ghiChuDuyet, soDuChuyen, maTheMoi, maLenhChuyen` | QUẦY |
| `GET /cap-lai/{id}/ho-so` | – | hồ sơ chủ thẻ (ghi lại lên thẻ mới; ảnh chụp mới, server không lưu ảnh) | QUẦY |
| `POST /cap-lai/{id}/duyet` \| `/tu-choi` | `{ ghiChu? }` | người duyệt ≠ người tạo (409). Duyệt: 409 nếu thẻ cũ còn phiên mở; hủy lệnh nạp `TAO`; thẻ cũ `DA_CAP_LAI`; chốt `soDuChuyen` | ADMIN |
| `POST /cap-lai/{id}/the-moi` | `{ maThe, khoaCongKhai (base64 128) }` | yêu cầu phải `DA_DUYET`, chưa có thẻ mới. Thẻ mới cùng chủ thẻ, giữ hạng, `capLaiTu`; thẻ cũ số dư 0, `capLaiSang`; tạo lệnh nạp `CHUYEN_THE` = số dư cũ. Ra `maThe, maLenh (null nếu 0 đ), soTien` | QUẦY |
| `POST /cap-lai/{id}/hoan-tat` | – | 409 nếu lệnh `CHUYEN_THE` chưa `DA_NAP` (chưa có biên nhận ký số của thẻ mới) → `DA_XONG` | QUẦY |
| `POST /the/{maThe}/thu-hoi` | `{ nonce (hex 16), hoanTien? }` | 409 nếu còn phiên mở, hoặc số dư > 0 mà không `hoanTien` (hoàn tiền: nhật ký `HOAN_TIEN`, số dư 0). Hủy lệnh nạp chờ; thẻ `THU_HOI`; ký SHA256withRSA `"EVX1" \| mã thẻ \| nonce` bằng khóa riêng server → `chuKy` hex. Ký lại được | ADMIN |

- Trạng thái thẻ thêm `DA_CAP_LAI`, `THU_HOI`: không nạp, không mở phiên, không mở khóa (409), không vào danh sách đen.
- Lệnh nạp `CHUYEN_THE` chỉ do `/cap-lai/{id}/the-moi` tạo; `POST /lenh-nap` với `CHUYEN_THE` → 400.
- Biên nhận của thẻ `DA_CAP_LAI`/`THU_HOI` đến muộn: chữ ký vẫn kiểm, lưu `CAN_XEM`, ghi chú "… không đổi số dư".
