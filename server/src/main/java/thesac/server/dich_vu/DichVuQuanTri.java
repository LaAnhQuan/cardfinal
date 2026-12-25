package thesac.server.dich_vu;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thesac.server.LoiNghiepVu;
import thesac.server.du_lieu.BangGia;
import thesac.server.du_lieu.BangGiaRepository;
import thesac.server.du_lieu.Tram;
import thesac.server.du_lieu.TramRepository;

/** Web Admin: quan ly tram sac, bang gia (chi them, giu lich su) va thong ke doanh thu / san luong / so phien. */
@Service
public class DichVuQuanTri {
    private final TramRepository tramRepo;
    private final BangGiaRepository giaRepo;
    private final DichVuTram dvTram;
    private final DichVuNhatKy nhatKy;
    private final JdbcTemplate jdbc;

    public DichVuQuanTri(TramRepository tramRepo, BangGiaRepository giaRepo, DichVuTram dvTram, DichVuNhatKy nhatKy,
                         JdbcTemplate jdbc) {
        this.tramRepo = tramRepo;
        this.giaRepo = giaRepo;
        this.dvTram = dvTram;
        this.nhatKy = nhatKy;
        this.jdbc = jdbc;
    }

    // ---------- Tram ----------

    @Transactional(readOnly = true)
    public List<Map<String, Object>> danhSachTram() {
        return tramRepo.findAll().stream().sorted(Comparator.comparing(Tram::getMaTram)).map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("maTram", t.getMaTram());
            m.put("ten", t.getTen());
            m.put("loaiCong", t.getLoaiCong());
            m.put("congSuatToiDaW", t.getCongSuatToiDaW());
            m.put("hoatDong", t.isHoatDong());
            Long gia = giaRepo.findFirstByLoaiCongAndHieuLucTuLessThanEqualOrderByHieuLucTuDescIdDesc(
                t.getLoaiCong(), LocalDateTime.now()).map(BangGia::getGiaKwh).orElse(null);
            m.put("giaKwh", gia);
            return m;
        }).toList();
    }

    /** Them tram (maTram moi) hoac sua tram co san. */
    @Transactional
    public Map<String, Object> luuTram(Integer maTram, String ten, String loaiCong, Integer congSuatW, Boolean hoatDong,
                                       boolean moi) {
        if (maTram == null || maTram < 1) throw LoiNghiepVu.saiDuLieu("Mã trạm phải là số nguyên dương");
        Tram t;
        if (moi) {
            if (tramRepo.existsById(maTram)) throw LoiNghiepVu.xungDot("Đã có trạm " + maTram);
            t = new Tram();
            t.setMaTram(maTram);
        } else {
            t = dvTram.layTram(maTram);
        }
        String tenSach = ten == null ? "" : ten.trim();
        if (tenSach.isEmpty() || tenSach.length() > 64) throw LoiNghiepVu.saiDuLieu("Tên trạm 1–64 ký tự");
        String cong = kiemLoaiCong(loaiCong);
        if (congSuatW == null || congSuatW < 1000 || congSuatW > 400_000)
            throw LoiNghiepVu.saiDuLieu("Công suất tối đa từ 1.000 đến 400.000 W");
        String truoc = moi ? null : t.getTen() + "/" + t.getLoaiCong() + "/" + t.getCongSuatToiDaW() + "W/"
            + (t.isHoatDong() ? "hoạt động" : "tạm ngừng");
        t.setTen(tenSach);
        t.setLoaiCong(cong);
        t.setCongSuatToiDaW(congSuatW);
        if (hoatDong != null) t.setHoatDong(hoatDong);
        tramRepo.save(t);
        String sau = t.getTen() + "/" + t.getLoaiCong() + "/" + t.getCongSuatToiDaW() + "W/"
            + (t.isHoatDong() ? "hoạt động" : "tạm ngừng");
        nhatKy.ghi(DichVuNhatKy.TRAM, null, (moi ? "Thêm trạm " + maTram + ": " : "Sửa trạm " + maTram + ": " + truoc + " → ")
            + sau);
        return Map.of("maTram", maTram);
    }

    // ---------- Bang gia ----------

    @Transactional(readOnly = true)
    public List<Map<String, Object>> lichSuGia() {
        LocalDateTime bayGio = LocalDateTime.now();
        return giaRepo.findAll().stream()
            .sorted(Comparator.comparing(BangGia::getHieuLucTu).thenComparing(BangGia::getId).reversed())
            .map(g -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", String.valueOf(g.getId()));
                m.put("loaiCong", g.getLoaiCong());
                m.put("giaKwh", g.getGiaKwh());
                m.put("hieuLucTu", g.getHieuLucTu().toString());
                m.put("dangApDung", giaRepo.findFirstByLoaiCongAndHieuLucTuLessThanEqualOrderByHieuLucTuDescIdDesc(
                    g.getLoaiCong(), bayGio).map(x -> x.getId().equals(g.getId())).orElse(false));
                return m;
            }).toList();
    }

    /**
     * Them muc gia moi (khong sua dong cu: giu lich su, phien cu da chot gia luc tao).
     * hieuLucTu: "yyyy-MM-ddTHH:mm" hoac trong = ngay bay gio.
     */
    @Transactional
    public Map<String, Object> themGia(String loaiCong, Long giaKwh, String hieuLucTu) {
        String cong = kiemLoaiCong(loaiCong);
        if (giaKwh == null || giaKwh < 500 || giaKwh > 50_000)
            throw LoiNghiepVu.saiDuLieu("Giá từ 500 đến 50.000 đ/kWh");
        LocalDateTime tu;
        try {
            tu = hieuLucTu == null || hieuLucTu.isBlank() ? LocalDateTime.now() : LocalDateTime.parse(hieuLucTu.trim());
        } catch (DateTimeParseException e) {
            throw LoiNghiepVu.saiDuLieu("Thời điểm hiệu lực phải dạng yyyy-MM-ddTHH:mm");
        }
        BangGia g = new BangGia();
        g.setLoaiCong(cong);
        g.setGiaKwh(giaKwh);
        g.setHieuLucTu(tu);
        giaRepo.save(g);
        nhatKy.ghi(DichVuNhatKy.BANG_GIA, null, "Giá " + cong + " = " + giaKwh + " đ/kWh, hiệu lực từ " + tu);
        return Map.of("id", String.valueOf(g.getId()));
    }

    private static String kiemLoaiCong(String s) {
        String c = s == null ? "" : s.trim().toUpperCase();
        if (!c.matches("[A-Z0-9_]{2,16}")) throw LoiNghiepVu.saiDuLieu("Loại cổng 2–16 ký tự chữ/số, ví dụ CCS2, TYPE2");
        return c;
    }

    // ---------- Thong ke ----------

    /**
     * Thong ke tu ngay 'tu' den het ngay 'den' (yyyy-MM-dd; trong = 30 ngay gan nhat).
     * Doanh thu va san luong: phien KET_THUC (da co bien nhan ky so cua the); nap: lenh DA_NAP.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> thongKe(String tu, String den) {
        LocalDate d2 = ngay(den, LocalDate.now());
        LocalDate d1 = ngay(tu, d2.minusDays(29));
        if (d1.isAfter(d2)) throw LoiNghiepVu.saiDuLieu("Ngày bắt đầu sau ngày kết thúc");
        Timestamp a = Timestamp.valueOf(d1.atStartOfDay());
        Timestamp b = Timestamp.valueOf(d2.plusDays(1).atStartOfDay());

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tu", d1.toString());
        m.put("den", d2.toString());
        Map<String, Object> tong = jdbc.queryForMap(
            "SELECT COUNT(*) so_phien, COALESCE(SUM(so_tien),0) doanh_thu, COALESCE(SUM(wh_cuoi),0) wh "
                + "FROM phien_sac WHERE trang_thai = 'KET_THUC' AND ket_thuc_luc >= ? AND ket_thuc_luc < ?", a, b);
        Map<String, Object> nap = jdbc.queryForMap(
            "SELECT COUNT(*) so_lan, COALESCE(SUM(so_tien),0) tien FROM lenh_nap "
                + "WHERE trang_thai = 'DA_NAP' AND tao_luc >= ? AND tao_luc < ?", a, b);
        m.put("soPhien", so(tong.get("so_phien")));
        m.put("doanhThu", so(tong.get("doanh_thu")));
        m.put("sanLuongWh", so(tong.get("wh")));
        m.put("soLanNap", so(nap.get("so_lan")));
        m.put("tienNap", so(nap.get("tien")));
        m.put("theMoi", so(jdbc.queryForObject("SELECT COUNT(*) FROM the WHERE tao_luc >= ? AND tao_luc < ?",
            Long.class, a, b)));

        m.put("theoNgay", jdbc.query(
            "SELECT DATE(ket_thuc_luc) ngay, COUNT(*) so_phien, COALESCE(SUM(so_tien),0) doanh_thu, "
                + "COALESCE(SUM(wh_cuoi),0) wh FROM phien_sac WHERE trang_thai = 'KET_THUC' "
                + "AND ket_thuc_luc >= ? AND ket_thuc_luc < ? GROUP BY DATE(ket_thuc_luc) ORDER BY ngay",
            (r, i) -> {
                Map<String, Object> x = new LinkedHashMap<>();
                x.put("ngay", r.getDate("ngay").toLocalDate().toString());
                x.put("soPhien", r.getLong("so_phien"));
                x.put("doanhThu", r.getLong("doanh_thu"));
                x.put("sanLuongWh", r.getLong("wh"));
                return x;
            }, a, b));
        m.put("theoTram", jdbc.query(
            "SELECT t.ma_tram, t.ten, COUNT(p.ma_phien) so_phien, COALESCE(SUM(p.so_tien),0) doanh_thu, "
                + "COALESCE(SUM(p.wh_cuoi),0) wh FROM tram t LEFT JOIN phien_sac p ON p.ma_tram = t.ma_tram "
                + "AND p.trang_thai = 'KET_THUC' AND p.ket_thuc_luc >= ? AND p.ket_thuc_luc < ? "
                + "GROUP BY t.ma_tram, t.ten ORDER BY t.ma_tram",
            (r, i) -> {
                Map<String, Object> x = new LinkedHashMap<>();
                x.put("maTram", r.getInt("ma_tram"));
                x.put("ten", r.getString("ten"));
                x.put("soPhien", r.getLong("so_phien"));
                x.put("doanhThu", r.getLong("doanh_thu"));
                x.put("sanLuongWh", r.getLong("wh"));
                return x;
            }, a, b));
        return m;
    }

    private static LocalDate ngay(String s, LocalDate macDinh) {
        if (s == null || s.isBlank()) return macDinh;
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            throw LoiNghiepVu.saiDuLieu("Ngày phải dạng yyyy-MM-dd");
        }
    }

    private static long so(Object o) {
        return o == null ? 0 : ((Number) o).longValue();
    }
}
