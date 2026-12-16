# Feature Specification: Ví, nạp tiền (chưa ký), phiên sạc và lưu trữ phía server (mốc 3 – bước 1)

**Feature Branch**: không tạo nhánh, làm trên `main` (như 001)
**Created**: 2026-12-08
**Status**: Draft
**Input**: "Mốc 3 bước 1: ví, nạp tiền (tạm chưa chữ ký), phiên sạc và MySQL. Làm đúng theo thiết kế đã duyệt
`docs/superpowers/specs/2026-12-08-moc-3-buoc-1-vi-phien-sac-design.md`" (gọi tắt **TK bước 1**; thiết kế
tổng `2026-11-29-the-sac-xe-dien-design.md` gọi tắt **TK tổng**).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Nạp tiền vào thẻ tại quầy (Priority: P1)

Khách đưa tiền mặt (hoặc chuyển khoản QR, nhân viên bấm xác nhận). Nhân viên nhập số tiền, khách nhập PIN,
thẻ cộng tiền và xuất biên nhận; server ghi nhận và cho thấy số dư mới.

**Why this priority**: Không có tiền thì không sạc được; mọi câu chuyện khác cần bước này.

**Independent Test**: Phát hành thẻ, đổi PIN, nạp 500.000 đ, xem số dư trên thẻ và trên server.

**Acceptance Scenarios**:

1. **Given** thẻ HOAT_DONG số dư 0, **When** nạp 500.000 đ với PIN đúng, **Then** thẻ có số dư 500.000,
   counter tăng 1, biên nhận loại nạp; server ghi số dư 500.000 và biên nhận `HOP_LE`.
2. **Given** chưa nhập PIN, **When** nạp, **Then** bị từ chối (`6982`), số dư không đổi.
3. **Given** số dư 49.900.000, **When** nạp 200.000, **Then** bị từ chối (`6A84`): vượt mức tối đa 50.000.000.
4. **Given** vừa nạp xong lệnh số N, **When** gửi lại đúng lệnh N, **Then** thẻ trả lại biên nhận cũ,
   **không cộng lần hai**.
5. **Given** thẻ đã nhận lệnh N, **When** gửi lệnh có số nhỏ hơn N, hoặc số tiền 0, **Then** `6A80`.
6. **Given** thẻ đang có phiên sạc, **When** nạp, **Then** `6985`.
7. **Given** số dư bất kỳ, **When** khách xem ví (có PIN), **Then** thấy số dư, tổng chi tiêu, hạng.

---

### User Story 2 - Sạc xe tại trạm (Priority: P1)

Khách cắm thẻ ở trạm, nhập PIN, thấy ảnh của mình, số dư, hạng; bấm bắt đầu. Màn hình hiện kWh, số tiền,
số dư còn lại theo thời gian thực. Khách bấm dừng; thẻ trừ tiền, xuất biên nhận, server ghi nhận.

**Why this priority**: Là nghiệp vụ chính của đề tài.

**Independent Test**: Với thẻ đã nạp 500.000 đ, sạc một lúc rồi dừng; đối chiếu số tiền với
Wh × giá × (100 − % giảm) và số dư trên thẻ, trên server.

**Acceptance Scenarios**:

1. **Given** thẻ có ≥ 50.000 đ, không có phiên, **When** bắt đầu sạc, **Then** thẻ ghi phiên (mã phiên,
   mã trạm, thời điểm), không đổi tiền.
2. **Given** đang sạc, **When** khách bấm dừng ở X Wh, **Then** thẻ trừ đúng
   ⌊X × giá ÷ 1000 × (100 − % giảm) ÷ 100⌋ đ, tổng chi tiêu tăng bấy nhiêu, counter tăng 1, phiên đóng;
   server ghi biên nhận `HOP_LE`.
3. **Given** giá điện đổi giữa phiên, **When** kết thúc, **Then** vẫn tính theo giá lúc bắt đầu.
4. **Given** thẻ đã có phiên, **When** bắt đầu phiên khác, **Then** `6985`.
5. **Given** chưa nhập PIN, **When** bắt đầu hoặc kết thúc phiên, **Then** `6982`.
6. **Given** đang sạc, **When** kết thúc với mã phiên khác phiên đang mở, **Then** `6A80`, không trừ tiền.
7. **Given** thẻ ở trạng thái KHOA mà còn phiên dở, **When** kết thúc phiên, **Then** vẫn kết thúc được.

---

### User Story 3 - Không để tiền sạc vượt số dư (Priority: P1)

Khách phải có đủ tiền mới được sạc, được cảnh báo khi sắp hết, và phiên tự dừng trước khi tiêu quá số dư.

**Why this priority**: Người làm đồ án chốt: phải chặn trước, không để thẻ phải xử lý "tiền vượt số dư".

