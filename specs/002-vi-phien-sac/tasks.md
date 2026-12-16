---
description: "Danh sách việc mốc 3 – bước 1: ví, nạp tiền (chưa ký), phiên sạc, server + MySQL"
---

# Tasks: Ví, nạp tiền (chưa ký), phiên sạc, server + MySQL (mốc 3 – bước 1)

**Input**: `specs/002-vi-phien-sac/` (spec, plan, research, data-model, contracts/apdu.md, contracts/bridge-api.md,
contracts/server-api.md, quickstart); thiết kế `docs/superpowers/specs/2026-12-08-moc-3-buoc-1-vi-phien-sac-design.md`.
**Tests**: bắt buộc (constitution, nguyên tắc V). Mỗi test phải chạy thấy **hỏng** trước khi viết code. Riêng web:
thử tay theo quickstart.
**Cách làm**: xong mỗi việc, giải thích cho người làm rồi mới sang việc sau; báo trước khi tạo file/database
(nguyên tắc VIII).

Định dạng: `[ID] [P?] [Story] Mô tả`. `[P]` = làm song song được. Đường dẫn tính từ `Card_Final/`.
Test applet chạy bằng `applet-test/chay-test.ps1`; bridge `backend/chay-test.ps1`; server `server/chay-test.ps1`.

## Phase 1: Setup (MySQL + project server)

- [x] T001 Viết `database/tao-database.sql`: tạo `the_sac_xe_dien` và `the_sac_xe_dien_test` (`utf8mb4`), tài khoản `thesac_app`@`localhost` có quyền trên hai database này (mật khẩu là chỗ trống để người làm điền, không commit mật khẩu thật)
- [x] T002 Người làm chạy `mysql -u root -p < database/tao-database.sql`, đặt biến môi trường `THESAC_DB_PASSWORD` (quickstart mục 0); kiểm đăng nhập được bằng `thesac_app`
- [x] T003 Viết `server/pom.xml`: Spring Boot 3.5.15, Java 17, `spring-boot-starter-web`, `-data-jpa`, `-validation`, `flyway-core`, `flyway-mysql`, `mysql-connector-j`, `spring-boot-starter-test`; thêm `server/chay.ps1` (`mvn -q spring-boot:run`) và `server/chay-test.ps1` (`mvn test`, báo rõ nếu chưa có database test)
- [x] T004 Viết `server/src/main/resources/application.properties` (127.0.0.1:8080, UTF-8, datasource `the_sac_xe_dien` + `thesac_app` + `${THESAC_DB_PASSWORD}`, `ddl-auto=validate`, `thesac.so-du-toi-thieu=50000`) và `server/src/test/resources/application-test.properties` (database test, Flyway `clean` rồi `migrate`, `clean-disabled=false`)
- [x] T005 Viết `server/src/main/java/thesac/server/ServerApplication.java`, `CauHinhCors.java` (cho `http://localhost:4300`), `XuLyLoi.java` (lỗi → `{ok:false, loi}` với mã HTTP), lớp ngoại lệ `LoiNghiepVu.java` (mã HTTP + câu tiếng Việt)
- [x] T006 Viết `server/src/main/resources/db/migration/V1__tao_bang.sql`: 7 bảng đúng `data-model.md` mục 3 (khóa chính, khóa ngoại, `UNIQUE(ma_the, counter)` ở `bien_nhan`)
- [x] T007 [P] Viết `server/src/main/resources/db/migration/V2__du_lieu_mau.sql`: trạm 1 (tên mẫu, loại cổng `CCS2`, công suất 60.000 W), bảng giá `CCS2` và `TYPE2` (giá mẫu, hiệu lực từ 2026-01-01)
- [x] T008 Viết entity + repository trong `server/src/main/java/thesac/server/du_lieu/`: `ChuThe`, `The`, `Tram`, `BangGia`, `PhienSac`, `LenhNap`, `BienNhan` (+ `...Repository` kiểu Spring Data); trạng thái là `enum` lưu dạng chuỗi
- [x] T009 Test `server/src/test/java/thesac/server/KhoiDongTest.java`: ứng dụng khởi động trên database test, Flyway chạy V1+V2, Hibernate `validate` đạt, đọc được trạm 1

