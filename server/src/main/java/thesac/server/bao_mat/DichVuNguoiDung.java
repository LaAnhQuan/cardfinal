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
import thesac.server.du_lieu.VaiTro;

/** Dang nhap va quan ly tai khoan. */
@Service
public class DichVuNguoiDung {
    private final NguoiDungRepository repo;
    private final MaJwt jwt;

    public DichVuNguoiDung(NguoiDungRepository repo, MaJwt jwt) {
        this.repo = repo;
        this.jwt = jwt;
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

    @Transactional
    public long tao(String ten, String hoTen, String matKhau, String vaiTro) {
        if (ten == null || !ten.trim().matches("[A-Za-z0-9_.-]{3,32}"))
            throw new LoiNghiepVu(400, "Tên đăng nhập 3–32 ký tự: chữ, số, dấu . _ -");
        if (hoTen == null || hoTen.isBlank() || hoTen.length() > 64)
            throw new LoiNghiepVu(400, "Họ tên không được trống, tối đa 64 ký tự");
        if (matKhau == null || matKhau.length() < 8 || matKhau.length() > 72)
            throw new LoiNghiepVu(400, "Mật khẩu từ 8 đến 72 ký tự");
        VaiTro v;
        try {
            v = VaiTro.valueOf(vaiTro);
        } catch (Exception e) {
            throw new LoiNghiepVu(400, "Vai trò phải là ADMIN, NHAN_VIEN hoặc TRAM");
        }
        if (repo.findByTenDangNhap(ten.trim()).isPresent()) throw new LoiNghiepVu(409, "Tên đăng nhập đã có");
        NguoiDung n = new NguoiDung();
        n.setTenDangNhap(ten.trim());
        n.setHoTen(hoTen.trim());
        n.setMatKhauBam(KhoiTaoAdmin.BCRYPT.encode(matKhau));
        n.setVaiTro(v);
        n.setTaoLuc(LocalDateTime.now());
        return repo.save(n).getId();
    }

    /** Khoa/mo tai khoan. Khong tu khoa chinh minh (tranh mat het admin). */
    @Transactional
    public void datHoatDong(long id, boolean hoatDong, long nguoiGoi) {
        if (!hoatDong && id == nguoiGoi) throw new LoiNghiepVu(409, "Không thể tự khóa tài khoản đang dùng");
        NguoiDung n = repo.findById(id).orElseThrow(() -> new LoiNghiepVu(404, "Không có tài khoản này"));
        n.setHoatDong(hoatDong);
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
        return m;
    }
}
