package thesac.server.dich_vu;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thesac.server.LoiNghiepVu;
import thesac.server.du_lieu.ChuThe;
import thesac.server.du_lieu.ChuTheRepository;
import thesac.server.du_lieu.PhienSac;
import thesac.server.du_lieu.PhienSacRepository;
import thesac.server.du_lieu.The;
import thesac.server.du_lieu.TheRepository;
import thesac.server.du_lieu.TrangThaiPhien;
import thesac.server.du_lieu.TrangThaiThe;
import thesac.server.du_lieu.VaiTro;
import thesac.server.bao_mat.NguoiGoiHienTai;

/** Dang ky the vua phat hanh va doc so du / hang / counter theo server. */
@Service
public class DichVuThe {
    /** So du toi da tren the va tren server (dong). */
    public static final long SO_DU_TOI_DA = 50_000_000L;
    static final int DAI_KHOA = 128;
    private static final int DAI_HO_TEN = 64;
    private static final int DAI_TRUONG_NGAN = 16;

    /** Phien chua dong: TAO (co the la phien do), DANG_SAC, CHO_BIEN_NHAN. */
    static final EnumSet<TrangThaiPhien> PHIEN_DANG_MO =
        EnumSet.of(TrangThaiPhien.TAO, TrangThaiPhien.DANG_SAC, TrangThaiPhien.CHO_BIEN_NHAN);

    private final TheRepository theRepo;
    private final ChuTheRepository chuTheRepo;
    private final PhienSacRepository phienRepo;
    private final DichVuNhatKy nhatKy;
    private final DichVuMaThe dvMa;

    public DichVuThe(TheRepository theRepo, ChuTheRepository chuTheRepo, PhienSacRepository phienRepo,
                     DichVuNhatKy nhatKy, DichVuMaThe dvMa) {
        this.nhatKy = nhatKy;
        this.dvMa = dvMa;
        this.theRepo = theRepo;
        this.chuTheRepo = chuTheRepo;
        this.phienRepo = phienRepo;
    }

    /** Kiem dinh dang ma the: 12 chu so, so kiem tra Luhn dung (khong tra CSDL). */
    public static void kiemMaThe(String maThe) {
        if (!DichVuMaThe.hopLe(maThe))
            throw LoiNghiepVu.saiDuLieu("Mã thẻ phải gồm 12 chữ số (tỉnh 3 | năm 2 | số thứ tự 6 | số kiểm tra)");
    }

    @Transactional
    public String dangKy(String maThe, String khoaCongKhai, Map<String, ?> hoSo) {
        dvMa.kiem(maThe);
        byte[] khoa = docKhoa(khoaCongKhai);
        if (hoSo == null) throw LoiNghiepVu.saiDuLieu("Thiếu hồ sơ chủ thẻ");
        ChuThe c = new ChuThe();
        c.setHoTen(chuoi(hoSo, "hoTen", DAI_HO_TEN, true));
        c.setSoDienThoai(chuoi(hoSo, "soDienThoai", DAI_TRUONG_NGAN, false));
        c.setBienSo(chuoi(hoSo, "bienSo", DAI_TRUONG_NGAN, false));
        c.setLoaiXe(chuoi(hoSo, "loaiXe", DAI_TRUONG_NGAN, false));
        c.setCongSac(chuoi(hoSo, "congSac", DAI_TRUONG_NGAN, false));
        if (theRepo.existsById(maThe)) throw LoiNghiepVu.xungDot("Mã thẻ " + maThe + " đã có trên server");

        The t = new The();
        t.setMaThe(maThe);
        t.setChuThe(chuTheRepo.save(c));
        t.setKhoaCongKhai(khoa);
        t.setTrangThai(TrangThaiThe.HOAT_DONG);
        t.setTaoLuc(LocalDateTime.now());
        theRepo.save(t);
        nhatKy.ghi(DichVuNhatKy.PHAT_HANH, maThe, "Đăng ký thẻ lên server, chủ thẻ " + c.getHoTen());
        return maThe;
    }