**Checkpoint**: `server/chay-test.ps1` đạt; `server/chay.ps1` chạy, nghe 8080.

## Phase 2: Foundational (dùng chung cho mọi story)

**Thẻ**

- [x] T010 Thêm vào `applet/src/thesac/Ma.java`: INS `30` `32` `40` `41` `42` `43`; SW `6A84`, `6A88`; độ dài (`DAI_SO` 4, `DAI_MA` 8, `DAI_BIEN_NHAN` 46, `DAI_CHU_KY` 128, `DAI_TRA_BIEN_NHAN` 174, dữ liệu vào TOPUP 16, BEGIN 16, END 20, GET_SESSION 17, GET_BALANCE 9); hằng `SO_DU_TOI_DA`, `NGUONG_SILVER`, `NGUONG_GOLD` dạng mảng 4 byte (research mục 4)
- [x] T011 Test `applet-test/src/thesac/SoTest.java`: gọi trực tiếp hàm tĩnh của `Vi` — `cong` (có nhớ qua byte, cờ tràn ở 2³²), `tru` (có mượn), `soSanh` không dấu (`80 00 00 00` > `7F FF FF FF`; 4 và 8 byte; bằng nhau → 0)
- [x] T012 Cho T011 đạt: tạo `applet/src/thesac/Vi.java` với các trường lâu dài ở `data-model.md` mục 1, mảng RAM tạm 64 byte `CLEAR_ON_DESELECT` (research mục 3), hàm `cong`, `tru`, `soSanh`; mọi mảng tạo trong constructor; `TheSacApplet` tạo một `Vi`
- [x] T013 Thêm tiện ích vào `applet-test/src/thesac/TheGia.java`: `phatHanhVaDoiPin()` (ISSUE mẫu → VERIFY → CHANGE_PIN → VERIFY PIN mới, thẻ ở HOAT_DONG), `so4(int)` / `so8(long)` tạo mảng big-endian, `docSo4(byte[], vt)`; `datTrangThai(byte)` bằng reflection để thử trạng thái KHOA (chưa có lệnh LOCK)
- [x] T014 Test `applet-test/src/thesac/TrangThaiViTest.java`: sau `phatHanhVaDoiPin()` GET_STATUS byte 3, 12–24 đều 0; GET_SESSION → 17 byte 0; GET_LAST_RECEIPT → 174 byte 0; thẻ trắng: GET_SESSION, GET_LAST_RECEIPT → `6985`
- [x] T015 Cho T014 đạt: GET_STATUS điền hạng, cờ phiên, counter, mã lệnh gần nhất từ `Vi`; thêm `GET_SESSION` (`42`), `GET_LAST_RECEIPT` (`43`) vào `TheSacApplet.java` (contracts/apdu.md)
- [x] T016 Sửa `applet-test/src/thesac/KhungTest.java`: danh sách INS hợp lệ thêm `30 32 40 41 42 43` (quét INS vẫn phải đạt)

**Bridge**

- [x] T017 [P] Test `backend/src/test/java/thesac/backend/BienNhanTest.java`: tách 174 byte mẫu thành đối tượng `bienNhan` (contracts/bridge-api.md); toàn 0 → `null`; sai độ dài → lỗi
- [x] T018 [P] Cho T017 đạt: `backend/src/main/java/thesac/backend/BienNhan.java`
- [x] T019 Test trong `backend/src/test/java/thesac/backend/DichVuTheTest.java` + `TheControllerTest.java`: `GET /api/trang-thai` có thêm `hang`, `coPhien`, `counter`, `maLenhCuoi`; `GET /api/phien`, `GET /api/bien-nhan` trên thẻ mới phát hành
- [x] T020 Cho T019 đạt: hàm trong `DichVuThe.java`, API trong `TheController.java`; `LoiThe.java` nhận ngữ cảnh lệnh để `6A84` ra đúng câu, thêm `6A88` (bảng câu báo trong contracts/bridge-api.md)

