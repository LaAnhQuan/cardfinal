# Research: mốc 3 – bước 1

Không còn mục "NEEDS CLARIFICATION" từ spec: mọi lựa chọn nghiệp vụ đã chốt trong TK bước 1. File này ghi các
quyết định kỹ thuật khi làm, và những điều còn phải đo.

## 1. Flyway với MySQL 8 trên Spring Boot 3.5

- **Decision**: dùng `flyway-core` + `flyway-mysql` (phiên bản do Spring Boot quản lý). Hibernate
  `ddl-auto=validate`: chỉ kiểm bảng khớp entity, không tự tạo/sửa.
- **Rationale**: từ Flyway 10, hỗ trợ MySQL tách thành module riêng; thiếu nó server không khởi động. Bảng viết
  bằng SQL đọc được, bù cho chỗ "Hibernate ẩn SQL" (TK bước 1 mục 4.3).
- **Alternatives**: `ddl-auto=update` (Hibernate tự tạo bảng): nhanh nhưng không biết chính xác bảng ra sao,
  khó giải thích; Liquibase: thêm định dạng XML/YAML không cần thiết.

## 2. Transaction trên thẻ và các hàm `NonAtomic`

- **Decision**: giữa `JCSystem.beginTransaction()` và `commitTransaction()` chỉ dùng **gán trực tiếp** và
  `Util.arrayCopy` (có tham gia transaction). **Không** dùng `Util.arrayCopyNonAtomic` /
  `arrayFillNonAtomic` lên mảng lâu dài trong transaction.
- **Rationale**: theo đặc tả Java Card, các hàm `NonAtomic` ghi thẳng, không được hoàn tác khi transaction
  hủy hoặc mất điện — sẽ phá nguyên tắc IV mà test jCardSim khó phát hiện.
- Dựng biên nhận và tính số mới làm **trước** transaction, trên RAM tạm (được dùng `NonAtomic` ở đó); trong
  transaction chỉ chép kết quả vào mảng lâu dài.

## 3. RAM tạm cho ví

- **Decision**: lớp `Vi` có mảng `JCSystem.makeTransientByteArray(64, CLEAR_ON_DESELECT)` riêng, tạo trong
  constructor: 46 byte biên nhận mới + 4 byte số dư mới + 4 byte tổng chi mới + chỗ trống.
- **Rationale**: `MatMa.ram` (128 byte) đang giữ khóa K ở `[64..80)` sau `VERIFY_PIN`; dùng chung dễ ghi đè K
  và làm hỏng bước 3 (AES). 64 byte nằm trong ~1.498 byte RAM còn trống (đo ở phần 0).
- **Alternatives**: dùng bộ đệm APDU làm chỗ tính: được, nhưng dữ liệu vào cũng nằm đó, dễ ghi chồng; khó đọc.

## 4. Số 4 byte và 8 byte không dấu trên thẻ

- **Decision**: hàm tĩnh trong `Vi` làm việc trên mảng byte big-endian:
  `cong(a, b, kq)` (cộng có nhớ, trả cờ tràn), `tru(a, b, kq)` (trừ có mượn), `soSanh(a, vtA, b, vtB, dai)`
  (trả −1/0/1, so **không dấu** bằng `(short)(x & 0xFF)`). Dùng cho số dư, tổng chi (4 byte) và mã lệnh,
  mã phiên (8 byte).
- **Rationale**: không có `int` (nguyên tắc VI). Tự viết so sánh không dấu để không phụ thuộc cách
  `Util.arrayCompare` xử lý byte có dấu; `arrayCompare` vẫn dùng được để so **bằng nhau** (biên nhận, mã phiên).
- Hằng số (big-endian): 50.000.000 = `02 FA F0 80`; 2.000.000 = `00 1E 84 80`; 5.000.000 = `00 4C 4B 40`.
- Kiểm vượt tối đa: cộng ra kết quả rồi `soSanh(kq, TOI_DA) > 0` hoặc có cờ tràn → `6A84`.

## 5. Mã 8 byte qua JSON

- **Decision**: mã lệnh nạp, mã phiên đi trong JSON dạng **chuỗi số thập phân**; server lưu `BIGINT` (Java
  `long`, luôn dương). Mã phiên = `SecureRandom.nextLong() & Long.MAX_VALUE`, khác 0, sinh lại nếu trùng.
