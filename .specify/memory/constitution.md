<!--
Sync Impact Report
- Phiên bản: (mẫu trống) → 1.0.0
- Nguyên tắc: 8 nguyên tắc mới (I–VIII)
- Thêm mục: Ràng buộc kỹ thuật; Quy trình làm việc
- Bỏ mục: không
- Mẫu liên quan:
  - .specify/templates/plan-template.md: ✅ không cần sửa
  - .specify/templates/spec-template.md: ✅ không cần sửa
  - .specify/templates/tasks-template.md: ✅ đã sửa: test từ tùy chọn thành bắt buộc (nguyên tắc V)
- Việc còn lại: không
-->

# Hệ thống thẻ sạc xe điện thông minh Constitution

## Core Principles

### I. PIN và PUK chỉ đi trên tuyến web → bridge → thẻ

- PIN và PUK MUST chỉ đi qua web, `card-bridge` và thẻ. Backend MUST NOT nhận chúng.
- Ngoài thẻ, không phần mềm nào được lưu PIN/PUK hay ghi vào log. Ngoại lệ duy nhất: màn hình cấp
  thẻ hiện PIN tạm và PUK một lần để in.

Lý do: backend bị lộ thì PIN của mọi chủ thẻ vẫn an toàn.

### II. Khóa riêng không rời nơi sinh ra nó

- Thẻ MUST tự sinh cặp khóa RSA; applet MUST NOT có lệnh nào xuất khóa riêng hay khóa K.
- Khóa riêng ký lệnh MUST chỉ nằm ở backend; web và `card-bridge` MUST NOT giữ.

Lý do: chữ ký chỉ có giá trị khi không ai khác ký được thay.

### III. Thẻ tự quyết định về tiền

- Nạp tiền và nhập số dư (IMPORT) MUST có PIN và chữ ký server trên số ngẫu nhiên R của thẻ,
  R chỉ dùng một lần.
- Trừ tiền MUST có PIN. Thẻ MUST tự kiểm tra số dư.
- Mỗi giao dịch nạp hoặc sạc MUST sinh biên nhận do thẻ ký, với counter tăng dần.
- Một lệnh nạp hoặc một phiên sạc MUST NOT được tính tiền hai lần.

Lý do: không cần tin trạm sạc, và chủ thẻ không tự nạp được tiền.

### IV. Ghi tiền trọn vẹn

- Số dư, tổng chi tiêu, hạng, counter, phiên và biên nhận MUST được ghi trong một transaction.
- Thẻ MUST NOT trả chữ ký ra ngoài trước khi commit.

Lý do: rút thẻ giữa chừng không làm mất tiền hay sinh biên nhận sai.

### V. Viết test trước

- Test MUST được viết trước và chạy thấy hỏng, rồi mới viết code.
- Applet MUST qua test jCardSim, sau đó MUST được thử lại trên JCIDE.
- Không được báo "xong" khi chưa có kết quả chạy thật.

Lý do: lỗi tiền và lỗi mật mã khó thấy bằng mắt.

### VI. Theo giới hạn thật của thẻ

- Applet MUST dùng API Java Card 2.2.2 và MUST NOT dùng `int`.
- Đối tượng và mảng MUST được tạo một lần, trong constructor.
- Số đo thực tế trong bản thiết kế MUST được ưu tiên hơn suy đoán.

Lý do: thử nghiệm phần 0 cho thấy tạo lại đối tượng làm hết RAM.

### VII. Nhật ký chỉ thêm

- Nhật ký MUST NOT bị sửa hay xóa; tài khoản MySQL của ứng dụng MUST NOT có quyền `UPDATE`,
  `DELETE` trên bảng nhật ký.

Lý do: đề tài yêu cầu nhật ký không được chỉnh sửa.

### VIII. Từng bước và đơn giản

- Mỗi lần chỉ làm một phần nhỏ, giải thích rồi chờ người làm đồ án xác nhận mới sang phần sau.
- MUST báo trước và chờ đồng ý khi tạo hoặc sửa file, thư mục, database hay cài đặt.
- Chọn cách đơn giản nhất đáp ứng thiết kế. Phức tạp hơn MUST ghi lý do trong plan.

Lý do: người làm đồ án phải tự giải thích được toàn bộ code khi bảo vệ.

## Ràng buộc kỹ thuật

- Thẻ: JCIDE, Java Card 2.2.2. Ngoài thẻ: Java 21, Spring Boot 3, Angular, MySQL 8, chạy local.
- Mật mã: AES-128, SHA-256, RSA-1024 (PKCS#1 v1.5 tự ghép đệm). Báo cáo MUST nêu RSA-1024 yếu so
  với chuẩn hiện nay.
- Mật khẩu và khóa ký server MUST NOT nằm trong file được commit.
- Bảng APDU trong bản thiết kế là hợp đồng chung của applet và `card-bridge`; đổi MUST sửa cả hai.
- `docs/de-tai-the-sac-xe-dien (1).md` MUST NOT bị sửa.

## Quy trình làm việc

1. spec-kit lập kế hoạch từng phần: specify → clarify → plan → tasks.
2. Superpowers thực hiện: test trước, sửa lỗi có hệ thống, review trước khi chốt.
3. OpenSpec lưu trữ khi xong mỗi phần.
4. Commit và đẩy lên mạng chỉ khi người làm đồ án yêu cầu.

## Governance

- Constitution này đứng trên spec, plan và tasks. Chỗ nào mâu thuẫn thì sửa chỗ đó.
- Sửa constitution MUST được người làm đồ án đồng ý, kèm tăng phiên bản: MAJOR khi bỏ hoặc đổi nghĩa
  nguyên tắc, MINOR khi thêm, PATCH khi chỉnh câu chữ.
- Mỗi plan MUST có mục Constitution Check đối chiếu 8 nguyên tắc; mỗi lần review MUST kiểm tra lại.
- Chi tiết thiết kế: `docs/superpowers/specs/2026-11-29-the-sac-xe-dien-design.md`.

**Version**: 1.0.0 | **Ratified**: 2026-11-30 | **Last Amended**: 2026-11-30