**Server**

- [x] T021 Test `server/src/test/java/thesac/server/TheApiTest.java`: `POST /api/the` lưu thẻ + chủ thẻ + khóa công khai; trùng mã → 409; sai định dạng mã/khóa → 400; `GET /api/the/{maThe}` → số dư 0, hạng 0, `phienDangMo` null; mã lạ → 404; `GET /api/tram/1` có giá hiện hành và `soDuToiThieu` 50000
- [x] T022 Cho T021 đạt: `server/.../dich_vu/DichVuThe.java`, `server/.../api/TheApi.java`, `server/.../api/TramApi.java`

**Web**

- [x] T023 [P] Viết `web/src/app/server.service.ts`: base `http://127.0.0.1:8080/api`, hàm cho mọi API ở contracts/server-api.md, lỗi → `LoiServer`; **không** có hàm nào nhận PIN
- [x] T024 Thêm vào `web/src/app/the.service.ts` các hàm bridge mới (contracts/bridge-api.md) và kiểu `BienNhan`
- [x] T025 Sửa `web/src/app/quay/quay.component.ts/.html`: sau phát hành + ghi hồ sơ thành công thì lấy khóa công khai qua bridge và gọi `POST /api/the`; server lỗi → hiện nút "Gửi lại lên server" (không ISSUE lại)

**Checkpoint**: toàn bộ test cũ và mới đạt; cấp thẻ ở `/quay` thì server có thẻ.

## Phase 3: User Story 1 — Nạp tiền tại quầy (P1) 🎯 MVP

**Mục tiêu**: quầy nạp tiền, thẻ cộng và xuất biên nhận, server ghi nhận. **Kiểm độc lập**: phát hành, nạp 500.000,
số dư thẻ = server = 500.000, biên nhận `HOP_LE`.

