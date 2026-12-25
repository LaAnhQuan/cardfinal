package thesac.server.dich_vu;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Signature;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thesac.server.LoiNghiepVu;
import thesac.server.bao_mat.KhoaServer;
import thesac.server.bao_mat.NguoiGoiHienTai;
import thesac.server.du_lieu.ChuThe;
import thesac.server.du_lieu.HinhThucNap;
import thesac.server.du_lieu.LenhNap;
import thesac.server.du_lieu.LenhNapRepository;
import thesac.server.du_lieu.PhienSacRepository;
import thesac.server.du_lieu.The;
import thesac.server.du_lieu.TheRepository;
import thesac.server.du_lieu.TrangThaiLenh;
import thesac.server.du_lieu.TrangThaiThe;

/**
 * 7b. Cap lai the (mat / hong) va chuyen so du; thu hoi the de tai su dung.
 *
 * Cap lai: quay tao yeu cau -> admin (khac nguoi tao) duyet: the cu thanh DA_CAP_LAI, chot so du, huy lenh nap
 * dang cho -> quay phat hanh the moi (ma moi, khoa moi), goi /the-moi: server dang ky the moi cung chu the, giu hang,
 * so du the cu ve 0, tao lenh nap CHUYEN_THE = so du cu -> quay TOPUP lenh do, gui bien nhan (the moi ky) ->
 * /hoan-tat khi lenh da DA_NAP. Bien nhan cua the cu den sau: luu CAN_XEM, khong doi so du.
 *
 * Thu hoi: admin, the dang cam o quay. So du server phai bang 0 (da cap lai, hoac hoan tien mat cung luc).
 * Server ky "EVX1" | ma the | nonce (the vua cap) bang khoa rieng server; the kiem roi tu xoa sach.
 */
@Service
public class DichVuCapLai {
    public static final String CHO_DUYET = "CHO_DUYET";
    public static final String DA_DUYET = "DA_DUYET";
    public static final String TU_CHOI = "TU_CHOI";
    public static final String DA_XONG = "DA_XONG";
    private static final Set<String> TRANG_THAI = Set.of(CHO_DUYET, DA_DUYET, TU_CHOI, DA_XONG);

    private final JdbcTemplate jdbc;
    private final DichVuThe dvThe;
    private final DichVuMaThe dvMa;
    private final TheRepository theRepo;
    private final LenhNapRepository lenhRepo;
    private final PhienSacRepository phienRepo;
    private final KhoaServer khoaServer;
    private final DichVuNhatKy nhatKy;

    public DichVuCapLai(JdbcTemplate jdbc, DichVuThe dvThe, DichVuMaThe dvMa, TheRepository theRepo,
                        LenhNapRepository lenhRepo, PhienSacRepository phienRepo, KhoaServer khoaServer,
                        DichVuNhatKy nhatKy) {
        this.jdbc = jdbc;
        this.dvThe = dvThe;
        this.dvMa = dvMa;
        this.theRepo = theRepo;
        this.lenhRepo = lenhRepo;
        this.phienRepo = phienRepo;
        this.khoaServer = khoaServer;
        this.nhatKy = nhatKy;
    }

    // ================= Cap lai =================