    /** soDu, tongChi, hang, counterCuoi, phienDangMo (ma phien dang mo moi nhat, chuoi, hoac null). */
    @Transactional(readOnly = true)
    public Map<String, Object> thongTin(String maThe) {
        The t = layThe(maThe);
        List<PhienSac> mo = phienRepo.findByMaTheAndTrangThaiInOrderByTaoLucDesc(maThe, PHIEN_DANG_MO);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maThe", t.getMaThe());
        m.put("soDu", t.getSoDu());
        m.put("tongChi", t.getTongChi());
        m.put("hang", t.getHang());
        m.put("counterCuoi", t.getCounterCuoi());
        m.put("phienDangMo", mo.isEmpty() ? null : String.valueOf(mo.get(0).getMaPhien()));
        m.put("trangThai", t.getTrangThai().name());
        return m;
    }

    /** Doc the, khong co → 404. */
    public The layThe(String maThe) {
        return theRepo.findById(maThe == null ? "" : maThe)
            .orElseThrow(() -> LoiNghiepVu.khongCo("Không có thẻ " + maThe + " trên server"));
    }

    /** Doc va khoa dong the de sua trong transaction, khong co → 404. */
    public The layTheDeSua(String maThe) {
        return theRepo.timDeSua(maThe == null ? "" : maThe)
            .orElseThrow(() -> LoiNghiepVu.khongCo("Không có thẻ " + maThe + " trên server"));
    }

    /** The bao mat hoac bi admin khoa (danh sach den) thi khong nap, khong mo phien moi (409). */
    public static void kiemHoatDong(The t) {
        if (t.getTrangThai() == TrangThaiThe.BAO_MAT)
            throw LoiNghiepVu.xungDot("Thẻ " + t.getMaThe() + " đã bị chủ thẻ báo mất, mời ra quầy để mở lại");
        if (t.getTrangThai() == TrangThaiThe.KHOA)
            throw LoiNghiepVu.xungDot("Thẻ " + t.getMaThe() + " nằm trong danh sách đen: " + t.getLyDoKhoa());
        if (t.getTrangThai() == TrangThaiThe.DA_CAP_LAI)
            throw LoiNghiepVu.xungDot("Thẻ " + t.getMaThe() + " đã được cấp lại sang thẻ " + t.getCapLaiSang());
        if (t.getTrangThai() == TrangThaiThe.THU_HOI)
            throw LoiNghiepVu.xungDot("Thẻ " + t.getMaThe() + " đã bị thu hồi");
    }

    /** Chu the bao mat the (the phai cua chinh ho, khong thi 404 nhu khong co). */
    @Transactional
    public void baoMat(String maThe, long chuTheId) {
        The t = layTheDeSua(maThe);
        if (!t.getChuThe().getId().equals(chuTheId)) throw LoiNghiepVu.khongCo("Không có thẻ " + maThe + " của bạn");
        if (t.getTrangThai() == TrangThaiThe.KHOA) throw LoiNghiepVu.xungDot("Thẻ đang bị admin khóa");
        t.setTrangThai(TrangThaiThe.BAO_MAT);
        nhatKy.ghi(DichVuNhatKy.KHOA_THE, maThe, "Chủ thẻ báo mất thẻ");
    }

    /**
     * Mo lai the. BAO_MAT: quay mo (sau khi kiem giay to). KHOA (danh sach den): chi ADMIN mo.
     */
    @Transactional
    public void moKhoa(String maThe) {
        The t = layTheDeSua(maThe);
        if (t.getTrangThai() == TrangThaiThe.HOAT_DONG) throw LoiNghiepVu.xungDot("Thẻ " + maThe + " đang hoạt động");
        if (t.getTrangThai() == TrangThaiThe.DA_CAP_LAI || t.getTrangThai() == TrangThaiThe.THU_HOI)
            throw LoiNghiepVu.xungDot("Thẻ " + maThe + " đã cấp lại / thu hồi, không mở lại được");
        if (t.getTrangThai() == TrangThaiThe.KHOA && NguoiGoiHienTai.vaiTro() != VaiTro.ADMIN)
            throw new LoiNghiepVu(403, "Thẻ nằm trong danh sách đen: chỉ admin mở được");
        String truoc = t.getTrangThai() == TrangThaiThe.KHOA ? "danh sách đen (" + t.getLyDoKhoa() + ")" : "báo mất";
        t.setTrangThai(TrangThaiThe.HOAT_DONG);
        t.setLyDoKhoa(null);
        nhatKy.ghi(DichVuNhatKy.MO_THE, maThe, "Mở lại thẻ, trước đó: " + truoc);
    }

