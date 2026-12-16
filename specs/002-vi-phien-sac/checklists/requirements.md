# Specification Quality Checklist: Ví, nạp tiền, phiên sạc (mốc 3 – bước 1)

**Purpose**: Kiểm tra đặc tả đủ và rõ trước khi sang bước plan
**Created**: 2026-12-08
**Feature**: [spec.md](../spec.md)

## Content Quality

- [ ] No implementation details (languages, frameworks, APIs)
- [x] Focused on user value and business needs
- [ ] Written for non-technical stakeholders
- [x] All mandatory sections completed

## Requirement Completeness

- [x] No [NEEDS CLARIFICATION] markers remain
- [x] Requirements are testable and unambiguous
- [x] Success criteria are measurable
- [ ] Success criteria are technology-agnostic (no implementation details)
- [x] All acceptance scenarios are defined
- [x] Edge cases are identified
- [x] Scope is clearly bounded
- [x] Dependencies and assumptions identified

## Feature Readiness

- [x] All functional requirements have clear acceptance criteria
- [x] User scenarios cover primary flows
- [ ] Feature meets measurable outcomes defined in Success Criteria
- [ ] No implementation details leak into specification

## Notes

- Như 001: các mục "chi tiết kỹ thuật" để trống có chủ ý. Mã lệnh, mã lỗi, byte biên nhận, transaction là
  nội dung môn học và là hợp đồng giữa thẻ, bridge và server, cần chốt ngay ở đặc tả. SC-006 nhắc giới hạn
  transaction của thẻ vì đó là ràng buộc đo được của phần cứng mô phỏng.
- "Feature meets measurable outcomes" chỉ đánh dấu được sau khi code và test xong.
- Không còn câu hỏi mở: mọi lựa chọn đã chốt trong TK bước 1 (đã duyệt 2026-12-08).
- Edge case "mất điện giữa lúc ghi tiền" chưa có cách thử tự động đầy đủ; plan phải nêu cách kiểm tra
  (ví dụ ném lỗi giữa transaction trên jCardSim).