- [x] T026 [US1] Test `applet-test/src/thesac/ViTest.java`: GET_BALANCE thẻ trắng/CHO_DOI_PIN → `6985`; chưa PIN → `6982`; sau `phatHanhVaDoiPin()` → `00000000 00000000 00`; ở KHOA vẫn đọc được (kịch bản 1.7)
- [x] T027 [US1] Cho T026 đạt: `GET_BALANCE` (`30`) trong `TheSacApplet.java` / `Vi.java`
- [x] T028 [US1] Test từ chối TOPUP trong `ViTest.java`, đúng thứ tự contracts/apdu.md: sai trạng thái → `6985`; chưa PIN → `6982`; Lc ≠ 16 → `6700`; mã lệnh 0 hoặc số tiền 0 → `6A80`; số dư 49.900.000 + 200.000 → `6A84`; sau mỗi lần số dư và counter không đổi (kịch bản 1.2, 1.3, 1.5)
- [x] T029 [US1] Test TOPUP thành công trong `ViTest.java`: nạp 500.000 mã 1 → trả 174 byte, so **từng byte** biên nhận với `data-model.md` mục 2 (loại `01`, counter 1, mã tham chiếu 1, trạm 0, Wh 0, số dư sau, tổng chi 0, thời điểm); 128 byte cuối toàn 0; GET_BALANCE = 500.000; GET_STATUS counter 1, mã lệnh 1; nạp mã 2 → counter 2; mã 1 sau mã 2 → `6A80`
- [x] T030 [US1] Test gửi lại trong `ViTest.java`: nạp mã 1 hai lần → lần hai trả đúng biên nhận lần một, số dư không đổi, counter không đổi (kịch bản 1.4)
- [x] T031 [US1] Cho T028–T030 đạt: `TOPUP` (`32`) trong `Vi.java`: kiểm theo thứ tự; tính số dư mới + dựng biên nhận trong RAM tạm; **một** transaction chỉ dùng `Util.arrayCopy`/gán (research mục 2); commit rồi mới chép 174 byte ra APDU; chú thích "TẠM: bước 2 thêm chữ ký server"
- [x] T032 [US1] Test bridge trong `DichVuTheTest.java` + `TheControllerTest.java`: `GET /api/vi`; `POST /api/nap` trả `bienNhan` đã tách; kiểm đầu vào (số tiền 0, mã âm → 400); `6A84` ra câu "vượt mức tối đa"
- [x] T033 [US1] Cho T032 đạt: `DichVuThe.java` (`vi()`, `nap()` điền thời điểm), `TheController.java`
- [x] T034 [US1] Test `server/src/test/java/thesac/server/LenhNapApiTest.java`: tạo lệnh → mã tăng dần; thẻ lạ → 404; số tiền ≤ 0 hoặc vượt 50.000.000 theo số dư server → 400; tạo lệnh mới thì lệnh `TAO` cũ cùng thẻ thành `HUY`; `/huy` lệnh `TAO` được, lệnh `DA_NAP` → 409
- [x] T035 [US1] Cho T034 đạt: `server/.../dich_vu/DichVuNap.java`, `server/.../api/LenhNapApi.java`
- [x] T036 [US1] Test `server/src/test/java/thesac/server/DoiSoatNapTest.java`: biên nhận nạp hợp lệ → `HOP_LE`, `the.so_du`, `counter_cuoi` cập nhật, lệnh `DA_NAP`; hex sai độ dài / phiên bản ≠ 1 → 400; mã thẻ lạ → 404 (dựng biên nhận mẫu bằng tiện ích test, không cần thẻ)
- [x] T037 [US1] Cho T036 đạt: `server/.../dich_vu/DoiSoat.java` (bước 1, 3, 4, 5 của TK bước 1 mục 8.5 cho loại nạp; tách 46 byte), `server/.../api/BienNhanApi.java`
- [x] T038 [US1] Web `/quay` mục "Nạp tiền" trong `web/src/app/quay/quay.component.ts/.html`: nhập số tiền, chọn Tiền mặt / QR (QR = nút "Nhân viên xác nhận đã nhận tiền") → gửi biên nhận gần nhất của thẻ lên server (FR-021) → `POST /api/lenh-nap` → nhập PIN → bridge VERIFY + `/nap` → `POST /api/bien-nhan` → hiện số dư mới và kết quả đối soát; xóa ô PIN sau khi dùng

**Checkpoint**: quickstart mục 2 dòng 1–5 đạt trên jCardSim; tiêu chí "xong" số 1–2 đạt trên web.

## Phase 4: User Story 2 — Sạc xe tại trạm (P1)

**Mục tiêu**: cắm thẻ → PIN → sạc → dừng → trừ tiền, biên nhận, server ghi nhận. **Kiểm độc lập**: thẻ 500.000 đ,
sạc rồi dừng; số tiền = công thức; số dư thẻ = server.

