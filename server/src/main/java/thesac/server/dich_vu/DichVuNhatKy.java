package thesac.server.dich_vu;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thesac.server.bao_mat.NguoiGoiHienTai;

/**
 * Nhat ky thao tac khong sua duoc: chi co ghi (them) va doc. Chuoi hash: hash_i = SHA-256(hash_{i-1} | luc | loai |
 * ma the | nguoi | noi dung). Sua hay xoa mot dong bat ky trong CSDL lam chuoi dut -> kiem() bao dong dau tien sai.
 * Ghi trong CUNG transaction voi nghiep vu: nghiep vu loi (rollback) thi khong co dong nhat ky.
 */
@Service
public class DichVuNhatKy {
    // Loai thao tac
    public static final String PHAT_HANH = "PHAT_HANH";
    public static final String TAO_LENH_NAP = "TAO_LENH_NAP";
    public static final String HUY_LENH_NAP = "HUY_LENH_NAP";
    public static final String NAP = "NAP";
    public static final String SAC = "SAC";
    public static final String NANG_HANG = "NANG_HANG";
    public static final String KHOA_THE = "KHOA_THE";
    public static final String MO_THE = "MO_THE";
    public static final String KHOI_PHUC = "KHOI_PHUC";
    public static final String TAI_KHOAN = "TAI_KHOAN";
    public static final String TRAM = "TRAM";
    public static final String BANG_GIA = "BANG_GIA";
    public static final String CANH_BAO = "CANH_BAO";
    public static final String CAP_LAI = "CAP_LAI";
    public static final String THU_HOI = "THU_HOI";
    public static final String HOAN_TIEN = "HOAN_TIEN";

    static final String HASH_DAU = "0".repeat(64);
    private static final DateTimeFormatter DINH_DANG = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private final JdbcTemplate jdbc;

    public DichVuNhatKy(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Ghi mot dong (trong transaction cua nguoi goi, hoac transaction rieng neu khong co). */
    @Transactional
    public void ghi(String loai, String maThe, String noiDung) {
        String nguoi = NguoiGoiHienTai.ten();
        String nd = noiDung.length() > 500 ? noiDung.substring(0, 500) : noiDung;
        LocalDateTime luc = LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
        // Khoa dong nhat_ky_dau: cac lan ghi dong thoi xep hang, chuoi khong bi re nhanh
        String truoc = jdbc.queryForObject("SELECT hash_cuoi FROM nhat_ky_dau WHERE id = 1 FOR UPDATE", String.class);
        String h = bam(truoc, luc, loai, maThe, nguoi, nd);
        jdbc.update("INSERT INTO nhat_ky (luc, loai, ma_the, nguoi, noi_dung, hash_truoc, hash) VALUES (?,?,?,?,?,?,?)",
            Timestamp.valueOf(luc), loai, maThe, nguoi, nd, truoc, h);
        jdbc.update("UPDATE nhat_ky_dau SET hash_cuoi = ? WHERE id = 1", h);
    }

    /** 200 dong moi nhat, loc theo ma the / loai (bo trong = tat ca). */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> danhSach(String maThe, String loai) {
        StringBuilder sql = new StringBuilder("SELECT id, luc, loai, ma_the, nguoi, noi_dung FROM nhat_ky WHERE 1=1");
        List<Object> ts = new ArrayList<>();
        if (maThe != null && !maThe.isBlank()) { sql.append(" AND ma_the = ?"); ts.add(maThe.trim().toUpperCase()); }
        if (loai != null && !loai.isBlank()) { sql.append(" AND loai = ?"); ts.add(loai.trim()); }
        sql.append(" ORDER BY id DESC LIMIT 200");
        return jdbc.query(sql.toString(), (r, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", String.valueOf(r.getLong("id")));
            m.put("luc", r.getTimestamp("luc").toLocalDateTime().format(DINH_DANG));
            m.put("loai", r.getString("loai"));
            m.put("maThe", r.getString("ma_the"));
            m.put("nguoi", r.getString("nguoi"));
            m.put("noiDung", r.getString("noi_dung"));
            return m;
        }, ts.toArray());
    }

    /** Kiem toan bo chuoi hash. hopLe, soDong, dongSai (id dong dau tien sai) va lyDo. */
    @Transactional(readOnly = true)
    public Map<String, Object> kiem() {
        String[] truoc = { HASH_DAU };
        long[] dem = { 0 };
        Map<String, Object> kq = new LinkedHashMap<>();
        jdbc.query("SELECT id, luc, loai, ma_the, nguoi, noi_dung, hash_truoc, hash FROM nhat_ky ORDER BY id", r -> {
            if (kq.containsKey("dongSai")) return;
            dem[0]++;
            long id = r.getLong("id");
            String h = bam(truoc[0], r.getTimestamp("luc").toLocalDateTime(), r.getString("loai"),
                r.getString("ma_the"), r.getString("nguoi"), r.getString("noi_dung"));
            if (!truoc[0].equals(r.getString("hash_truoc"))) {
                kq.put("dongSai", String.valueOf(id));
                kq.put("lyDo", "Đứt chuỗi trước dòng " + id + " (có dòng bị xóa hoặc chèn)");
            } else if (!h.equals(r.getString("hash"))) {
                kq.put("dongSai", String.valueOf(id));
                kq.put("lyDo", "Nội dung dòng " + id + " đã bị sửa");
            }
            truoc[0] = r.getString("hash");
        });
        if (!kq.containsKey("dongSai")) {
            String cuoi = jdbc.queryForObject("SELECT hash_cuoi FROM nhat_ky_dau WHERE id = 1", String.class);
            if (!truoc[0].equals(cuoi)) kq.put("lyDo", "Dòng cuối của nhật ký đã bị xóa");
        }
        kq.put("hopLe", !kq.containsKey("lyDo"));
        kq.put("soDong", dem[0]);
        return kq;
    }

    static String bam(String truoc, LocalDateTime luc, String loai, String maThe, String nguoi, String noiDung) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String s = String.join("\u001F", truoc, luc.format(DINH_DANG), loai, maThe == null ? "" : maThe, nguoi,
                noiDung);
            return HexFormat.of().formatHex(md.digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

}