    @Transactional
    public Map<String, Object> tao(String maTheCu, String lyDo) {
        DichVuThe.kiemMaThe(maTheCu);
        The t = dvThe.layTheDeSua(maTheCu);
        if (t.getTrangThai() == TrangThaiThe.DA_CAP_LAI || t.getTrangThai() == TrangThaiThe.THU_HOI)
            throw LoiNghiepVu.xungDot("Thẻ " + maTheCu + " đã cấp lại / thu hồi");
        String ld = lyDo == null ? "" : lyDo.trim();
        if (ld.isEmpty() || ld.length() > 200) throw LoiNghiepVu.saiDuLieu("Lý do phải có, tối đa 200 ký tự");
        Integer dangMo = jdbc.queryForObject("SELECT COUNT(*) FROM yeu_cau_cap_lai WHERE ma_the_cu = ? "
            + "AND trang_thai IN ('CHO_DUYET','DA_DUYET')", Integer.class, maTheCu);
        if (dangMo != null && dangMo > 0) throw LoiNghiepVu.xungDot("Thẻ " + maTheCu + " đã có yêu cầu cấp lại đang mở");
        jdbc.update("INSERT INTO yeu_cau_cap_lai (ma_the_cu, ly_do, trang_thai, nguoi_tao, tao_luc) VALUES (?,?,?,?,?)",
            maTheCu, ld, CHO_DUYET, NguoiGoiHienTai.ten(), Timestamp.valueOf(LocalDateTime.now()));
        long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        nhatKy.ghi(DichVuNhatKy.CAP_LAI, maTheCu, "Tạo yêu cầu cấp lại #" + id + ": " + ld);
        return doc(id);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> danhSach(String trangThai) {
        String sql = "SELECT id FROM yeu_cau_cap_lai";
        List<Object> ts = new ArrayList<>();
        if (trangThai != null && !trangThai.isBlank()) {
            if (!TRANG_THAI.contains(trangThai)) throw LoiNghiepVu.saiDuLieu("Trạng thái không hợp lệ: " + trangThai);
            sql += " WHERE trang_thai = ?";
            ts.add(trangThai);
        }
        sql += " ORDER BY id DESC LIMIT 100";
        return jdbc.queryForList(sql, Long.class, ts.toArray()).stream().map(this::doc).toList();
    }

    /** Admin duyet (khac nguoi tao). Dong y: the cu DA_CAP_LAI, chot so du, huy lenh nap dang cho. */
    @Transactional
    public Map<String, Object> duyet(long id, boolean dongY, String ghiChu) {
        Map<String, Object> y = layDeSua(id);
        if (!CHO_DUYET.equals(y.get("trangThai"))) throw LoiNghiepVu.xungDot("Yêu cầu không ở trạng thái chờ duyệt");
        String admin = NguoiGoiHienTai.ten();
        if (admin.equals(y.get("nguoiTao"))) throw LoiNghiepVu.xungDot("Người duyệt phải khác người tạo yêu cầu");
        String gc = ghiChu == null || ghiChu.isBlank() ? null : ghiChu.trim().substring(0, Math.min(200, ghiChu.trim().length()));
        String maCu = (String) y.get("maTheCu");
        Long soDu = null;
        if (dongY) {
            The cu = dvThe.layTheDeSua(maCu);
            if (cu.getTrangThai() == TrangThaiThe.DA_CAP_LAI || cu.getTrangThai() == TrangThaiThe.THU_HOI)
                throw LoiNghiepVu.xungDot("Thẻ " + maCu + " đã cấp lại / thu hồi");
            if (!phienRepo.findByMaTheAndTrangThaiInOrderByTaoLucDesc(maCu, DichVuThe.PHIEN_DANG_MO).isEmpty())
                throw LoiNghiepVu.xungDot("Thẻ " + maCu + " còn phiên sạc chưa xong: kết thúc / hủy phiên trước khi cấp lại");
            for (LenhNap l : lenhRepo.findByMaTheAndTrangThai(maCu, TrangThaiLenh.TAO)) l.setTrangThai(TrangThaiLenh.HUY);
            soDu = cu.getSoDu();
            cu.setTrangThai(TrangThaiThe.DA_CAP_LAI);
        }
        jdbc.update("UPDATE yeu_cau_cap_lai SET trang_thai = ?, nguoi_duyet = ?, duyet_luc = ?, ghi_chu_duyet = ?, "
                + "so_du_chuyen = ? WHERE id = ?", dongY ? DA_DUYET : TU_CHOI, admin,
            Timestamp.valueOf(LocalDateTime.now()), gc, soDu, id);
        nhatKy.ghi(DichVuNhatKy.CAP_LAI, maCu, (dongY ? "Duyệt cấp lại #" + id + ", thẻ cũ ngừng dùng, số dư chuyển "
            + soDu + " đ" : "Từ chối cấp lại #" + id) + (gc == null ? "" : ": " + gc));
        return doc(id);
    }

    /**
     * The moi da phat hanh o quay (ma server cap, khoa cong khai the moi). Dang ky cung chu the, giu hang;
     * so du the cu ve 0, tao lenh nap CHUYEN_THE. Ra: maThe moi, maLenh (null neu so du 0), soTien.
     */
    @Transactional
    public Map<String, Object> dangKyTheMoi(long id, String maTheMoi, String khoaCongKhai) {
        Map<String, Object> y = layDeSua(id);
        if (!DA_DUYET.equals(y.get("trangThai"))) throw LoiNghiepVu.xungDot("Yêu cầu chưa được admin duyệt");
        if (y.get("maTheMoi") != null) throw LoiNghiepVu.xungDot("Yêu cầu đã có thẻ mới " + y.get("maTheMoi"));
        dvMa.kiem(maTheMoi);
        if (theRepo.existsById(maTheMoi)) throw LoiNghiepVu.xungDot("Mã thẻ " + maTheMoi + " đã có trên server");
        byte[] khoa = docKhoa(khoaCongKhai);
        String maCu = (String) y.get("maTheCu");
        The cu = dvThe.layTheDeSua(maCu);
        long soTien = ((Number) y.get("soDuChuyen")).longValue();

        The moi = new The();
        moi.setMaThe(maTheMoi);
        moi.setChuThe(cu.getChuThe());           // cung ho so chu the, tai khoan CHU_THE tu thay the moi
        moi.setKhoaCongKhai(khoa);
        moi.setTrangThai(TrangThaiThe.HOAT_DONG);
        moi.setHang(Math.max(cu.getHang(), DichVuThe.hangTheoTongChi(cu.getTongChi())));   // giu hang
        moi.setCapLaiTu(maCu);
        moi.setTaoLuc(LocalDateTime.now());
        theRepo.save(moi);
        cu.setSoDu(0);
        cu.setCapLaiSang(maTheMoi);

        Long maLenh = null;
        if (soTien > 0) {
            LenhNap l = new LenhNap();
            l.setMaThe(maTheMoi);
            l.setSoTien(soTien);
            l.setHinhThuc(HinhThucNap.CHUYEN_THE);
            l.setTrangThai(TrangThaiLenh.TAO);
            l.setTaoLuc(LocalDateTime.now());
            maLenh = lenhRepo.save(l).getMaLenh();
        }
        jdbc.update("UPDATE yeu_cau_cap_lai SET ma_the_moi = ?, ma_lenh_chuyen = ? WHERE id = ?", maTheMoi, maLenh, id);
        nhatKy.ghi(DichVuNhatKy.PHAT_HANH, maTheMoi, "Thẻ mới cấp lại từ " + maCu + " (yêu cầu #" + id + "), giữ hạng "
            + moi.getHang());
        nhatKy.ghi(DichVuNhatKy.CAP_LAI, maCu, "Chuyển " + soTien + " đ sang thẻ " + maTheMoi
            + (maLenh == null ? "" : " bằng lệnh nạp #" + maLenh));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maThe", maTheMoi);
        m.put("maLenh", maLenh == null ? null : String.valueOf(maLenh));
        m.put("soTien", soTien);
        return m;
    }

    /** Hoan tat khi the moi da nhan so du (lenh CHUYEN_THE da DA_NAP qua bien nhan ky so). */
    @Transactional
    public Map<String, Object> hoanTat(long id) {
        Map<String, Object> y = layDeSua(id);
        if (!DA_DUYET.equals(y.get("trangThai")) || y.get("maTheMoi") == null)
            throw LoiNghiepVu.xungDot("Yêu cầu chưa có thẻ mới");
        Object maLenh = y.get("maLenhChuyen");
        if (maLenh != null) {
            LenhNap l = lenhRepo.findById(Long.parseLong((String) maLenh)).orElseThrow();
            if (l.getTrangThai() != TrangThaiLenh.DA_NAP)
                throw LoiNghiepVu.xungDot("Thẻ mới chưa nhận số dư chuyển (lệnh #" + maLenh + " chưa có biên nhận)");
        }
        jdbc.update("UPDATE yeu_cau_cap_lai SET trang_thai = ?, xong_luc = ? WHERE id = ?", DA_XONG,
            Timestamp.valueOf(LocalDateTime.now()), id);
        nhatKy.ghi(DichVuNhatKy.CAP_LAI, (String) y.get("maTheCu"), "Hoàn tất cấp lại #" + id + " sang thẻ "
            + y.get("maTheMoi"));
        return doc(id);
    }

    // ================= Thu hoi =================

    /**
     * Admin thu hoi the dang cam tai quay. nonceHex: 16 byte the vua cap. hoanTien: so du con lai tra tien mat
     * cho khach (ghi nhat ky) truoc khi xoa. Ra: chuKy (hex 128 byte) "EVX1" | ma the | nonce de gui xuong the.
     */
    @Transactional
    public Map<String, Object> kyThuHoi(String maThe, String nonceHex, boolean hoanTien) {
        DichVuThe.kiemMaThe(maThe);
        byte[] nonce;
        try {
            nonce = HexFormat.of().parseHex(nonceHex == null ? "" : nonceHex.trim());
        } catch (IllegalArgumentException e) {
            nonce = new byte[0];
        }
        if (nonce.length != 16) throw LoiNghiepVu.saiDuLieu("nonce phải là 16 byte hex");
        The t = dvThe.layTheDeSua(maThe);
        if (!phienRepo.findByMaTheAndTrangThaiInOrderByTaoLucDesc(maThe, DichVuThe.PHIEN_DANG_MO).isEmpty())
            throw LoiNghiepVu.xungDot("Thẻ còn phiên sạc chưa xong");
        if (t.getSoDu() > 0) {
            if (!hoanTien)
                throw LoiNghiepVu.xungDot("Thẻ còn " + t.getSoDu() + " đ trên server: cấp lại (chuyển số dư) hoặc hoàn tiền "
                    + "cho khách trước khi thu hồi");
            nhatKy.ghi(DichVuNhatKy.HOAN_TIEN, maThe, "Hoàn " + t.getSoDu() + " đ tiền mặt cho khách khi thu hồi thẻ");
            t.setSoDu(0);
        }
        for (LenhNap l : lenhRepo.findByMaTheAndTrangThai(maThe, TrangThaiLenh.TAO)) l.setTrangThai(TrangThaiLenh.HUY);
        boolean lanDau = t.getTrangThai() != TrangThaiThe.THU_HOI;
        t.setTrangThai(TrangThaiThe.THU_HOI);
        byte[] ck;
        try {
            Signature s = Signature.getInstance("SHA256withRSA");
            s.initSign(khoaServer.khoaRieng());
            s.update("EVX1".getBytes(StandardCharsets.US_ASCII));
            s.update(maThe.getBytes(StandardCharsets.US_ASCII));
            s.update(nonce);
            ck = s.sign();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
        nhatKy.ghi(DichVuNhatKy.THU_HOI, maThe, lanDau ? "Thu hồi thẻ: server ký lệnh xóa thẻ" : "Ký lại lệnh xóa thẻ đã thu hồi");
        return Map.of("maThe", maThe, "chuKy", HexFormat.of().withUpperCase().formatHex(ck));
    }

    // ================= Noi bo =================

    private Map<String, Object> layDeSua(long id) {
        List<Long> co = jdbc.queryForList("SELECT id FROM yeu_cau_cap_lai WHERE id = ? FOR UPDATE", Long.class, id);
        if (co.isEmpty()) throw LoiNghiepVu.khongCo("Không có yêu cầu cấp lại #" + id);
        return doc(id);
    }

    private Map<String, Object> doc(long id) {
        return jdbc.queryForObject("SELECT * FROM yeu_cau_cap_lai WHERE id = ?", (r, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", String.valueOf(r.getLong("id")));
            m.put("maTheCu", r.getString("ma_the_cu"));
            m.put("lyDo", r.getString("ly_do"));
            m.put("trangThai", r.getString("trang_thai"));
            m.put("nguoiTao", r.getString("nguoi_tao"));
            m.put("taoLuc", r.getTimestamp("tao_luc").toLocalDateTime().toString());
            m.put("nguoiDuyet", r.getString("nguoi_duyet"));
            m.put("ghiChuDuyet", r.getString("ghi_chu_duyet"));
            long sd = r.getLong("so_du_chuyen");
            m.put("soDuChuyen", r.wasNull() ? null : sd);
            m.put("maTheMoi", r.getString("ma_the_moi"));
            long ml = r.getLong("ma_lenh_chuyen");
            m.put("maLenhChuyen", r.wasNull() ? null : String.valueOf(ml));
            return m;
        }, id);
    }

    /** Ho so chu the cua the cu (quay ghi lai len the moi; anh chup moi). */
    @Transactional(readOnly = true)
    public Map<String, Object> hoSo(long id) {
        String maCu = (String) doc(id).get("maTheCu");
        ChuThe c = theRepo.layChuThe(maCu);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("hoTen", c.getHoTen());
        m.put("soDienThoai", c.getSoDienThoai());
        m.put("bienSo", c.getBienSo());
        m.put("loaiXe", c.getLoaiXe());
        m.put("congSac", c.getCongSac());
        return m;
    }

    private static byte[] docKhoa(String base64) {
        try {
            byte[] k = Base64.getDecoder().decode(base64 == null ? "" : base64.trim());
            if (k.length == 128) return k;
        } catch (IllegalArgumentException e) {
            // roi xuong loi duoi
        }
        throw LoiNghiepVu.saiDuLieu("Khóa công khai phải là base64 128 byte");
    }
}
