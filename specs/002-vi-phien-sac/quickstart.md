# Quickstart: chạy thử mốc 3 – bước 1

Dùng sau khi code xong (và để kiểm từng bước khi làm).

## 0. Chuẩn bị MySQL (một lần)

```powershell
# Mở MySQL bằng root, chạy script tạo 2 database và tài khoản thesac_app
# (PowerShell không có dấu "<"; mật khẩu truyền qua biến, không nằm trong file)
Get-Content -Raw -Encoding UTF8 E:\Document\JAVA_CARD\Card_Final\database\tao-database.sql |
  & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p "--init-command=SET @matkhau='mat-khau-cua-ban'"
# Đặt mật khẩu thesac_app cho server (cùng mật khẩu đã đặt trong script)
setx THESAC_DB_PASSWORD "mat-khau-cua-ban"     # mở terminal mới để có hiệu lực
```

Mật khẩu **không** nằm trong file được commit (constitution, Ràng buộc kỹ thuật).

Tùy chọn (đăng nhập, phân quyền):

```powershell
setx THESAC_JWT_SECRET "chuoi-bi-mat-it-nhat-32-ky-tu....."  # không đặt: đăng nhập lại mỗi lần chạy server
setx THESAC_ADMIN_PASSWORD "mat-khau-admin"                  # chỉ dùng lần chạy đầu, khi chưa có tài khoản nào
```

Không đặt `THESAC_ADMIN_PASSWORD` thì lần chạy đầu server sinh mật khẩu `admin` ngẫu nhiên và in ra log **một lần**.

**Khóa server (một lần, sau họp 16/12).** Khóa này dùng để khôi phục thẻ khi khách quên PIN:

```powershell
cd E:\Document\JAVA_CARD\Card_Final\server ; .\tao-khoa-server.ps1   # ghi %USERPROFILE%\.thesac\khoa-server.pem
```

- Khóa riêng nằm **ngoài repo**. Không commit, không gửi cho ai, nên sao lưu.
- **Mất khóa này thì mọi thẻ đã phát hành không khôi phục được nữa.**
- Muốn để chỗ khác: đặt biến môi trường `THESAC_KHOA_SERVER`, rồi chạy lại script.
- Chưa có khóa thì quầy **không phát hành được thẻ**, và khôi phục báo lỗi 503.

## 0b. Chạy cả hệ thống

```powershell
cd E:\Document\JAVA_CARD\Card_Final\backend ; .\chay.ps1 -DauDoc 3  # 3 đầu đọc giả lập: 8090, 8091, 8092
cd E:\Document\JAVA_CARD\Card_Final\server  ; .\chay.ps1            # server 8080 + MySQL
cd E:\Document\JAVA_CARD\Card_Final\web     ; npx ng serve --port 4300
```

Mở `http://localhost:4300` → đăng nhập. `admin` tạo tài khoản `NHAN_VIEN` (trang Quầy) và `TRAM` (trang Trạm sạc)
ở trang Admin.

**Chủ thẻ (`CHU_THE`):** ở Quầy, sau khi phát hành thẻ và khách đổi PIN, mục "7. Tài khoản web cho chủ thẻ" tạo tài
khoản (tên mặc định = số điện thoại, mật khẩu khách tự gõ, không phải PIN). Chủ thẻ đăng nhập → trang **Thẻ của tôi**:
số dư theo server, hạng, lịch sử sạc và nạp, nút **Báo mất thẻ** (server khóa thẻ: không nạp, không mở phiên mới).
Mở lại thẻ ở Quầy (mục 7) hoặc Admin → tab Thẻ.

**Giả lập nhiều máy:** mỗi tab trình duyệt là một máy, chọn bằng địa chỉ (nhớ riêng từng tab, đổi được ở khối
"Đầu đọc" trên trang):

| Tab | Địa chỉ | Máy |
|---|---|---|
| 1 | `http://localhost:4300/quay?bridge=8090` | Quầy |
| 2 | `http://localhost:4300/tram?bridge=8091&tram=1` | Trạm 1 (CCS2, 60 kW) |
| 3 | `http://localhost:4300/tram?bridge=8092&tram=2` | Trạm 2 (TYPE2, 22 kW) |

Ba đầu đọc dùng chung "kho thẻ" của bridge: cấp thẻ ở quầy, rồi ở tab trạm bấm vào thẻ đó trong khối "Đầu đọc"
để cắm sang (thẻ tự rời quầy). `-The pcsc` (JCIDE/đầu đọc thật) chỉ có một đầu đọc.

## 1. Test tự động

