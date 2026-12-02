# Implementation Plan: Khung thẻ và phát hành thẻ (phần 1a)

**Branch**: `main` (không tạo nhánh) | **Date**: 2026-12-01 | **Spec**: [spec.md](./spec.md)
**Input**: `specs/001-phat-hanh-the/spec.md`

**Ghi chú**: viết theo mẫu spec-kit, không chạy `setup-plan.ps1` (script đòi nhánh riêng) và không tạo
`CLAUDE.md` (constitution đã đủ).

## Summary

Viết applet `TheSacApplet` với 3 lệnh: hỏi trạng thái, phát hành, lấy khóa công khai. Test tự động bằng
jCardSim, sau đó chạy lại bằng tay trên JCIDE. Trước khi viết applet, đo trên JCIDE những điều còn chưa biết.

## Technical Context

**Language/Version**: Java Card 2.2.2 (applet); JDK 21 để biên dịch và chạy test
**Primary Dependencies**: jCardSim 3.0.6.0 + ASM 7.2 (chỉ cho test); JUnit console standalone 1.11.4
**Storage**: bộ nhớ lâu dài của thẻ
**Testing**: JUnit 5 + jCardSim; chạy lại trên JCIDE bằng `/send`
**Target Platform**: JCIDE `Simulator:Default`; jCardSim
**Project Type**: applet Java Card + project test riêng
**Performance Goals**: phát hành một thẻ ≤ 10 giây (chưa đo trên JCIDE)
**Constraints**: không dùng `int` trong applet; tạo đối tượng một lần trong constructor; RAM còn khoảng
1.498 byte; transaction ≤ 512 byte
**Scale/Scope**: 3 lệnh, 4 file applet, 13 kịch bản nghiệm thu

## Constitution Check

| Nguyên tắc | Phần 1a | Đạt |
|---|---|:-:|
| I. PIN/PUK chỉ đi web → bridge → thẻ | Thẻ nhận PIN/PUK qua ISSUE, không trả ra; xóa khỏi bộ đệm APDU sau khi dùng | ✅ |
| II. Khóa riêng không rời nơi sinh | Thẻ tự sinh; không có lệnh xuất khóa riêng, K | ✅ |
| III. Thẻ tự quyết định về tiền | Chưa có lệnh tiền | – |
| IV. Ghi tiền trọn vẹn | Chưa có lệnh tiền; trạng thái phát hành ghi sau cùng | – |
| V. Viết test trước | Mỗi lệnh: test → thấy hỏng → code → đạt → chạy lại trên JCIDE | ✅ |
| VI. Theo giới hạn thật của thẻ | Không `int`; đối tượng tạo trong constructor; đo trước trên JCIDE | ✅ |
| VII. Nhật ký chỉ thêm | Thuộc backend | – |
| VIII. Từng bước, đơn giản | Làm lần lượt từng lệnh, dừng giải thích sau mỗi lệnh | ✅ |

Kiểm tra lại sau khi thiết kế: không có vi phạm.

## Project Structure

### Documentation (this feature)

```text
specs/001-phat-hanh-the/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/apdu.md
└── tasks.md            # bước sau
```

### Source Code (repository root)

```text
applet/                        # project JCIDE, tên "applet"
└── src/thesac/
    ├── TheSacApplet.java      # nhận lệnh, kiểm tra CLA/INS, chuyển xử lý
    ├── Ma.java                # hằng số: INS, SW, trạng thái, độ dài
    ├── MatMa.java             # SHA-256, AES, RSA, số ngẫu nhiên
    └── QuanLyPin.java         # PIN, PUK, salt, K đã bọc

applet-test/                   # không nằm trong project JCIDE
├── lib/                       # jar của jCardSim, ASM, JUnit
├── src/thesac/                # TheGia (tiện ích), TrangThaiTest, PhatHanhTest, KhoaCongKhaiTest
└── chay-test.ps1              # biên dịch và chạy test
```

**Structure Decision**: tách `applet-test` khỏi `applet` để JCIDE không biên dịch nhầm code test. Cả hai dùng
chung các file trong `applet/src`.

## Thứ tự làm

| Bước | Việc | Ai chạy |
|---|---|---|
| 0 | Đo trên JCIDE (research.md, mục "Còn phải đo") | Người làm gõ `/send` |
| 1 | Dựng project `applet`, `applet-test`; chạy được một test rỗng | Claude, người làm mở JCIDE |
| 2 | GET_STATUS trên thẻ trắng | Test trước → code |
| 3 | ISSUE: từng kiểm tra, rồi phát hành thành công | Test trước → code |
| 4 | GET_PUBKEY | Test trước → code |
| 5 | Chạy lại trên JCIDE theo quickstart.md; đo thời gian ISSUE | Người làm |
| 6 | Review, giải thích, lưu trữ bằng OpenSpec | Cả hai |

## Rủi ro

| Rủi ro | Xử lý |
|---|---|
| Bộ đệm APDU của JCIDE nhỏ hơn 159 byte | Nhận từng đoạn bằng `receiveBytes` vào vùng lưu tạm |
| Thiếu RAM trên JCIDE | Dùng chung bộ đệm; bỏ băm ảnh trên thẻ (theo thiết kế) |
| jCardSim dễ tính hơn thẻ | Bước 5 bắt buộc; trình chuyển đổi của JCIDE bắt lỗi dùng `int` |
| Không thử tự động được "mất điện giữa ISSUE" | Review thứ tự ghi; xem research.md, mục 7 |