    /** Admin dua the vao danh sach den (KHOA) kem ly do: khong nap, khong sac, tram chan khi cam the. */
    @Transactional
    public void khoa(String maThe, String lyDo) {
        String ld = lyDo == null ? "" : lyDo.trim();
        if (ld.isEmpty() || ld.length() > 200) throw LoiNghiepVu.saiDuLieu("Lý do khóa phải có, tối đa 200 ký tự");
        The t = layTheDeSua(maThe);
        if (t.getTrangThai() != TrangThaiThe.HOAT_DONG && t.getTrangThai() != TrangThaiThe.BAO_MAT)
            throw LoiNghiepVu.xungDot("Thẻ " + maThe + " đang ở trạng thái " + t.getTrangThai() + ", không khóa được");
        t.setTrangThai(TrangThaiThe.KHOA);
        t.setLyDoKhoa(ld);
        nhatKy.ghi(DichVuNhatKy.KHOA_THE, maThe, "Đưa vào danh sách đen: " + ld);
    }

    /** Danh sach den: the KHOA va the BAO_MAT. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> danhSachDen() {
        return theRepo.findAll().stream()
            .filter(t -> t.getTrangThai() == TrangThaiThe.KHOA || t.getTrangThai() == TrangThaiThe.BAO_MAT).map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("maThe", t.getMaThe());
            m.put("hoTen", t.getChuThe().getHoTen());
            m.put("trangThai", t.getTrangThai().name());
            m.put("lyDo", t.getTrangThai() == TrangThaiThe.KHOA ? t.getLyDoKhoa() : "Chủ thẻ báo mất");
            m.put("soDu", t.getSoDu());
            return m;
        }).toList();
    }

    /** Hang theo tong chi sac: >= 5.000.000 → 2 (Gold), >= 2.000.000 → 1 (Silver), con lai 0. */
    public static int hangTheoTongChi(long tongChi) {
        if (tongChi >= 5_000_000L) return 2;
        if (tongChi >= 2_000_000L) return 1;
        return 0;
    }

    /** % giam theo hang: 0 / 5 / 10. */
    public static int phanTramGiam(int hang) {
        return switch (hang) {
            case 2 -> 10;
            case 1 -> 5;
            default -> 0;
        };
    }

    private static byte[] docKhoa(String base64) {
        if (base64 == null || base64.isBlank()) throw LoiNghiepVu.saiDuLieu("Thiếu khóa công khai");
        byte[] k;
        try {
            k = Base64.getDecoder().decode(base64.trim());
        } catch (IllegalArgumentException e) {
            throw LoiNghiepVu.saiDuLieu("Khóa công khai không phải base64");
        }
        if (k.length != DAI_KHOA) throw LoiNghiepVu.saiDuLieu("Khóa công khai phải đúng " + DAI_KHOA + " byte");
        return k;
    }

    private static String chuoi(Map<String, ?> m, String ten, int toiDa, boolean batBuoc) {
        Object v = m.get(ten);
        String s = v == null ? "" : v.toString().trim();
        if (s.isEmpty()) {
            if (batBuoc) throw LoiNghiepVu.saiDuLieu("Thiếu " + ten);
            return null;
        }
        if (s.length() > toiDa) throw LoiNghiepVu.saiDuLieu(ten + " dài quá " + toiDa + " ký tự");
        return s;
    }
}
