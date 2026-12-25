package thesac.server.dich_vu;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import thesac.server.LoiNghiepVu;

/**
 * Ma the 12 chu so (gop y hop 16/12): TTT ma tinh (ma tinh tren CCCD) | NN 2 so cuoi nam phat hanh |
 * SSSSSS so thu tu trong tinh va nam | K so kiem tra Luhn. Server cap so thu tu (khoa dong cap_ma_the) nen khong trung.
 */
@Service
public class DichVuMaThe {
    private static final int SO_TOI_DA = 999_999;

    private final JdbcTemplate jdbc;

    public DichVuMaThe(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Dung dinh dang: 12 chu so va so kiem tra Luhn dung. */
    public static boolean hopLe(String ma) {
        if (ma == null || ma.length() != 12) return false;
        int tong = 0;
        for (int i = 0; i < 12; i++) {
            char ch = ma.charAt(11 - i);
            if (ch < '0' || ch > '9') return false;
            int c = ch - '0';
            if (i % 2 == 1) {
                c *= 2;
                if (c > 9) c -= 9;
            }
            tong += c;
        }
        return tong % 10 == 0;
    }

    static boolean hopLeChuSo(String s) {
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) < '0' || s.charAt(i) > '9') return false;
        return true;
    }

    /** So kiem tra Luhn cho 11 chu so dau. */
    public static char soKiemTra(String muoiMot) {
        for (char k = '0'; k <= '9'; k++) if (hopLe(muoiMot + k)) return k;
        throw new IllegalStateException();
    }

    /** 400 neu sai dinh dang / sai so kiem tra; 400 neu ma tinh khong co. */
    public void kiem(String ma) {
        if (!hopLe(ma))
            throw LoiNghiepVu.saiDuLieu("Mã thẻ phải gồm 12 chữ số (tỉnh 3 | năm 2 | số thứ tự 6 | số kiểm tra)");
        if (tenTinh(ma.substring(0, 3)) == null)
            throw LoiNghiepVu.saiDuLieu("Mã tỉnh " + ma.substring(0, 3) + " không có");
    }

    public String tenTinh(String maTinh) {
        List<String> t = jdbc.queryForList("SELECT ten FROM tinh WHERE ma_tinh = ?", String.class, maTinh);
        return t.isEmpty() ? null : t.get(0);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> dsTinh() {
        return jdbc.query("SELECT ma_tinh, ten FROM tinh ORDER BY ma_tinh", (r, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("maTinh", r.getString("ma_tinh"));
            m.put("ten", r.getString("ten"));
            return m;
        });
    }

    /**
     * Cap ma moi cho tinh, nam hien tai. Transaction rieng: so da cap khong lui lai ke ca khi phat hanh that bai
     * (ma bo trong khong sao, chi can khong trung).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public String capMa(String maTinh) {
        String tinh = maTinh == null ? "" : maTinh.trim();
        if (tinh.length() != 3 || !hopLeChuSo(tinh) || tenTinh(tinh) == null) throw LoiNghiepVu.saiDuLieu("Chọn tỉnh/thành hợp lệ");
        String nam = String.format("%02d", LocalDate.now().getYear() % 100);
        try {
            jdbc.update("INSERT INTO cap_ma_the (ma_tinh, nam, so_cuoi) VALUES (?, ?, 0)", tinh, nam);
        } catch (DuplicateKeyException daCo) {
            // dong da co
        }
        int so = jdbc.queryForObject("SELECT so_cuoi FROM cap_ma_the WHERE ma_tinh = ? AND nam = ? FOR UPDATE",
            Integer.class, tinh, nam);
        String ma;
        do {
            if (so >= SO_TOI_DA) throw LoiNghiepVu.xungDot("Hết số thẻ của tỉnh " + tinh + " năm 20" + nam);
            so++;
            String dau = tinh + nam + String.format("%06d", so);
            ma = dau + soKiemTra(dau);
        } while (jdbc.queryForObject("SELECT COUNT(*) FROM the WHERE ma_the = ?", Integer.class, ma) > 0);
        jdbc.update("UPDATE cap_ma_the SET so_cuoi = ? WHERE ma_tinh = ? AND nam = ?", so, tinh, nam);
        return ma;
    }
}