**Independent Test**: Thẻ có 40.000 đ thử bắt đầu sạc; thẻ có 60.000 đ sạc liên tục cho tới khi tự dừng.

**Acceptance Scenarios**:

1. **Given** số dư dưới 50.000 đ, **When** khách muốn bắt đầu sạc, **Then** trạm không cho bắt đầu, báo
   "Số dư dưới 50.000 đ, vui lòng nạp tiền tại quầy"; server cũng từ chối nếu bị gọi thẳng.
2. **Given** đang sạc, **When** số dư còn lại dưới 20.000 đ, **Then** trạm hiện cảnh báo "Sắp hết tiền".
3. **Given** đang sạc, **When** lần tăng Wh kế tiếp làm chi phí vượt số dư, **Then** phiên tự dừng ở mức
   Wh lớn nhất còn đủ tiền, báo "Đã dừng vì hết số dư"; số dư sau không âm.
4. **Given** (do lỗi hoặc can thiệp) số tiền gửi xuống thẻ lớn hơn số dư, **When** kết thúc phiên,
   **Then** thẻ chỉ trừ đúng bằng số dư, phiên vẫn đóng; server đánh dấu biên nhận `CAN_XEM`.

---

### User Story 4 - Không trừ tiền hai lần khi mất kết nối (Priority: P2)

Mất kết nối giữa phiên hoặc mất câu trả lời: cắm lại thẻ thì hoàn tất được, không bị trừ hay cộng hai lần.

**Why this priority**: TK tổng coi "một phiên bị trừ hai lần" là thất bại dù chương trình chạy được.

**Independent Test**: Ngắt kết nối phía phần mềm (không dừng thẻ mô phỏng) giữa phiên, cắm lại, hoàn tất.

**Acceptance Scenarios**:

1. **Given** thẻ còn phiên dở, **When** cắm vào trạm, **Then** trạm phát hiện và cho kết thúc phiên đó
   (nhập PIN): dùng Wh trạm còn giữ; nếu không còn thì dùng Wh cuối server đã nhận; server không biết
   phiên thì kết thúc 0 Wh, 0 đ và biên nhận `CAN_XEM`.
2. **Given** phiên vừa kết thúc, **When** gửi lại lệnh kết thúc cùng mã phiên, **Then** thẻ trả lại biên
   nhận cũ, không trừ lần hai.
3. **Given** sau phiên đó đã có giao dịch khác (biên nhận gần nhất đã thay), **When** gửi lại lệnh kết thúc
   hoặc lệnh nạp cũ, **Then** thẻ từ chối (`6A88`), không cộng/trừ; biên nhận cũ đã nằm trên server.
4. **Given** server đã tạo phiên mà thẻ chưa bắt đầu, **When** lần cắm thẻ sau thẻ không có phiên đó,
   **Then** phiên trên server bị hủy.
5. **Given** biên nhận đã gửi lên server, **When** gửi lại đúng biên nhận đó, **Then** server trả `DA_NHAN`,
   không tính lần hai.
6. **Given** mất câu trả lời của lệnh kết thúc, **When** đọc biên nhận gần nhất trên thẻ, **Then** lấy lại được
   biên nhận và gửi server.

---

### User Story 5 - Hạng thành viên (Priority: P2)

Tổng chi tiêu khi sạc đạt 2.000.000 đ thì lên Silver (giảm 5%), 5.000.000 đ thì Gold (giảm 10%).
Không hạ hạng. Nạp tiền không tính vào tổng chi tiêu.

**Why this priority**: Có trong đề, nhưng phụ thuộc US2.

**Independent Test**: Dùng tốc độ mô phỏng nhanh, sạc cho tổng chi vượt 2.000.000, phiên sau được giảm 5%.

**Acceptance Scenarios**:

1. **Given** tổng chi 1.990.000, **When** kết thúc phiên 20.000 đ, **Then** hạng thành Silver ngay trong lệnh đó.
2. **Given** hạng Silver, **When** bắt đầu phiên mới, **Then** server chốt giảm 5% cho phiên.
3. **Given** tổng chi vượt 5.000.000, **When** kết thúc phiên, **Then** hạng Gold.
4. **Given** nạp tiền bất kỳ, **Then** tổng chi tiêu và hạng không đổi.

---

### User Story 6 - Server ghi nhận thẻ và đối soát biên nhận (Priority: P2)

Thẻ phát hành tại quầy được ghi vào server. Mọi biên nhận thẻ xuất ra được server lưu, đối chiếu và cập nhật
bản sao số dư.

**Why this priority**: Cần cho nạp và sạc ở phía server; đối soát đầy đủ (chữ ký) để bước 2.

**Independent Test**: Phát hành thẻ, nạp, sạc; xem dữ liệu thẻ và biên nhận trên server; gửi biên nhận trùng
và biên nhận lệch.

