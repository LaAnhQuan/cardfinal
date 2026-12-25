package thesac.backend;

/** Loi tra ve cho giao dien: ma HTTP, cau bao tieng Viet, SW cua the (neu co), so lan thu con lai. */
final class LoiThe extends RuntimeException {
    final int http;
    final String sw;
    final Integer conLai;

    LoiThe(int http, String loi) { this(http, loi, null, null); }

    LoiThe(int http, String loi, String sw, Integer conLai) {
        super(loi);
        this.http = http;
        this.sw = sw;
        this.conLai = conLai;
    }

    /** The khong co PUK: khoa PIN thi chi admin khoi phuc duoc. */
    static final String PIN_KHOA = "PIN đã bị khóa, mời chủ thẻ ra quầy để admin khôi phục";

    /**
     * Doi SW cua the thanh loi de hieu.
     * @param khiSaiTrangThai cau bao khi the tra 6985 (tuy lenh)
     */
    static LoiThe tuSw(int sw, String khiSaiTrangThai) {
        String ma = String.format("%04X", sw);
        if ((sw & 0xFFF0) == 0x63C0) {
            int n = sw & 0x0F;
            String loi = "Sai PIN, còn " + n + " lần";
            if (n == 0) loi += ". " + PIN_KHOA;
            return new LoiThe(401, loi, ma, n);
        }
        return switch (sw) {
            case 0x6982 -> new LoiThe(403, "Chưa nhập PIN", ma, null);
            case 0x6983 -> new LoiThe(403, PIN_KHOA, ma, 0);
            case 0x6985 -> new LoiThe(409, khiSaiTrangThai, ma, null);
            case 0x6A80 -> new LoiThe(400, "Dữ liệu không hợp lệ", ma, null);
            case 0x6700 -> new LoiThe(400, "Sai độ dài dữ liệu", ma, null);
            case 0x6A84 -> new LoiThe(400, "Ảnh quá lớn so với bộ nhớ thẻ", ma, null);
            case 0x6A88 -> new LoiThe(409, "Lệnh này đã thực hiện trước đó; xem biên nhận trên server", ma, null);
            case 0x6B00 -> new LoiThe(400, "Sai vị trí ghi/đọc ảnh", ma, null);
            case 0x6D00 -> new LoiThe(400, "Thẻ không hỗ trợ lệnh này", ma, null);
            default -> new LoiThe(500, "Lỗi thẻ (SW " + ma + ")", ma, null);
        };
    }
}
