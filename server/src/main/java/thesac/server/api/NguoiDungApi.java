package thesac.server.api;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import thesac.server.bao_mat.BoLocPhanQuyen;
import thesac.server.bao_mat.DichVuNguoiDung;
import thesac.server.bao_mat.MaJwt;

/** Dang nhap (khong can token), /toi, quan ly tai khoan (ADMIN — BoLocPhanQuyen kiem). */
@RestController
class NguoiDungApi {
    private final DichVuNguoiDung dv;

    NguoiDungApi(DichVuNguoiDung dv) {
        this.dv = dv;
    }

    record YeuCauDangNhap(String tenDangNhap, String matKhau) {}

    record YeuCauTao(String tenDangNhap, String hoTen, String matKhau, String vaiTro, String maThe) {}

    @PostMapping("/api/dang-nhap")
    Map<String, Object> dangNhap(@RequestBody YeuCauDangNhap v) {
        return TraLoi.ok(dv.dangNhap(v.tenDangNhap(), v.matKhau()));
    }

    @GetMapping("/api/toi")
    Map<String, Object> toi(HttpServletRequest req) {
        return TraLoi.ok(dv.toi(nguoiGoi(req).id()));
    }

    @GetMapping("/api/nguoi-dung")
    Map<String, Object> danhSach() {
        return TraLoi.ok(Map.of("nguoiDung", dv.danhSach()));
    }

    @PostMapping("/api/nguoi-dung")
    Map<String, Object> tao(@RequestBody YeuCauTao v) {
        return TraLoi.ok(Map.of("id", dv.tao(v.tenDangNhap(), v.hoTen(), v.matKhau(), v.vaiTro(), v.maThe())));
    }

    @PostMapping("/api/nguoi-dung/{id}/khoa")
    Map<String, Object> khoa(@PathVariable long id, HttpServletRequest req) {
        dv.datHoatDong(id, false, nguoiGoi(req).id());
        return TraLoi.ok(null);
    }

    @PostMapping("/api/nguoi-dung/{id}/mo")
    Map<String, Object> mo(@PathVariable long id, HttpServletRequest req) {
        dv.datHoatDong(id, true, nguoiGoi(req).id());
        return TraLoi.ok(null);
    }

    static MaJwt.NguoiGoi nguoiGoi(HttpServletRequest req) {
        return (MaJwt.NguoiGoi) req.getAttribute(BoLocPhanQuyen.THUOC_TINH);
    }
}
