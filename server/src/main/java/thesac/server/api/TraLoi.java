package thesac.server.api;

import java.util.LinkedHashMap;
import java.util.Map;
import thesac.server.LoiNghiepVu;

/** Dung cau tra loi {"ok":true,...} va doc tham so. */
final class TraLoi {
    private TraLoi() {}

    static Map<String, Object> ok(Map<String, ?> duLieu) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", true);
        if (duLieu != null) m.putAll(duLieu);
        return m;
    }

    /** Ma 8 byte (ma phien, ma lenh) di dang chuoi so thap phan, duong, khac 0. */
    static long docMa(String s, String ten) {
        try {
            long v = Long.parseLong(s == null ? "" : s.trim());
            if (v > 0) return v;
        } catch (NumberFormatException e) {
            // roi xuong loi ben duoi
        }
        throw LoiNghiepVu.saiDuLieu(ten + " phải là số nguyên dương");
    }

    /** So bat buoc trong than request. */
    static long can(Long v, String ten) {
        if (v == null) throw LoiNghiepVu.saiDuLieu("Thiếu " + ten);
        return v;
    }
}