- **Rationale**: JavaScript chỉ giữ đúng số nguyên tới 2⁵³; số 63 bit bị làm tròn nếu đi dạng số.
- Tiền (≤ 50.000.000) và Wh đi dạng số bình thường; server lưu `BIGINT`.

## 6. Thử "mất điện giữa transaction"

- **Decision**: (a) review thứ tự ghi theo mục 2; (b) ở bước 1 thử xem jCardSim có hoàn tác khi
  `abortTransaction()` không — nếu có, viết một test ghi dở rồi hủy và kiểm dữ liệu không đổi; nếu không, chỉ
  dựa vào review và ghi rõ giới hạn trong quickstart.
- **Rationale**: không có cách tắt nguồn thật trong jCardSim; JCIDE Stop thì mất hết dữ liệu (phần 0).

**Kết quả thử (T061)**: `JCSystem.abortTransaction()` của jCardSim **không** hoàn tác mảng đã chép bằng
`Util.arrayCopy` (test `BienNhanTest.abortTransactionHoanTac` in `false`). Vì vậy không viết được test "ghi dở rồi
hủy" trên jCardSim; tính nguyên tử dựa vào review (mục 2: chỉ `arrayCopy`/gán trong transaction, mọi tính toán
làm trước trên RAM tạm) và thử trên JCIDE. Test "rút thẻ giữa hai lệnh phải VERIFY lại, dữ liệu ví không đổi" đã có
(`BienNhanTest.boChonGiuaHaiLenhPhaiVerifyLai`).

## 7. Test server dùng MySQL thật

- **Decision**: test server chạy trên database `the_sac_xe_dien_test` (MySQL local), Flyway dựng lại bảng mỗi
  lần chạy (`spring.flyway.clean-disabled=false` chỉ trong profile test, `clean` rồi `migrate`).
- **Rationale**: script Flyway viết cho MySQL; H2 "giả MySQL" lệch ở kiểu dữ liệu và lỗi; không có Docker cho
  Testcontainers. Chạy thật cũng chính là thứ sẽ demo.
- **Alternatives**: H2 — nhanh nhưng có thể qua test mà hỏng trên MySQL.

## 8. Thời điểm

- **Decision**: bridge điền thời điểm = `System.currentTimeMillis()/1000` (4 byte không dấu) vào `TOPUP`,
  `BEGIN_SESSION`, `END_SESSION`. Server dùng giờ của nó cho `tao_luc`, `ket_thuc_luc`.
- **Rationale**: cùng một máy, giờ khớp; web không phải mang thời điểm qua lại. Đủ tới năm 2106.

## 9. Web gọi hai nơi

- **Decision**: thêm `ServerService` (base `http://127.0.0.1:8080/api`) bên cạnh `TheService` (8090). Server có
  `CauHinhCors` cho `http://localhost:4300`, giống bridge. Lỗi server trả `{ok:false, loi}` như bridge.
- **Rationale**: tách rõ: chỉ `TheService` có hàm nhận PIN — dễ chỉ ra khi bảo vệ nguyên tắc I.

## 10. Đọc biên nhận 174 byte

- **Decision**: `GET_LAST_RECEIPT` dùng Le = `AE` (174). Bridge đã xử lý `6Cxx` (gửi lại với Le đúng) từ mốc 1;
  test lại với JCIDE ở bước 5.

## Còn phải đo (bước 5, trên JCIDE)

| Đo | Cách | Nếu không đạt |
|---|---|---|
| Dung lượng transaction còn lại khi ghi `END_SESSION` | Gọi `JCSystem.getUnusedCommitCapacity()` trong một lệnh thử, hoặc thử ghi thêm 128 byte giả trong cùng transaction | Gom biên nhận + chữ ký thành một mảng ghi một lần; bỏ ghi lại những trường không đổi |
| RAM sau khi thêm 64 byte tạm | `JCSystem.getAvailableMemory(MEMORY_TYPE_TRANSIENT_DESELECT)` | Dùng chung một phần RAM với `MatMa.ram` ngoài vùng K |
| Thời gian `END_SESSION` | Bấm giờ `/send` | Chấp nhận (chưa có ký ở bước này) |