**Acceptance Scenarios**:

1. **Given** thẻ vừa phát hành, **When** quầy hoàn tất, **Then** server có thẻ, khóa công khai và hồ sơ chủ
   thẻ; server lỗi thì quầy có nút gửi lại mà không phát hành lại thẻ.
2. **Given** biên nhận đúng, **When** server nhận, **Then** `HOP_LE`, số dư, tổng chi, hạng, counter của thẻ
   trên server theo biên nhận.
3. **Given** biên nhận cùng counter nhưng khác nội dung với cái đã có, **Then** `CAN_XEM`, không tính.
4. **Given** biên nhận có số tiền khác số server đã tính, hoặc của lệnh/phiên đã hủy, **Then** vẫn cập nhật
   số dư theo thẻ nhưng đánh dấu `CAN_XEM` kèm lý do.
5. **Given** counter nhảy cóc, **Then** server ghi chú các counter bị thiếu; biên nhận đến muộn chỉ lấp chỗ
   thiếu, không ghi đè số dư mới hơn.

### Edge Cases

- Thẻ nhận lệnh xong nhưng trạm mất câu trả lời rồi định hủy lệnh/phiên trên server: trạm phải đọc thẻ
  trước; thẻ đã nhận thì không hủy mà đi tiếp.
- Mất điện giữa lúc thẻ ghi tiền: hoặc mọi thay đổi (số dư, counter, phiên, biên nhận) đều có, hoặc không
  có gì (một transaction).
- Vừa sai trạng thái vừa thiếu PIN vừa sai độ dài: báo theo thứ tự trạng thái → PIN → độ dài.
- Rút thẻ (bỏ chọn ứng dụng) giữa chừng: phải nhập lại PIN; dữ liệu không hỏng.
- Lệnh nạp cũ còn dở khi tạo lệnh mới cho cùng thẻ: lệnh cũ tự hủy.
- Thẻ phát hành trước bước này: phải phát hành lại.

## Requirements *(mandatory)*

### Functional Requirements

**Thẻ**

- **FR-001**: Thẻ MUST giữ số dư, tổng chi tiêu (4 byte không dấu mỗi số), hạng, counter, mã lệnh nạp gần
  nhất, phiên (cờ, mã phiên, mã trạm, thời điểm), mã phiên đã kết thúc gần nhất, biên nhận gần nhất 46 byte
  và 128 byte chỗ chữ ký (bước này luôn 0).
- **FR-002**: Thẻ MUST có các lệnh `GET_BALANCE` (30), `TOPUP` (32), `BEGIN_SESSION` (40), `END_SESSION` (41),
  `GET_SESSION` (42), `GET_LAST_RECEIPT` (43) với dữ liệu, điều kiện và thứ tự kiểm tra đúng TK bước 1 mục 6.2.
- **FR-003**: Chưa qua hết kiểm tra thì thẻ MUST NOT ghi gì.
- **FR-004**: Mọi thay đổi của một lệnh tiền MUST nằm trong một transaction; biên nhận MUST chỉ được trả ra
  sau khi transaction xong.
- **FR-005**: `TOPUP` bước này MUST chỉ cần PIN; MUST ghi rõ trong code là tạm, bước 2 thêm chữ ký server.
- **FR-006**: Số dư MUST NOT vượt 50.000.000 đ (`6A84`) và MUST NOT âm.
- **FR-007**: `END_SESSION` MUST trừ tối đa bằng số dư (lưới an toàn cuối).
- **FR-008**: Gửi lại cùng mã lệnh / mã phiên vừa làm MUST trả lại biên nhận cũ, không đổi tiền; nếu biên
  nhận gần nhất đã thay MUST trả `6A88`, không đổi tiền.
- **FR-009**: Thẻ MUST tự nâng hạng trong `END_SESSION` theo ngưỡng 2.000.000 / 5.000.000, không hạ.
- **FR-010**: `GET_STATUS` MUST điền đủ hạng, cờ phiên, counter, mã lệnh nạp gần nhất (bố cục 25 byte không đổi).
- **FR-011**: Thẻ MUST NOT tính giá điện.

**Bridge (chương trình cầu nối thẻ)**

- **FR-012**: Bridge MUST có một lời gọi cho mỗi lệnh mới, điền thời điểm, đổi mã lỗi thành câu tiếng Việt
  (`6A84` theo ngữ cảnh lệnh; thêm `6A88`); MUST NOT tính tiền hay lưu dữ liệu.

**Server (chương trình nghiệp vụ mới)**

- **FR-013**: Server MUST NOT nhận hoặc lưu PIN/PUK; MUST là chương trình riêng với bridge.
- **FR-014**: Server MUST lưu chủ thẻ, thẻ, trạm, bảng giá, phiên sạc, lệnh nạp, biên nhận (TK bước 1 mục 8.3).
- **FR-015**: Server MUST tính tiền sạc = ⌊Wh × giá/kWh ÷ 1000 × (100 − % giảm) ÷ 100⌋; giá và % giảm chốt
  lúc tạo phiên; % giảm theo hạng server tự tính, không tin hạng do trạm gửi.
