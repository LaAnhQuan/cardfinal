package thesac.server.api;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import thesac.server.dich_vu.DichVuKhoiPhuc;

/** Khoa cong khai server (phat hanh) va khoi phuc the khi quen PIN. Phan quyen o BoLocPhanQuyen. */
@RestController
class KhoiPhucApi {
    private final DichVuKhoiPhuc dv;

    KhoiPhucApi(DichVuKhoiPhuc dv) {
        this.dv = dv;
    }

    record YeuCauTao(String maThe, String lyDo) {}

    record YeuCauDuyet(String ghiChu) {}

    record YeuCauThucHien(String duLieuThe) {}

    @GetMapping("/api/khoa-server")
    Map<String, Object> khoaServer() {
        return TraLoi.ok(dv.khoaCongKhai());
    }

    @PostMapping("/api/khoi-phuc")
    Map<String, Object> tao(@RequestBody YeuCauTao v, HttpServletRequest req) {
        return TraLoi.ok(dv.tao(v.maThe(), v.lyDo(), ten(req)));
    }

    @GetMapping("/api/khoi-phuc")
    Map<String, Object> danhSach(@RequestParam(required = false) String trangThai) {
        List<Map<String, Object>> ds = dv.danhSach(trangThai);
        return TraLoi.ok(Map.of("yeuCau", ds));
    }

    @PostMapping("/api/khoi-phuc/{id}/duyet")
    Map<String, Object> duyet(@PathVariable long id, @RequestBody(required = false) YeuCauDuyet v,
            HttpServletRequest req) {
        return TraLoi.ok(dv.duyet(id, true, v == null ? null : v.ghiChu(), ten(req)));
    }

    @PostMapping("/api/khoi-phuc/{id}/tu-choi")
    Map<String, Object> tuChoi(@PathVariable long id, @RequestBody(required = false) YeuCauDuyet v,
            HttpServletRequest req) {
        return TraLoi.ok(dv.duyet(id, false, v == null ? null : v.ghiChu(), ten(req)));
    }

    @PostMapping("/api/khoi-phuc/{id}/thuc-hien")
    Map<String, Object> thucHien(@PathVariable long id, @RequestBody YeuCauThucHien v, HttpServletRequest req) {
        return TraLoi.ok(dv.thucHien(id, v.duLieuThe(), ten(req)));
    }

    @PostMapping("/api/khoi-phuc/{id}/hoan-tat")
    Map<String, Object> hoanTat(@PathVariable long id) {
        return TraLoi.ok(dv.hoanTat(id));
    }

    private static String ten(HttpServletRequest req) {
        return NguoiDungApi.nguoiGoi(req).tenDangNhap();
    }
}
