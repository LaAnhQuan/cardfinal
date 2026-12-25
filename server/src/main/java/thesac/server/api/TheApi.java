package thesac.server.api;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import thesac.server.dich_vu.DichVuThe;
import thesac.server.du_lieu.TheRepository;
import java.util.LinkedHashMap;
import java.util.List;

/** POST /api/the (dang ky the vua phat hanh), GET /api/the/{maThe}. */
@RestController
@RequestMapping("/api/the")
class TheApi {
    private final DichVuThe dv;
    private final TheRepository repo;
    private final thesac.server.bao_mat.DichVuNguoiDung dvNguoiDung;
    private final thesac.server.dich_vu.DichVuMaThe dvMa;

    TheApi(DichVuThe dv, TheRepository repo, thesac.server.bao_mat.DichVuNguoiDung dvNguoiDung,
           thesac.server.dich_vu.DichVuMaThe dvMa) {
        this.dvMa = dvMa;
        this.dv = dv;
        this.repo = repo;
        this.dvNguoiDung = dvNguoiDung;
    }

    /** Danh sach the (quay, admin). */
    @GetMapping
    Map<String, Object> danhSach() {
        List<Map<String, Object>> ds = repo.findAll().stream().map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("maThe", t.getMaThe());
            m.put("hoTen", repo.layChuThe(t.getMaThe()).getHoTen());
            m.put("soDu", t.getSoDu());
            m.put("tongChi", t.getTongChi());
            m.put("hang", t.getHang());
            m.put("counterCuoi", t.getCounterCuoi());
            m.put("trangThai", t.getTrangThai().name());
            return m;
        }).toList();
        return TraLoi.ok(Map.of("the", ds));
    }

    record YeuCauDangKy(String maThe, String khoaCongKhai, Map<String, Object> hoSo) {}

    @PostMapping
    Map<String, Object> dangKy(@RequestBody YeuCauDangKy v) {
        return TraLoi.ok(Map.of("maThe", dv.dangKy(v.maThe(), v.khoaCongKhai(), v.hoSo())));
    }

    record YeuCauCapMa(String maTinh) {}

    /** Quay xin ma the moi (12 chu so) cho tinh da chon, truoc khi ISSUE. */
    @PostMapping("/cap-ma")
    Map<String, Object> capMa(@RequestBody YeuCauCapMa v) {
        return TraLoi.ok(Map.of("maThe", dvMa.capMa(v.maTinh())));
    }

    @GetMapping("/tinh")
    Map<String, Object> dsTinh() {
        return TraLoi.ok(Map.of("tinh", dvMa.dsTinh()));
    }

    record YeuCauTaiKhoan(String tenDangNhap, String matKhau) {}

    /** Quay tao tai khoan dang nhap cho chu the cua the nay (vai tro CHU_THE). Mat khau do chu the tu go. */
    @PostMapping("/{maThe}/tai-khoan")
    Map<String, Object> taoTaiKhoan(@PathVariable String maThe, @RequestBody YeuCauTaiKhoan v) {
        return TraLoi.ok(Map.of("id", dvNguoiDung.tao(v.tenDangNhap(), null, v.matKhau(), "CHU_THE", maThe)));
    }

    /** Quay mo lai the chu the da bao mat. */
    @PostMapping("/{maThe}/mo-khoa")
    Map<String, Object> moKhoa(@PathVariable String maThe) {
        dv.moKhoa(maThe);
        return TraLoi.ok(null);
    }

    @GetMapping("/{maThe}")
    Map<String, Object> doc(@PathVariable String maThe) {
        return TraLoi.ok(dv.thongTin(maThe));
    }
}