- [x] T039 [US2] Test `applet-test/src/thesac/PhienTest.java` BEGIN_SESSION: sai trạng thái → `6985`; đã có phiên → `6985`; chưa PIN → `6982`; Lc sai → `6700`; mã phiên 0 → `6A80`; số dư 0 → `6A84`; thành công → GET_SESSION đúng 17 byte, số dư và counter không đổi; TOPUP khi có phiên → `6985` (kịch bản 2.1, 2.4, 2.5, 1.6)
- [x] T040 [US2] Cho T039 đạt: `BEGIN_SESSION` (`40`) trong `Vi.java`, ghi phiên trong một transaction
- [x] T041 [US2] Test END_SESSION trong `PhienTest.java`: chưa PIN → `6982`; Lc sai → `6700`; không có phiên → `6985`; mã phiên khác → `6A80`, không trừ; thành công 12.500 đ / 3.500 Wh → so từng byte biên nhận loại `02` (mã trạm lấy từ phiên trên thẻ), số dư 487.500, tổng chi 12.500, counter +1, GET_SESSION toàn 0; ở trạng thái KHOA (đặt bằng `datTrangThai`) vẫn kết thúc được (kịch bản 2.2, 2.5–2.7)
- [x] T042 [US2] Cho T041 đạt: `END_SESSION` (`41`) trong `Vi.java`: tính trong RAM tạm, một transaction ghi số dư, tổng chi, counter, cờ phiên, `maPhienCuoi`, biên nhận; trả sau commit. Hạng và giới hạn số dư làm ở US3/US5
- [x] T043 [US2] Test bridge: `POST /api/phien/bat-dau`, `POST /api/phien/ket-thuc` (trả `bienNhan`), `GET /api/phien` có phiên; câu báo `6985`/`6A80` cho phiên
- [x] T044 [US2] Cho T043 đạt: `DichVuThe.java`, `TheController.java`
- [x] T045 [US2] Test `server/src/test/java/thesac/server/TinhTienTest.java`: công thức `floor(wh*gia*(100-giam)/100000)` với vài bộ số, làm tròn xuống, không tràn `long` ở mức tối đa
- [x] T046 [US2] Cho T045 đạt: `server/.../dich_vu/TinhTien.java`
- [x] T047 [US2] Test `server/src/test/java/thesac/server/PhienApiTest.java`: tạo phiên (đủ tiền) → mã khác 0, giá = bảng giá hiện hành theo loại cổng trạm; đổi giá sau khi tạo → phiên giữ giá cũ (kịch bản 2.3); thẻ còn phiên `DANG_SAC` → 409; `/bat-dau` `TAO`→`DANG_SAC`; `/tien-do` lưu `wh_cuoi`, `wh` giảm → 400, ở `TAO` → 409; `/ket-thuc` → `CHO_BIEN_NHAN` + `soTien`; `GET /phien/{ma}`
- [x] T048 [US2] Cho T047 đạt: `server/.../dich_vu/DichVuPhien.java`, `server/.../api/PhienApi.java` (mã phiên `SecureRandom` 63 bit, research mục 5)
- [x] T049 [US2] Test `server/src/test/java/thesac/server/DoiSoatSacTest.java`: biên nhận sạc khớp số tiền server → `HOP_LE`, phiên `KET_THUC`, số dư/tổng chi/counter của `the` cập nhật; sai trạm → `CAN_XEM`
- [x] T050 [US2] Cho T049 đạt: mở rộng `DoiSoat.java` cho loại sạc
- [x] T051 [US2] Web: tạo `web/src/app/tram/tram.component.ts/.html/.css`, thêm route `/tram` trong `web/src/app/app.routes.ts` và liên kết giữa `/quay` và `/tram`; mã trạm 1 trong cấu hình; luồng 5 bước TK bước 1 mục 9.2: cắm thẻ (trạng thái + GET_SESSION + gửi biên nhận gần nhất) → PIN (ảnh, số dư, hạng) → bắt đầu (server `/phien` → bridge bắt đầu → server `/bat-dau`) → đang sạc (Wh tăng theo công suất trạm, báo tiến độ mỗi 5 giây, hiện kWh, tiền, số dư còn lại) → kết thúc (server `/ket-thuc` → bridge kết thúc → `/bien-nhan` → hiện biên nhận)

**Checkpoint**: quickstart mục 2 dòng 6–10, 12–13 đạt; tiêu chí "xong" số 3 đạt trên web.

## Phase 5: User Story 3 — Không để tiền sạc vượt số dư (P1)

**Mục tiêu**: chặn sạc khi < 50.000 đ, cảnh báo < 20.000 đ, tự dừng trước khi vượt; thẻ là lưới an toàn cuối.
**Kiểm độc lập**: thẻ 40.000 đ không bắt đầu được; thẻ 60.000 đ sạc tới khi tự dừng, số dư không âm.

