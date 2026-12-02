---
description: "Danh sách việc phần 1a: khung thẻ và phát hành thẻ"
---

# Tasks: Khung thẻ và phát hành thẻ (phần 1a)

**Input**: `specs/001-phat-hanh-the/` (spec, plan, research, data-model, contracts/apdu.md, quickstart)
**Tests**: bắt buộc (constitution, nguyên tắc V). Mỗi test phải chạy thấy **hỏng** trước khi viết code.
**Cách làm**: xong mỗi việc, giải thích cho người làm rồi mới sang việc sau (nguyên tắc VIII).

Định dạng: `[ID] [P?] [Story] Mô tả`. `[P]` = làm song song được. Đường dẫn tính từ `Card_Final/`.

## Phase 1: Setup

- [ ] T001 Người làm tạo project JCIDE tên `applet` trong `Card_Final/`: package `thesac`, AID `F0 45 56 43 41 52 44`; applet `TheSacApplet`, AID `F0 45 56 43 41 52 44 01`; Java Card 2.2.2. Kết quả: `applet/applet.jcproj`, `applet/src/thesac/TheSacApplet.java` (mẫu của JCIDE)
- [ ] T002 [P] Chép 6 jar jCardSim + ASM đã kiểm SHA-1 vào `applet-test/lib/`; tải `junit-platform-console-standalone-1.11.4.jar` từ Maven Central, đối chiếu SHA-1, đặt vào `applet-test/lib/`
- [ ] T003 Viết `applet-test/chay-test.ps1`: biên dịch `applet/src` và `applet-test/src` bằng JDK 21 (`--release 8`) rồi chạy JUnit console; in số test đạt / hỏng
- [ ] T004 Viết tiện ích test `applet-test/src/thesac/TheGia.java`: tạo thẻ jCardSim, cài applet với đúng AID, SELECT, gửi APDU (CLA, INS, dữ liệu, Le), trả về dữ liệu và SW; `cắmLại()` = reset thẻ rồi SELECT

**Checkpoint**: `chay-test.ps1` chạy được một test SELECT trả `9000`.

## Phase 2: Foundational

- [ ] T005 Viết `applet/src/thesac/Ma.java`: CLA `80`, INS `01` `02` `03`, mã trạng thái `00`–`04`, độ dài 25 / 154 / 128, SW dùng trong 1a
- [ ] T006 Test lỗi chung trong `applet-test/src/thesac/KhungTest.java`: CLA khác `80` → `6E00`; INS không có → `6D00`
- [ ] T007 Cho T006 đạt: `TheSacApplet.process()` kiểm CLA, `switch` theo INS, `default` → `6D00`; `install()` tạo applet và `register` với AID cài đặt
- [ ] T008 Viết `applet/src/thesac/MatMa.java`: trong constructor tạo SHA-256, AES-128 ECB, khóa AES tạm (`TYPE_AES_TRANSIENT_DESELECT`), `Cipher ALG_RSA_NOPAD`, `KeyPair ALG_RSA` 1024, khóa công khai server 1024, `RandomData`, mảng `ram` 128 byte `CLEAR_ON_DESELECT`
- [ ] T009 Viết `applet/src/thesac/QuanLyPin.java`: trong constructor tạo `OwnerPIN` PIN (5, 6), PUK (10, 12), `saltPin`, `saltPuk`, `hopPin`, `hopPuk` 16 byte mỗi mảng
- [ ] T010 `TheSacApplet` tạo một `MatMa`, một `QuanLyPin` trong constructor; chạy lại toàn bộ test

**Checkpoint**: applet cài được, mọi đối tượng tạo trong constructor, chưa có lệnh nào.

## Phase 3: User Story 1 — Xem trạng thái thẻ (P1)

**Mục tiêu**: hỏi trạng thái không cần PIN. **Kiểm độc lập**: thẻ trắng trả đủ 25 byte `00`.

- [ ] T011 [US1] Test trong `applet-test/src/thesac/TrangThaiTest.java`: thẻ trắng → 25 byte `00`, SW `9000` (kịch bản 1.1)
- [ ] T012 [US1] Cho T011 đạt: GET_STATUS trong `TheSacApplet.java`; trạng thái `00` thì trả toàn `00`, không đọc dữ liệu đã lưu (research, quyết định 6)

## Phase 4: User Story 2 — Phát hành thẻ (P1)

**Mục tiêu**: biến thẻ trắng thành thẻ của khách. **Kiểm độc lập**: phát hành rồi hỏi trạng thái.

