# Feature Specification: Khung thẻ và phát hành thẻ (phần 1a)

**Feature Branch**: không tạo nhánh, làm trên `main` (người làm chọn)
**Created**: 2026-11-30
**Status**: Draft
**Input**: Phần 1a của bản thiết kế: `GET_STATUS`, `ISSUE`, `GET_PUBKEY`; các lựa chọn 1–9 đã chốt với người làm.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Xem trạng thái thẻ (Priority: P1)

Nhân viên đưa thẻ vào đầu đọc. Phần mềm biết ngay thẻ trắng hay đã phát hành, mà không cần PIN.

**Why this priority**: Mọi thao tác khác đều phải biết trạng thái thẻ trước.

**Independent Test**: Hỏi trạng thái một thẻ trắng và đối chiếu từng trường.

**Acceptance Scenarios**:

1. **Given** thẻ trắng, **When** hỏi trạng thái, **Then** thẻ báo CHUA_PHAT_HANH, mọi trường khác bằng 0.
2. **Given** thẻ vừa phát hành với mã `EV000001`, **When** hỏi trạng thái, **Then** thẻ báo CHO_DOI_PIN,
   còn 5 lần PIN, 10 lần PUK, hạng Standard, đúng mã thẻ, không có phiên, counter 0, mã lệnh nạp 0.
3. **Given** thẻ đã phát hành, **When** rút ra rồi cắm lại và hỏi trạng thái, **Then** kết quả không đổi.

---

### User Story 2 - Phát hành thẻ (Priority: P1)

Nhân viên quầy biến thẻ trắng thành thẻ của một khách: đưa vào mã thẻ, khóa công khai của server, PIN tạm
và PUK. Thẻ tự sinh khóa của riêng mình.

**Why this priority**: Không phát hành thì không dùng được chức năng nào khác.

**Independent Test**: Phát hành thẻ trắng rồi hỏi trạng thái (User Story 1).

**Acceptance Scenarios**:

1. **Given** thẻ trắng, **When** phát hành với dữ liệu đúng, **Then** thành công và thẻ ở CHO_DOI_PIN.
2. **Given** thẻ đã phát hành, **When** phát hành lần nữa, **Then** bị từ chối (`6985`); trạng thái, mã thẻ
   và khóa công khai của thẻ không đổi.
3. **Given** thẻ trắng, **When** dữ liệu thiếu hoặc thừa byte, **Then** bị từ chối (`6700`), thẻ vẫn trắng.
4. **Given** thẻ trắng, **When** mã thẻ không phải `EV` + 6 chữ số, **Then** `6A80`, thẻ vẫn trắng.
5. **Given** thẻ trắng, **When** PIN tạm hoặc PUK có ký tự không phải chữ số, **Then** `6A80`, thẻ vẫn trắng.
6. **Given** lần phát hành trước bị từ chối, **When** phát hành lại với dữ liệu đúng, **Then** thành công.

---

### User Story 3 - Lấy khóa công khai của thẻ (Priority: P2)

Quầy lấy khóa công khai do thẻ sinh ra để gửi server, dùng kiểm tra biên nhận sau này.

**Why this priority**: Cần cho đối soát, nhưng phải phát hành trước.

**Independent Test**: Phát hành rồi lấy khóa; kiểm tra độ dài và tính ổn định.

**Acceptance Scenarios**:

1. **Given** thẻ đã phát hành, **When** lấy khóa công khai, **Then** nhận đúng 128 byte, bit cao nhất bằng 1.
2. **Given** thẻ đã phát hành, **When** lấy hai lần, kể cả sau khi cắm lại, **Then** hai kết quả giống nhau.
3. **Given** hai thẻ khác nhau, **When** lấy khóa công khai, **Then** hai kết quả khác nhau.
4. **Given** thẻ trắng, **When** lấy khóa công khai, **Then** bị từ chối (`6985`).

### Edge Cases

- Mất điện giữa lúc phát hành: thẻ vẫn là thẻ trắng và phát hành lại được, vì trạng thái đổi sau cùng.
- Vừa sai trạng thái vừa sai độ dài: báo lỗi trạng thái trước (thứ tự ở FR-004).
- Lệnh không có trong danh sách: `6D00`. Sai nhóm lệnh (CLA): `6E00`.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Thẻ MUST cho hỏi trạng thái ở mọi trạng thái, không cần PIN.
- **FR-002**: Câu trả lời trạng thái MUST dài 25 byte, đúng bố cục ở mục Assumptions.
- **FR-003**: Thẻ MUST chỉ cho phát hành khi đang CHUA_PHAT_HANH.
- **FR-004**: Khi phát hành, thẻ MUST kiểm tra theo thứ tự: trạng thái (`6985`) → đủ 154 byte (`6700`) →
  mã thẻ là `EV` + 6 chữ số (`6A80`) → PIN tạm 6 chữ số và PUK 12 chữ số (`6A80`).