- [x] T052 [US3] Test trong `PhienTest.java`: số dư 10.000, END_SESSION số tiền 15.000 → trừ đúng 10.000, biên nhận ghi 10.000, số dư 0, phiên đóng (kịch bản 3.4)
- [x] T053 [US3] Cho T052 đạt: tiền trừ = min(số tiền, số dư) trong `Vi.java`, chú thích "lưới an toàn cuối"
- [x] T054 [US3] Test trong `PhienApiTest.java`: số dư server 49.999 → tạo phiên 400 với câu "Số dư dưới 50.000 đ, vui lòng nạp tiền tại quầy"; 50.000 → được; `/ket-thuc` với Wh làm tiền vượt số dư → `soTien` = số dư server
- [x] T055 [US3] Cho T054 đạt: `DichVuPhien.java` đọc `thesac.so-du-toi-thieu`; giới hạn ở `/ket-thuc`
- [x] T056 [US3] Test trong `DoiSoatSacTest.java`: biên nhận có số tiền nhỏ hơn `so_tien` server đã tính → vẫn cập nhật số dư theo thẻ nhưng `CAN_XEM`, ghi lý do
- [x] T057 [US3] Cho T056 đạt: `DoiSoat.java`
- [x] T058 [US3] Web `tram.component`: bước PIN — số dư < `soDuToiThieu` (lấy từ `GET /api/tram/1`) thì không cho bắt đầu, báo nạp tiền; đang sạc — còn < 20.000 đ (hằng trong cấu hình web) thì cảnh báo vàng; trước mỗi lần tăng Wh, nếu chi phí mới > số dư thì dừng ở Wh lớn nhất còn đủ tiền, báo "Đã dừng vì hết số dư" (TK bước 1 mục 9.3)

**Checkpoint**: tiêu chí "xong" số 4 đạt trên web.

## Phase 6: User Story 4 — Không trừ tiền hai lần khi mất kết nối (P2)

**Mục tiêu**: gửi lại, mất phản hồi, phiên dở đều hoàn tất mà không trừ/cộng hai lần. **Kiểm độc lập**: ngắt kết nối
giữa phiên, cắm lại, hoàn tất; tổng số tiền trừ đúng một lần.

- [x] T059 [US4] Test `applet-test/src/thesac/BienNhanTest.java`: END_SESSION gửi lại cùng mã phiên → đúng biên nhận cũ, số dư không đổi (kịch bản 4.2); sau đó TOPUP mã mới rồi gửi lại END cũ → `6A88`; sau END mới gửi lại TOPUP mã cũ (= mã gần nhất) → `6A88`; BEGIN với mã phiên vừa đóng → `6A80`; GET_LAST_RECEIPT không cần PIN, trả biên nhận gần nhất (kịch bản 4.3, 4.6)
- [x] T060 [US4] Cho T059 đạt: nhánh "gửi lại" của TOPUP và END_SESSION trong `Vi.java` (kiểm loại + mã tham chiếu của biên nhận gần nhất)
- [x] T061 [US4] Test trong `BienNhanTest.java` (research mục 6): thử `JCSystem.abortTransaction()` trên jCardSim; nếu jCardSim hoàn tác được thì viết test ghi dở rồi hủy và kiểm số dư/counter/biên nhận không đổi; nếu không thì ghi giới hạn vào `specs/002-vi-phien-sac/research.md`. Thêm test: bỏ chọn applet giữa hai lệnh → phải VERIFY lại, dữ liệu ví không đổi
- [x] T062 [US4] Test trong `server/.../DoiSoatNapTest.java` và `DoiSoatSacTest.java`: gửi lại đúng byte → `DA_NHAN`, không đổi số dư, không thêm dòng; cùng counter khác byte → `CAN_XEM`, không tính; biên nhận của lệnh/phiên `HUY` → vẫn cập nhật số dư, `CAN_XEM` "đến sau khi đã hủy", trạng thái thành `DA_NAP`/`KET_THUC` (kịch bản 4.5, 6.3)
- [x] T063 [US4] Cho T062 đạt: `DoiSoat.java` bước 2 (trùng) và nhánh `HUY`
- [x] T064 [US4] Test trong `PhienApiTest.java`: `/huy` phiên `TAO` → `HUY`, phiên khác `TAO` → 409; `/ket-thuc` gọi lại ở `CHO_BIEN_NHAN` → đúng số tiền cũ; `/ket-thuc` từ `TAO` được (phiên dở thẻ đã bắt đầu mà web chưa báo); `GET /the/{maThe}` trả `phienDangMo`
- [x] T065 [US4] Cho T064 đạt: `DichVuPhien.java`, `DichVuThe.java`
- [x] T066 [US4] Web `tram.component`, phiên dở (TK bước 1 mục 9.4): cắm thẻ thấy cờ phiên = 1 → nhập PIN → kết thúc với Wh web còn giữ / `whCuoi` từ `GET /phien/{ma}` / 0 Wh nếu server không biết phiên; phiên server `TAO` mà thẻ không có → `/huy`; lỗi không rõ kết quả khi gọi bridge → đọc `GET_SESSION`/`GET_STATUS` trước khi hủy; mất phản hồi END → đọc `GET /api/bien-nhan` rồi gửi server; lỗi `6A88` → báo "đã thực hiện", đọc kết quả từ server
- [x] T067 [US4] Web `tram.component`: nút "Mô phỏng mất kết nối" — bỏ mọi trạng thái đang giữ (như trang vừa tải lại) để thử kịch bản phiên dở với jCardSim (quickstart mục 3, tiêu chí 6)

