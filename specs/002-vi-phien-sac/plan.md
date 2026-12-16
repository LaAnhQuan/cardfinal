# Implementation Plan: Ví, nạp tiền (chưa ký), phiên sạc, server + MySQL (mốc 3 – bước 1)

**Branch**: `main` (không tạo nhánh) | **Date**: 2026-12-08 | **Spec**: [spec.md](./spec.md)
**Input**: `specs/002-vi-phien-sac/spec.md`; thiết kế đã duyệt
`docs/superpowers/specs/2026-12-08-moc-3-buoc-1-vi-phien-sac-design.md` (**TK bước 1**).

**Ghi chú**: đã chạy `setup-plan.ps1` (thư mục lấy từ `.specify/feature.json`). Như 001, **không** chạy
`update-agent-context.ps1` và không tạo `CLAUDE.md`: constitution và tài liệu này đã đủ.

## Summary

Thêm ví và phiên sạc vào applet (6 lệnh mới, ghi tiền trong một transaction, biên nhận 46 byte chưa ký);
thêm API tương ứng vào bridge (`backend\`, 8090); dựng chương trình mới `server\` (8080, Spring Boot + JPA +
Flyway + MySQL) giữ giá điện, phiên, lệnh nạp, biên nhận và đối soát; web thêm mục Nạp tiền ở `/quay` và
màn hình `/tram`. Mỗi tầng test trước bằng jCardSim / MySQL test, applet chạy lại trên JCIDE.

## Technical Context

**Language/Version**: Java Card 2.2.2 (applet); Java 17 cho bridge và server (Maven đang chạy trên JDK 17,
giống `backend\`); TypeScript 5.7 / Angular 19 (web hiện có)
**Primary Dependencies**: applet-test: jCardSim 3.0.6.0, JUnit 5 (như 001). Server: Spring Boot 3.5.15
(web, data-jpa, validation), Flyway (`flyway-core` + `flyway-mysql`), `mysql-connector-j`
**Storage**: bộ nhớ lâu dài của thẻ; MySQL 8.0 local, database `the_sac_xe_dien` (+ `the_sac_xe_dien_test`)
**Testing**: applet: JUnit + jCardSim (`applet-test\chay-test.ps1`), rồi `/send` trên JCIDE. Bridge: JUnit +
jCardSim (`mvn test`). Server: JUnit + Spring Boot test trên database test MySQL thật. Web: thử tay theo
quickstart
**Target Platform**: một máy Windows: JCIDE `Simulator:Default` / jCardSim; trình duyệt
**Project Type**: applet + 2 dịch vụ HTTP local + web Angular
**Performance Goals**: nạp tại quầy ≤ 1 phút; cắm thẻ → bắt đầu sạc ≤ 30 giây (SC-005)
**Constraints**: không `int` trong applet; đối tượng tạo trong constructor; transaction ≤ 512 byte (để dư
128 byte cho chữ ký bước 2); RAM còn ~1.498 byte; số dư ≤ 50.000.000 đ; server không thấy PIN
**Scale/Scope**: 6 lệnh thẻ, 7 API bridge, ~12 API server, 7 bảng, 2 màn hình web; 34 kịch bản nghiệm thu

## Constitution Check

*GATE: kiểm trước Phase 0, kiểm lại sau Phase 1.*

| Nguyên tắc | Bước 1 | Đạt |
|---|---|:-:|
| I. PIN/PUK chỉ đi web → bridge → thẻ | PIN chỉ tới bridge (`backend\`). Server mới không có API nào nhận PIN; web gọi server không kèm PIN | ✅ |
| II. Khóa riêng không rời nơi sinh | Không lệnh mới nào xuất khóa riêng/K; chưa có khóa ký server | ✅ |
| III. Thẻ tự quyết định về tiền | Trừ tiền cần PIN, thẻ tự kiểm số dư, không tính hai lần (gửi lại trả biên nhận cũ hoặc `6A88`), counter tăng dần. **Vi phạm tạm**: `TOPUP` chưa có chữ ký server; biên nhận chưa ký | ⚠️ xem Complexity Tracking |
| IV. Ghi tiền trọn vẹn | Mọi thay đổi của lệnh tiền trong một transaction; trả biên nhận sau commit | ✅ |
| V. Viết test trước | Mỗi lệnh/API: test → thấy hỏng → code → đạt; applet chạy lại trên JCIDE | ✅ |
| VI. Theo giới hạn thật của thẻ | Số 4 byte bằng hàm tự viết trên `short`; RAM tạm riêng tạo trong constructor; đo transaction trên JCIDE | ✅ |
| VII. Nhật ký chỉ thêm | Chưa có bảng nhật ký ở bước này (ngoài phạm vi) | – |
| VIII. Từng bước, đơn giản | 15 bước nhỏ, dừng giải thích sau mỗi bước; báo trước khi tạo file/database | ✅ |

Kiểm lại sau Phase 1 (data-model, contracts): không thêm vi phạm. Vi phạm III được chấp nhận có thời hạn.

## Project Structure

### Documentation (this feature)

```text
specs/002-vi-phien-sac/
├── spec.md
├── plan.md                 # file này
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── apdu.md             # 6 lệnh mới + GET_STATUS đầy đủ
│   ├── bridge-api.md       # API mới của backend\ (8090)
│   └── server-api.md       # API của server\ (8080)
├── checklists/requirements.md
└── tasks.md                # bước sau (/speckit-tasks)
```

### Source Code (repository root)

```text
applet/src/thesac/
├── TheSacApplet.java       # thêm 6 case INS, điền GET_STATUS
├── Ma.java                 # thêm INS 30–43, SW 6A84/6A88, độ dài, ngưỡng hạng
├── Vi.java                 # MỚI: số dư, tổng chi, hạng, counter, phiên, biên nhận; số 4 byte
└── (MatMa, QuanLyPin, HoSo giữ nguyên)

applet-test/src/thesac/
├── ViTest.java             # GET_BALANCE, TOPUP
├── PhienTest.java          # BEGIN/END/GET_SESSION, hạng, giới hạn số dư
└── BienNhanTest.java       # GET_LAST_RECEIPT, gửi lại, 6A88, từng byte biên nhận

backend/ (bridge, 8090)
└── src/main/java/thesac/backend/
    ├── DichVuThe.java      # thêm hàm cho 6 lệnh
    ├── BienNhan.java       # MỚI: tách 46 byte → các trường
    ├── TheController.java  # thêm API (contracts/bridge-api.md)
    └── LoiThe.java         # 6A84 theo ngữ cảnh, thêm 6A88

server/ (MỚI, 8080)
├── pom.xml, chay.ps1, chay-test.ps1
└── src/
    ├── main/java/thesac/server/
    │   ├── ServerApplication.java, CauHinhCors.java, XuLyLoi.java
    │   ├── du_lieu/        # @Entity + Repository: ChuThe, The, Tram, BangGia, PhienSac, LenhNap, BienNhan
    │   ├── dich_vu/        # DichVuThe, DichVuNap, DichVuPhien, DoiSoat, TinhTien
    │   └── api/            # TheApi, TramApi, LenhNapApi, PhienApi, BienNhanApi
    ├── main/resources/
    │   ├── application.properties          # 127.0.0.1:8080, ddl-auto=validate, mật khẩu từ biến môi trường
    │   └── db/migration/V1__tao_bang.sql, V2__du_lieu_mau.sql
    └── test/java/thesac/server/            # TinhTienTest, DoiSoatTest, PhienApiTest, ...

database/
└── tao-database.sql        # MỚI: root chạy một lần: 2 database + tài khoản thesac_app

web/src/app/
├── the.service.ts          # thêm hàm bridge mới
├── server.service.ts       # MỚI: gọi server 8080
├── quay/                   # thêm: gửi thẻ lên server sau phát hành; mục Nạp tiền
└── tram/                   # MỚI: tram.component.* (luồng 5 bước, phiên dở, cảnh báo)
```

**Structure Decision**: giữ tên thư mục `backend\` cho bridge để không phá mốc 1; `server\` là project Maven
riêng, cùng cấp. Gói con server chia theo vai (dữ liệu / dịch vụ / api) để khi bảo vệ chỉ đúng chỗ.
Tên lớp cụ thể là gợi ý, người làm đổi được (TK bước 1 mục 13).

## Thứ tự làm

| Bước | Việc | Ai chạy |
|---|---|---|
| 0 | Viết `database\tao-database.sql`; người làm chạy bằng `root`, đặt biến môi trường `THESAC_DB_PASSWORD` | Claude viết, người làm chạy |
| 1 | Applet: hằng số, lớp `Vi`, `GET_STATUS` điền đủ, `GET_BALANCE` | Test trước → code |
| 2 | Applet: `TOPUP` (từng kiểm tra, cộng tiền, biên nhận, gửi lại) | Test trước → code |
| 3 | Applet: `BEGIN_SESSION`, `GET_SESSION` | Test trước → code |
| 4 | Applet: `END_SESSION` (trừ, giới hạn số dư, hạng, gửi lại, `6A88`) + `GET_LAST_RECEIPT` | Test trước → code |
| 5 | Chạy lại trên JCIDE theo quickstart; đo dung lượng transaction | Người làm |
| 6 | Bridge: 7 API + lỗi `6A84`/`6A88` | Test trước → code |
| 7 | Server: dựng project, Flyway V1/V2, entity, chạy được với database test | Claude, người làm xác nhận |
| 8 | Server: `/the`, `/tram`, `/lenh-nap` | Test trước → code |
| 9 | Server: `/phien` + tính tiền + mức tối thiểu 50.000 | Test trước → code |
| 10 | Server: `/bien-nhan` + đối soát | Test trước → code |
| 11 | Web `/quay`: gửi thẻ lên server; mục Nạp tiền | Code → thử tay |
| 12 | Web `/tram`: 5 bước, cảnh báo, tự dừng, tốc độ mô phỏng | Code → thử tay |
| 13 | Web `/tram`: phiên dở, mất phản hồi, hủy phiên `TAO` | Code → thử tay |
| 14 | Chạy 8 tiêu chí "xong bước 1" (TK bước 1 mục 11); review; OpenSpec lưu trữ | Cả hai |

Hết mỗi bước: dừng, giải thích, chờ người làm xác nhận (nguyên tắc VIII).

## Rủi ro

| Rủi ro | Xử lý |
|---|---|
| Dùng `arrayCopyNonAtomic`/`arrayFillNonAtomic` trong transaction → không được hoàn tác | Trong transaction chỉ dùng `Util.arrayCopy` và gán trực tiếp; review riêng điểm này (research.md mục 2) |
| Ghi đè vùng `ram[64..80)` đang giữ khóa K khi dựng biên nhận | `Vi` có mảng RAM tạm riêng (research.md mục 3) |
| Transaction trên JCIDE nhỏ hơn ước lượng | Đo ở bước 5 bằng `JCSystem.getMaxCommitCapacity`/thử ghi; nếu thiếu thì gom biên nhận + chữ ký vào một mảng |
| Không có MySQL test khi chạy test server | `chay-test.ps1` báo rõ cần chạy `tao-database.sql` trước |
| Thời gian (hạn mốc 2: 14/12) | Ưu tiên P1 (bước 1–12); phiên dở (bước 13) làm sau cùng nếu thiếu giờ |
| Không thử tự động được "mất điện giữa transaction" | Review thứ tự ghi; test applet ném lỗi giữa chừng trên jCardSim nếu làm được (research.md mục 6) |

## Complexity Tracking

| Vi phạm | Vì sao cần | Cách đơn giản hơn bị loại vì |
|---|---|---|
| III: `TOPUP` chỉ cần PIN, chưa có chữ ký server; biên nhận chưa ký | Người làm chốt thứ tự: nghiệp vụ trước, RSA ở bước 2 (TK bước 1 mục 4.1). Định dạng lệnh và biên nhận đã chừa chỗ chữ ký nên bước 2 không phải đổi | Lệnh `NAP_THU` chỉ để test: phải viết rồi xóa, demo không có nút nạp. Số dư ban đầu lúc `ISSUE`: lệch thiết kế. **Hết hạn**: bước 2 mốc 3 |
| Thêm project thứ ba ngoài thẻ (`server\`) | Nguyên tắc I: nơi giữ dữ liệu và khóa ký không được thấy PIN (TK bước 1 mục 4.4) | Gộp vào `backend\`: vi phạm I |
| Java 17 thay vì 21 (mục Ràng buộc kỹ thuật) | Maven trên máy chạy JDK 17; `backend\` đã dùng 17 | Đổi JAVA_HOME của Maven: ngoài phạm vi, không lợi gì cho đồ án |