```powershell
cd E:\Document\JAVA_CARD\Card_Final\applet-test ; .\chay-test.ps1   # applet trên jCardSim
cd E:\Document\JAVA_CARD\Card_Final\backend     ; .\chay-test.ps1   # bridge
cd E:\Document\JAVA_CARD\Card_Final\server      ; .\chay-test.ps1   # server, cần database test
```

Mong đợi: mọi test đạt, 0 hỏng.

## 2. Applet trên JCIDE

Build → Run **một lần**, không Stop. Phát hành, đổi PIN như mốc 1 (PIN tạm `123456`, PIN mới `654321`), rồi:

```text
/select F045564341524401
/send 8010000006363534333231
/send 8030000009
/send 80320000100007A120000000000000000169370000AE
/send 8030000009
/send 80320000100007A120000000000000000169370000AE
/send 804000001011223344556677880000000169370010
/send 8042000011
/send 80320000100007A120000000000000000269370020AE
/send 80410000141122334455667788000030D400000DAC69370E10AE
/send 8030000009
/send 80410000141122334455667788000030D400000DAC69370E10AE
/send 80430000AE
/send 8001000019
```

| # | Lệnh | Mong đợi |
|---|---|---|
| 1 | VERIFY PIN `654321` | `9000` |
| 2 | GET_BALANCE | `00000000 00000000 00` `9000` |
| 3 | TOPUP 500.000, mã lệnh 1 | 174 byte, bắt đầu `01 01 4556303030303031 00000001 0000000000000001 00000000 0007A120 00000000 0007A120 00000000 69370000`, rồi 128 byte `00`; `9000` |
| 4 | GET_BALANCE | `0007A120 00000000 00` |
| 5 | TOPUP lặp lại mã lệnh 1 | đúng biên nhận như #3, **số dư không đổi** |
| 6 | BEGIN_SESSION mã `1122334455667788`, trạm 1 | `9000` |
| 7 | GET_SESSION | `01 1122334455667788 00000001 69370010` |
| 8 | TOPUP khi đang có phiên | `6985` |
| 9 | END_SESSION 12.500 đ, 3.500 Wh | 174 byte, loại `02`, counter 2, số dư sau `0007704C` (487.500), tổng chi `000030D4` |
| 10 | GET_BALANCE | `0007704C 000030D4 00` |
| 11 | END_SESSION lặp lại | đúng biên nhận #9, số dư vẫn `0007704C` |
| 12 | GET_LAST_RECEIPT | như #9 |
| 13 | GET_STATUS | byte 3 hạng `00`, byte 12 cờ phiên `00`, counter `00000002`, mã lệnh `0000000000000001` |

Nếu thẻ trả `6Cxx`,
gửi lại với Le = `xx`.

**Đo** (research.md, "Còn phải đo"): dung lượng transaction còn lại khi `END_SESSION`, RAM còn lại.

## 3. Chạy cả hệ thống

```powershell
cd E:\Document\JAVA_CARD\Card_Final\server  ; .\chay.ps1        # 127.0.0.1:8080
cd E:\Document\JAVA_CARD\Card_Final\backend ; .\chay.ps1        # 127.0.0.1:8090 (jCardSim); -The pcsc cho JCIDE
cd E:\Document\JAVA_CARD\Card_Final\web     ; npm start         # http://localhost:4300
```

Kiểm theo 8 tiêu chí "xong bước 1" (TK bước 1 mục 11):

1. `/quay` cấp thẻ → `GET /api/the/EV...` trên server có thẻ.
2. Nạp 500.000 → số dư thẻ và server 500.000, biên nhận `HOP_LE`.
3. `/tram` sạc rồi bấm dừng → trừ đúng, `HOP_LE`.
4. Sạc tới khi tự dừng vì hết số dư → số dư không âm. Số dư < 50.000 → không cho bắt đầu.
5. Chọn tốc độ ×100, sạc cho tổng chi > 2.000.000 → Silver, phiên sau giảm 5%.
6. Ngắt kết nối giữa phiên (tắt bridge rồi bật lại — **không** Stop JCIDE; với jCardSim thì không tắt bridge
   mà dùng nút "Mô phỏng mất kết nối" trên `/tram`) → cắm lại → hoàn tất, không trừ hai lần.
7. Gửi lại biên nhận cũ → `DA_NHAN`.
8. Mọi test ở mục 1 đạt.

Lưu ý: tắt bridge khi dùng jCardSim là **mất thẻ** (thẻ nằm trong bộ nhớ bridge). Vì vậy `/tram` cần một nút
mô phỏng mất kết nối phía web (bỏ trạng thái đang giữ, coi như trang vừa tải lại).
