package thesac.server.api;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import thesac.server.dich_vu.DichVuCapLai;

/** 7b: cap lai the + chuyen so du; thu hoi the. Phan quyen o BoLocPhanQuyen. */
@RestController
class CapLaiApi {
    private final DichVuCapLai dv;

    CapLaiApi(DichVuCapLai dv) {
        this.dv = dv;
    }

    record YeuCauTao(String maTheCu, String lyDo) {}

    record YeuCauDuyet(String ghiChu) {}

    record YeuCauTheMoi(String maThe, String khoaCongKhai) {}

    record YeuCauThuHoi(String nonce, Boolean hoanTien) {}

    @PostMapping("/api/cap-lai")
    Map<String, Object> tao(@RequestBody YeuCauTao v) { return TraLoi.ok(dv.tao(v.maTheCu(), v.lyDo())); }

    @GetMapping("/api/cap-lai")
    Map<String, Object> ds(@RequestParam(required = false) String trangThai) {
        return TraLoi.ok(Map.of("yeuCau", dv.danhSach(trangThai)));
    }

    @GetMapping("/api/cap-lai/{id}/ho-so")
    Map<String, Object> hoSo(@PathVariable String id) { return TraLoi.ok(dv.hoSo(TraLoi.docMa(id, "Mã yêu cầu"))); }

    @PostMapping("/api/cap-lai/{id}/duyet")
    Map<String, Object> duyet(@PathVariable String id, @RequestBody(required = false) YeuCauDuyet v) {
        return TraLoi.ok(dv.duyet(TraLoi.docMa(id, "Mã yêu cầu"), true, v == null ? null : v.ghiChu()));
    }

    @PostMapping("/api/cap-lai/{id}/tu-choi")
    Map<String, Object> tuChoi(@PathVariable String id, @RequestBody(required = false) YeuCauDuyet v) {
        return TraLoi.ok(dv.duyet(TraLoi.docMa(id, "Mã yêu cầu"), false, v == null ? null : v.ghiChu()));
    }

    @PostMapping("/api/cap-lai/{id}/the-moi")
    Map<String, Object> theMoi(@PathVariable String id, @RequestBody YeuCauTheMoi v) {
        return TraLoi.ok(dv.dangKyTheMoi(TraLoi.docMa(id, "Mã yêu cầu"), v.maThe(), v.khoaCongKhai()));
    }

    @PostMapping("/api/cap-lai/{id}/hoan-tat")
    Map<String, Object> hoanTat(@PathVariable String id) { return TraLoi.ok(dv.hoanTat(TraLoi.docMa(id, "Mã yêu cầu"))); }

    @PostMapping("/api/the/{maThe}/thu-hoi")
    Map<String, Object> thuHoi(@PathVariable String maThe, @RequestBody YeuCauThuHoi v) {
        return TraLoi.ok(dv.kyThuHoi(maThe, v.nonce(), Boolean.TRUE.equals(v.hoanTien())));
    }
}
