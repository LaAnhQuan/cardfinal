package thesac.server.dich_vu;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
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

/** Dang ky the vua phat hanh va doc so du / hang / counter theo server. */
@Service
public class DichVuThe {
    private static final Pattern MA_THE = Pattern.compile("EV\\d{6}");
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

    public DichVuThe(TheRepository theRepo, ChuTheRepository chuTheRepo, PhienSacRepository phienRepo) {
        this.theRepo = theRepo;
        this.chuTheRepo = chuTheRepo;
        this.phienRepo = phienRepo;
    }

    /** Kiem dinh dang ma the: EV + 6 so. */
    public static void kiemMaThe(String maThe) {
        if (maThe == null || !MA_THE.matcher(maThe).matches())
            throw LoiNghiepVu.saiDuLieu("Mã thẻ phải là EV + 6 chữ số");
    }

    @Transactional
    public String dangKy(String maThe, String khoaCongKhai, Map<String, ?> hoSo) {
        kiemMaThe(maThe);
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
