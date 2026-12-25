package thesac.backend;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tach bien nhan the tra ve (178 byte = 50 bien nhan + 128 chu ky) thanh doi tuong cho web.
 * Bo cuc 50 byte (phien ban 2, ma the 12 chu so): specs/002-vi-phien-sac/data-model.md muc 2 (big-endian, khong dau).
 * Bridge khong kiem gi them: server moi la noi doi soat.
 */
final class BienNhan {
    static final int DAI = 50;
    static final int DAI_TRA = 178;

    /** Tra ve null neu toan 0 (the chua co bien nhan nao). */
    static Map<String, Object> tach(byte[] b) {
        if (b == null || b.length != DAI_TRA)
            throw new LoiThe(500, "Biên nhận phải dài " + DAI_TRA + " byte, thẻ trả " + (b == null ? 0 : b.length));
        boolean toanKhong = true;
        for (byte x : b) if (x != 0) { toanKhong = false; break; }
        if (toanKhong) return null;

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("hex", Hex.sang(b));
        m.put("loai", b[1] & 0xFF);
        m.put("maThe", new String(b, 2, 12, StandardCharsets.US_ASCII));
        m.put("counter", so4(b, 14));
        m.put("maThamChieu", Long.toUnsignedString(so8(b, 18)));
        m.put("maTram", so4(b, 26));
        m.put("soTien", so4(b, 30));
        m.put("wh", so4(b, 34));
        m.put("soDuSau", so4(b, 38));
        m.put("tongChiSau", so4(b, 42));
        m.put("thoiDiem", so4(b, 46));
        return m;
    }

    static long so4(byte[] b, int vt) {
        return ((b[vt] & 0xFFL) << 24) | ((b[vt + 1] & 0xFFL) << 16) | ((b[vt + 2] & 0xFFL) << 8) | (b[vt + 3] & 0xFFL);
    }

    static long so8(byte[] b, int vt) {
        long r = 0;
        for (int i = 0; i < 8; i++) r = (r << 8) | (b[vt + i] & 0xFFL);
        return r;
    }

    static void ghi4(long v, byte[] d, int vt) {
        for (int i = 0; i < 4; i++) d[vt + i] = (byte) (v >> (24 - 8 * i));
    }

    static void ghi8(long v, byte[] d, int vt) {
        for (int i = 0; i < 8; i++) d[vt + i] = (byte) (v >> (56 - 8 * i));
    }

    private BienNhan() {}
}