**Checkpoint**: quickstart mục 2 dòng 5, 11 đạt; tiêu chí "xong" số 6–7 đạt trên web.

## Phase 7: User Story 5 — Hạng thành viên (P2)

**Mục tiêu**: tổng chi sạc ≥ 2.000.000 → Silver (5%), ≥ 5.000.000 → Gold (10%), không hạ; nạp không tính.
**Kiểm độc lập**: sạc cho tổng chi vượt 2.000.000, phiên sau giảm 5%.

- [x] T068 [US5] Test `applet-test/src/thesac/HangTest.java`: tổng chi 1.990.000 + phiên 20.000 → hạng 1 trong cùng lệnh (biên nhận, GET_BALANCE, GET_STATUS byte 3); vượt 5.000.000 → hạng 2; nạp tiền bất kỳ → tổng chi và hạng không đổi; không hạ hạng (kịch bản 5.1, 5.3, 5.4)
- [x] T069 [US5] Cho T068 đạt: nâng hạng trong `END_SESSION` của `Vi.java` (ghi trong cùng transaction)
- [x] T070 [US5] Test trong `PhienApiTest.java` + `DoiSoatSacTest.java`: sau biên nhận đưa tổng chi server ≥ 2.000.000 thì `the.hang` = 1; phiên tạo sau đó có `phanTramGiam` 5; hạng do server tính từ `tong_chi`, không nhận từ request (kịch bản 5.2)
- [x] T071 [US5] Cho T070 đạt: `DoiSoat.java` cập nhật `hang`; `DichVuPhien.java` lấy % giảm theo hạng
- [x] T072 [US5] Web `tram.component`: hiện hạng và % giảm; ô chọn tốc độ mô phỏng (×1, ×10, ×100)

**Checkpoint**: tiêu chí "xong" số 5 đạt trên web.

## Phase 8: User Story 6 — Đối soát biên nhận (P2)

**Mục tiêu**: server lưu, đối chiếu mọi biên nhận và giữ bản sao số dư đúng. **Kiểm độc lập**: gửi biên nhận trùng,
lệch, nhảy cóc, đến muộn.

