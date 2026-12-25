package thesac.server.bao_mat;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thesac.server.LoiNghiepVu;
import thesac.server.du_lieu.NguoiDung;
import thesac.server.du_lieu.NguoiDungRepository;
import thesac.server.du_lieu.ChuThe;
import thesac.server.du_lieu.TheRepository;
import thesac.server.du_lieu.VaiTro;

/** Dang nhap va quan ly tai khoan. */
@Service
public class DichVuNguoiDung {
    private final NguoiDungRepository repo;
    private final MaJwt jwt;
    private final TheRepository theRepo;

    private final thesac.server.dich_vu.DichVuNhatKy nhatKy;

    public DichVuNguoiDung(NguoiDungRepository repo, MaJwt jwt, TheRepository theRepo,
                           thesac.server.dich_vu.DichVuNhatKy nhatKy) {
        this.nhatKy = nhatKy;
        this.repo = repo;
        this.jwt = jwt;
        this.theRepo = theRepo;
    }

    /** Sai ten hay sai mat khau deu bao cung mot cau (khong lo ten dang nhap nao ton tai). */
    public Map<String, Object> dangNhap(String ten, String matKhau) {
        NguoiDung n = repo.findByTenDangNhap(ten == null ? "" : ten.trim()).orElse(null);
        if (n == null || matKhau == null || !KhoiTaoAdmin.BCRYPT.matches(matKhau, n.getMatKhauBam()))
            throw new LoiNghiepVu(401, "Sai tên đăng nhập hoặc mật khẩu");
        if (!n.isHoatDong()) throw new LoiNghiepVu(401, "Tài khoản đã bị khóa");
        Map<String, Object> m = moTa(n);
        m.put("token", jwt.tao(n.getId(), n.getTenDangNhap(), n.getVaiTro()));
        return m;
    }

    public List<Map<String, Object>> danhSach() {
        return repo.findAll().stream().map(DichVuNguoiDung::moTa).toList();
    }

    /**
     * Tao tai khoan. Vai tro CHU_THE phai kem maThe: tai khoan gan voi ho so chu the cua the do
     * (ho ten bo trong thi lay tu ho so); moi ho so chi mot tai khoan.
     */
    @Transactional
    public long tao(String ten, String hoTen, String matKhau, String vaiTro, String maThe) {
        if (ten == null || !ten.trim().matches("[A-Za-z0-9_.-]{3,32}"))
            throw new LoiNghiepVu(400, "Tên đăng nhập 3–32 ký tự: chữ, số, dấu . _ -");
        if (matKhau == null || matKhau.length() < 8 || matKhau.length() > 72)
            throw new LoiNghiepVu(400, "Mật khẩu từ 8 đến 72 ký tự");
        VaiTro v;
        try {
            v = VaiTro.valueOf(vaiTro);
        } catch (Exception e) {
            throw new LoiNghiepVu(400, "Vai trò phải là ADMIN, NHAN_VIEN, TRAM hoặc CHU_THE");
        }
        Long chuTheId = null;
        if (v == VaiTro.CHU_THE) {
            if (maThe == null || maThe.isBlank()) throw new LoiNghiepVu(400, "Tài khoản chủ thẻ phải kèm mã thẻ");
            ChuThe c = theRepo.layChuThe(maThe.trim());
            if (c == null) throw new LoiNghiepVu(404, "Không có thẻ " + maThe.trim() + " trên server");
            if (repo.existsByChuTheId(c.getId()))
                throw new LoiNghiepVu(409, "Chủ thẻ của " + maThe.trim() + " đã có tài khoản");
            chuTheId = c.getId();
            if (hoTen == null || hoTen.isBlank()) hoTen = c.getHoTen();
        }
        if (hoTen == null || hoTen.isBlank() || hoTen.length() > 64)
            throw new LoiNghiepVu(400, "Họ tên không được trống, tối đa 64 ký tự");
        if (repo.findByTenDangNhap(ten.trim()).isPresent()) throw new LoiNghiepVu(409, "Tên đăng nhập đã có");
        NguoiDung n = new NguoiDung();
        n.setChuTheId(chuTheId);
        n.setTenDangNhap(ten.trim());
        n.setHoTen(hoTen.trim());
        n.setMatKhauBam(KhoiTaoAdmin.BCRYPT.encode(matKhau));
        n.setVaiTro(v);
        n.setTaoLuc(LocalDateTime.now());
        long id = repo.save(n).getId();
        nhatKy.ghi(thesac.server.dich_vu.DichVuNhatKy.TAI_KHOAN, v == VaiTro.CHU_THE ? maThe.trim() : null,
            "Tạo tài khoản " + n.getTenDangNhap() + " (" + v.name() + ")");
        return id;
    }

    /** Khoa/mo tai khoan. Khong tu khoa chinh minh (tranh mat het admin). */
    @Transactional
    public void datHoatDong(long id, boolean hoatDong, long nguoiGoi) {
        if (!hoatDong && id == nguoiGoi) throw new LoiNghiepVu(409, "Không thể tự khóa tài khoản đang dùng");
        NguoiDung n = repo.findById(id).orElseThrow(() -> new LoiNghiepVu(404, "Không có tài khoản này"));
        n.setHoatDong(hoatDong);
        nhatKy.ghi(thesac.server.dich_vu.DichVuNhatKy.TAI_KHOAN, null,
            (hoatDong ? "Mở" : "Khóa") + " tài khoản " + n.getTenDangNhap());
    }

    public Map<String, Object> toi(long id) {
        return moTa(repo.findById(id).orElseThrow(() -> new LoiNghiepVu(404, "Không có tài khoản này")));
    }

    static Map<String, Object> moTa(NguoiDung n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("tenDangNhap", n.getTenDangNhap());
        m.put("hoTen", n.getHoTen());
        m.put("vaiTro", n.getVaiTro().name());
        m.put("hoatDong", n.isHoatDong());
        m.put("chuTheId", n.getChuTheId());
        return m;
    }
}