- **FR-016**: Server MUST từ chối tạo phiên khi số dư < 50.000 đ (mức cấu hình được), thẻ lạ, hoặc thẻ còn
  phiên chưa xong; MUST giới hạn số tiền cuối ≤ số dư nó biết.
- **FR-017**: Server MUST đối soát biên nhận theo TK bước 1 mục 8.5 (`HOP_LE`, `DA_NHAN`, `CAN_XEM`).
- **FR-018**: Mã phiên MUST ngẫu nhiên, khác 0; mã lệnh nạp MUST tăng dần.

**Web**

- **FR-019**: Quầy MUST gửi thẻ vừa phát hành lên server và có mục "Nạp tiền" (tiền mặt, QR mô phỏng).
- **FR-020**: Trạm MUST có luồng cắm thẻ → PIN (ảnh, số dư, hạng) → bắt đầu → đang sạc → kết thúc →
  biên nhận, phát hiện phiên dở, và các chặn/cảnh báo ở US3; có chọn tốc độ mô phỏng.
- **FR-021**: Trước mỗi lệnh tiền, web MUST gửi biên nhận gần nhất của thẻ lên server.

**Quy trình**

- **FR-022**: Test MUST viết trước code và chạy thấy hỏng trước (constitution, nguyên tắc V).

### Key Entities

- **Ví trên thẻ**: số dư, tổng chi tiêu, hạng, counter, mã lệnh nạp gần nhất.
- **Phiên trên thẻ**: cờ, mã phiên, mã trạm, thời điểm bắt đầu; mã phiên đã kết thúc gần nhất.
- **Biên nhận (46 byte)**: phiên bản | loại (nạp/sạc) | mã thẻ | counter | mã tham chiếu | mã trạm | số tiền |
  Wh | số dư sau | tổng chi tiêu | thời điểm; kèm 128 byte chữ ký (bước 2).
- **Chủ thẻ, Thẻ (bản sao server), Trạm, Bảng giá, Phiên sạc, Lệnh nạp, Biên nhận (server)**: TK bước 1 mục 8.3.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% kịch bản nghiệm thu trên đạt trên thẻ mô phỏng hằng ngày; các lệnh thẻ mới chạy lại được
  trên JCIDE với cùng kết quả.
- **SC-002**: Qua mọi kịch bản gửi lại, mất kết nối, cắm lại: 0 lần trừ hoặc cộng tiền hai lần.
- **SC-003**: Sau mỗi giao dịch hợp lệ, số dư trên thẻ và bản sao trên server khớp nhau 100%.
- **SC-004**: Không có phiên nào kết thúc với số dư âm; không phiên nào bắt đầu với số dư dưới 50.000 đ.
- **SC-005**: Một lần nạp tại quầy hoàn tất trong 1 phút; từ cắm thẻ đến bắt đầu sạc dưới 30 giây.
- **SC-006**: Dữ liệu ghi trong một lệnh tiền dưới giới hạn transaction của thẻ, còn đủ chỗ cho 128 byte chữ ký
  ở bước 2 (đo trên JCIDE).
- **SC-007**: Người làm đồ án tự giải thích được từng bước nạp, sạc, chống trừ hai lần và từng byte của biên nhận.

## Assumptions

- Mọi lựa chọn trong TK bước 1 đã duyệt là hợp đồng của đặc tả này; chi tiết byte, API, bảng nằm ở đó và ở
  plan/contracts.
- Bước này chạy trên một máy: web, bridge (cổng 8090), server (cổng 8080), cơ sở dữ liệu, thẻ mô phỏng.
- Chưa có đăng nhập/phân quyền; trạm là một trạm mẫu cố định.
- Thời điểm do bridge lấy từ đồng hồ máy (giây Unix); thẻ không có đồng hồ.
- Mã lệnh nạp và mã phiên 8 byte đi qua web dạng chuỗi số để không mất chính xác.
- Tạm chấp nhận: `TOPUP` chưa có chữ ký nên chủ thẻ tự nạp được; bước 2 khắc phục.

Ngoài phạm vi: chữ ký RSA, `GET_CHALLENGE`, kiểm chữ ký (bước 2); AES hồ sơ/ảnh (bước 3); `LOCK`, `UNLOCK`,
`REVOKE`, `IMPORT`, cấp lại; đăng nhập, nhật ký, danh sách đen, trang admin; bản sao ảnh trên server.

Phụ thuộc: MySQL 8.0 trên máy (đang chạy); tài khoản `root` để chạy script tạo database một lần.
