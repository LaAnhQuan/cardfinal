package thesac.backend;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** Ho so 128 byte tren the: ho ten 64 | SDT 16 | bien so 16 | loai xe 16 | cong sac 16. UTF-8, dem byte 0. */
final class HoSo {
    static final String[] TRUONG = {"hoTen", "soDienThoai", "bienSo", "loaiXe", "congSac"};
    static final String[] TEN = {"Họ tên", "Số điện thoại", "Biển số", "Loại xe", "Cổng sạc"};
    static final int[] DAI = {64, 16, 16, 16, 16};
    static final int TONG = 128;

    private HoSo() {}

    static byte[] sangByte(Map<String, String> m) {
        byte[] r = new byte[TONG];
        int vt = 0;
        for (int i = 0; i < TRUONG.length; i++) {
            String v = m.get(TRUONG[i]);
            v = v == null ? "" : v.trim();
            if (v.indexOf('\0') >= 0) throw new LoiThe(400, TEN[i] + " có ký tự không hợp lệ");
            byte[] b = v.getBytes(StandardCharsets.UTF_8);
            if (b.length > DAI[i])
                throw new LoiThe(400, TEN[i] + " quá dài: tối đa " + DAI[i] + " byte, đang " + b.length
                    + " byte (chữ có dấu tốn 2-3 byte)");
            System.arraycopy(b, 0, r, vt, b.length);
            vt += DAI[i];
        }
        return r;
    }

    static Map<String, Object> tuByte(byte[] r) {
        Map<String, Object> m = new LinkedHashMap<>();
        int vt = 0;
        for (int i = 0; i < TRUONG.length; i++) {
            int n = 0;
            while (n < DAI[i] && r[vt + n] != 0) n++;
            m.put(TRUONG[i], new String(r, vt, n, StandardCharsets.UTF_8));
            vt += DAI[i];
        }
        return m;
    }
}