- [ ] T013 [US2] Test từ chối trong `applet-test/src/thesac/PhatHanhTest.java`: thiếu / thừa byte → `6700`; mã thẻ sai (`EX000001`, `EV00000A`) → `6A80`; PIN `12345A` → `6A80`; PUK có chữ → `6A80`; sau mỗi lần thẻ vẫn trắng (kịch bản 2.3–2.5)
- [ ] T014 [US2] Cho T013 đạt: ISSUE trong `TheSacApplet.java` kiểm theo thứ tự trạng thái → độ dài → mã thẻ → chữ số; chưa ghi gì khi có lỗi (FR-004, FR-005)
- [ ] T015 [US2] Test thành công trong `PhatHanhTest.java`: ISSUE đúng → `9000`; GET_STATUS → `01 05 0A 00` + mã thẻ + 13 byte `00`; cắm lại thẻ, kết quả không đổi (kịch bản 2.1, 1.2, 1.3)
- [ ] T016 [US2] Cho T015 đạt: ghi mã thẻ, khóa server (số mũ 65537), đặt PIN, PUK trong `QuanLyPin.java`; sinh salt, K, bọc K bằng PIN và PUK (data-model, mục "Bọc khóa K"); sinh cặp RSA trong `MatMa.java`; **đổi trạng thái sau cùng**; xóa K, KPIN, KPUK khỏi `ram` và PIN, PUK khỏi bộ đệm APDU
- [ ] T017 [US2] Test trong `PhatHanhTest.java`: ISSUE lần hai → `6985`, trạng thái và mã thẻ không đổi; ISSUE lỗi rồi ISSUE đúng → thành công; vừa sai trạng thái vừa sai độ dài → `6985` (kịch bản 2.2, 2.6, edge case)

## Phase 5: User Story 3 — Lấy khóa công khai (P2)

**Mục tiêu**: quầy lấy khóa công khai của thẻ. **Kiểm độc lập**: phát hành rồi lấy khóa.

- [ ] T018 [US3] Test trong `applet-test/src/thesac/KhoaCongKhaiTest.java`: thẻ trắng → `6985`; sau ISSUE → 128 byte, bit cao bằng 1; lấy hai lần, kể cả sau cắm lại, giống nhau; hai thẻ khác nhau cho khóa khác nhau (kịch bản 3.1–3.4)
- [ ] T019 [US3] Cho T018 đạt: GET_PUBKEY trong `TheSacApplet.java`, trả modulus từ `MatMa.java`
- [ ] T020 [US3] Test trong `KhoaCongKhaiTest.java`: một chữ ký do JDK tạo bằng khóa riêng khác thì không khớp khóa công khai của thẻ; khóa công khai đọc được bằng `KeyFactory` của JDK (chuẩn bị cho đối soát)

## Phase 6: Polish

- [ ] T021 [P] Test trong `KhungTest.java`: quét mọi INS `00`–`FF` với CLA `80`; ngoài `01`, `02`, `03` đều `6D00` — không có lệnh lộ bí mật (FR-010)
- [ ] T022 [P] Rà `applet/src/thesac/*.java`: không có `int`, không `new` ngoài constructor, đối tượng mật mã tạo một lần; dữ liệu vào `MODE_ENCRYPT` ở vị trí ≥ 1
- [ ] T023 Viết lại lệnh trong `specs/001-phat-hanh-the/quickstart.md` dạng **cách nhau từng byte** để dán vào JCIDE không hỏng
- [ ] T024 Người làm Build `applet` trong JCIDE (0 lỗi), chạy quickstart, bấm giờ ISSUE; ghi kết quả J1, J4 vào `research.md`
- [ ] T025 Review code (superpowers:requesting-code-review), sửa nếu cần, chạy lại toàn bộ test
- [ ] T026 Giải thích toàn bộ phần 1a cho người làm; người làm tự giải thích được từng byte của GET_STATUS và các bước ISSUE (SC-004)

## Dependencies

```text
Phase 1 → Phase 2 → US1 (T011–T012) → US2 (T013–T017) → US3 (T018–T020) → Phase 6
```

- US2 dùng GET_STATUS của US1 để kiểm kết quả; US3 cần thẻ đã phát hành.
- Trong mỗi story: test → thấy hỏng → code → đạt.

## Parallel

- T002 làm song song với T001 (khác thư mục).
- T021 và T022 làm song song.
- Ngoài ra làm tuần tự, vì người làm muốn nắm từng bước.

## Implementation Strategy

1. Setup + Foundational: chạy được test rỗng.
2. US1: thẻ trắng trả lời trạng thái → dừng, giải thích.
3. US2: phát hành → dừng, giải thích.
4. US3: khóa công khai → dừng, giải thích.
5. Chạy lại trên JCIDE, review, đóng phần 1a bằng OpenSpec.