- [x] T073 [US6] Test `server/src/test/java/thesac/server/DoiSoatCounterTest.java`: counter nhảy cóc (1 rồi 3) → nhận 3, ghi chú "thiếu counter 2"; counter 2 đến muộn → lưu, không ghi đè số dư theo counter 3; số tiền nạp khác lệnh → `CAN_XEM` nhưng vẫn cập nhật số dư theo thẻ (kịch bản 6.2, 6.4, 6.5)
- [x] T074 [US6] Cho T073 đạt: `DoiSoat.java` bước 4 (counter) đầy đủ
- [x] T075 [US6] Web `/quay`: hiện kết quả đối soát (`HOP_LE` / `DA_NHAN` / `CAN_XEM` + ghi chú) sau mỗi lần nạp; `/tram` hiện tương tự trên màn hình biên nhận

**Checkpoint**: toàn bộ test server đạt.

## Phase 9: Polish

- [x] T076 [P] Rà `applet/src/thesac/*.java`: không `int`; không `new` ngoài constructor; **không có `NonAtomic` lên mảng lâu dài giữa `beginTransaction` và `commitTransaction`** (research mục 2); không chạm `MatMa.ram[64..80)`
- [x] T077 [P] Rà server và web: không API/hàm nào của server nhận PIN; `server.service.ts` không có tham số PIN; mật khẩu MySQL không nằm trong file commit
- [ ] T078 Người làm Build `applet` trên JCIDE (0 lỗi), chạy quickstart mục 2, đo dung lượng transaction còn lại khi END_SESSION và RAM còn lại; ghi vào `specs/002-vi-phien-sac/research.md` (mục "Còn phải đo")
- [ ] T079 Chạy bridge ở chế độ `pcsc` với JCIDE, thử nạp và một phiên sạc qua web
- [ ] T080 Chạy 8 tiêu chí "xong bước 1" (quickstart mục 3); sửa lỗi nếu có, chạy lại toàn bộ test
- [x] T081 [P] Cập nhật `docs/luong-code.md`: thêm luồng nạp tiền và luồng sạc (web → bridge/server → thẻ)
- [ ] T082 Review code (superpowers:requesting-code-review), sửa nếu cần, chạy lại toàn bộ test
- [ ] T083 Giải thích toàn bộ bước 1 cho người làm (SC-007: từng byte biên nhận, chống trừ hai lần); lưu trữ bằng OpenSpec

## Dependencies

```text
Phase 1 (Setup) → Phase 2 (Foundational) → US1 (nạp) → US2 (sạc) → US3 (chặn số dư)
                                                              ├──→ US4 (gửi lại, phiên dở)
                                                              └──→ US5 (hạng)
                                           US1 + US2 ──────────→ US6 (đối soát đầy đủ)
                                                       tất cả ──→ Phase 9
```

- US2 cần tiền từ US1 (TOPUP) để sạc được. US3, US4, US5 mở rộng `END_SESSION`, `DichVuPhien`, `DoiSoat` của US2.
- US6 hoàn thiện `DoiSoat` đã có từ US1/US2.
- Trong mỗi story: test → thấy hỏng → code → đạt; thẻ → bridge → server → web.

## Parallel

- T007 song song với T006 sau khi chốt tên cột; T017–T018 (bridge) song song với T010–T016 (thẻ); T023 song song
  với bridge.
- Trong một story, phần server (ví dụ T034–T037) có thể làm song song với phần thẻ (T026–T031) vì khác project.
- T076, T077, T081 song song.
- Người làm muốn nắm từng bước, nên mặc định **làm tuần tự**; song song chỉ khi người làm đồng ý.

## Implementation Strategy

1. Setup + Foundational: MySQL, server khởi động, thẻ có `Vi`, cấp thẻ thì server có thẻ → dừng, giải thích.
2. **MVP = US1**: nạp tiền từ đầu đến cuối → dừng, giải thích.
3. US2 + US3 (cùng P1): sạc được và không bao giờ vượt số dư → dừng, giải thích.
4. US4, US5, US6 theo thứ tự; thiếu thời gian (hạn mốc 2: 14/12) thì làm US4 phần thẻ + server trước, phần web phiên
   dở (T066–T067) sau cùng.
5. Phase 9: JCIDE, review, OpenSpec.