- **FR-005**: Chưa qua hết kiểm tra thì thẻ MUST NOT ghi dữ liệu nào.
- **FR-006**: Khi phát hành, thẻ MUST tự sinh khóa K, salt và cặp khóa RSA; MUST bọc K bằng PIN và bằng PUK.
- **FR-007**: Thẻ MUST đặt giới hạn thử 5 lần cho PIN và 10 lần cho PUK.
- **FR-008**: Việc chuyển sang CHO_DOI_PIN MUST là bước ghi cuối cùng của phát hành.
- **FR-009**: Thẻ MUST cho lấy khóa công khai (128 byte) khi đã phát hành, từ chối `6985` khi chưa.
- **FR-010**: Thẻ MUST NOT có lệnh nào trả ra PIN, PUK, khóa K hoặc khóa riêng.
- **FR-011**: Test MUST được viết trước code và chạy thấy hỏng trước (constitution, nguyên tắc V).

### Key Entities

- **Thẻ**: trạng thái, mã thẻ, số lần thử PIN/PUK, hạng, cờ phiên, counter, mã lệnh nạp gần nhất.
- **Bí mật trên thẻ**: PIN, PUK, khóa K (lưu dạng đã bọc), khóa riêng RSA.
- **Khóa công khai**: của thẻ (đưa ra ngoài), của server (nạp vào lúc phát hành).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% kịch bản nghiệm thu ở trên đạt trên thẻ mô phỏng dùng hằng ngày.
- **SC-002**: Chuỗi trạng thái → phát hành → trạng thái → lấy khóa chạy lại được trên JCIDE, cùng kết quả
  (trừ khóa, vì sinh ngẫu nhiên).
- **SC-003**: Phát hành một thẻ mất không quá 10 giây khi demo.
- **SC-004**: Người làm đồ án tự giải thích được từng bước phát hành và từng byte của câu trả lời trạng thái.

## Assumptions

Các điểm đã chốt, là hợp đồng giữa thẻ và phần mềm ngoài thẻ:

- **AID**: package `F0 45 56 43 41 52 44`, applet `F0 45 56 43 41 52 44 01`.
- **Nhóm lệnh** CLA `80`: GET_STATUS `01`, ISSUE `02`, GET_PUBKEY `03`. P1, P2 không dùng.
- **Mã trạng thái**: `00` CHUA_PHAT_HANH, `01` CHO_DOI_PIN, `02` HOAT_DONG, `03` KHOA, `04` KHOA_HAN.
- **Dữ liệu ISSUE (154 byte)**: mã thẻ 8 | khóa công khai server (modulus) 128 | PIN tạm 6 | PUK 12.
- **Trả lời GET_STATUS (25 byte)**: trạng thái 1 | lần PIN 1 | lần PUK 1 | hạng 1 | mã thẻ 8 | cờ phiên 1 |
  counter 4 | mã lệnh nạp gần nhất 8. Số nhiều byte theo thứ tự big-endian.
- Mã thẻ là 8 ký tự ASCII do backend cấp theo thứ tự. PIN tạm do bridge sinh ngẫu nhiên cho từng thẻ.
- Số mũ công khai RSA cố định 65537. Thẻ không kiểm tra khóa server đưa vào; quầy chịu trách nhiệm.
- `ISSUE` không cần chữ ký server, vì thẻ trắng chưa có khóa server; dựa vào việc phát hành tại quầy.
- Đặt tên (project `applet`, package `thesac`, class `TheSacApplet`), chia nhiều file, tên trong code bằng
  tiếng Việt không dấu: đã chốt, chi tiết ghi ở plan.

Ngoài phạm vi 1a: xác thực, đổi PIN, PUK (1b); hồ sơ, ảnh (1c); ví (1d); phiên sạc, biên nhận (1e);
khóa, thu hồi, cấp lại (1f).

Phụ thuộc: trước khi code cần kiểm chứng thẻ mô phỏng hằng ngày (jCardSim) có đủ thuật toán, thẻ kiểm tra
được chữ ký server, và đủ RAM (mục 2 của bản thiết kế).
