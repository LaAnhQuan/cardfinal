package thesac.server.api;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import thesac.server.dich_vu.DichVuPhien;

/** /api/phien: tao, doc, bat-dau, tien-do, ket-thuc, huy. Ma phien di dang chuoi so thap phan. */
@RestController
@RequestMapping("/api/phien")
class PhienApi {
    private final DichVuPhien dv;

    PhienApi(DichVuPhien dv) {
        this.dv = dv;
    }

    /** Chi nhan maThe, maTram: hang / % giam do server tu tinh (truong la trong JSON bi bo qua). */
    record YeuCauTaoPhien(String maThe, Integer maTram) {}

    record YeuCauWh(Long wh) {}

    @PostMapping
    Map<String, Object> tao(@RequestBody YeuCauTaoPhien v) {
        return TraLoi.ok(dv.tao(v.maThe(), v.maTram()));
    }

    @GetMapping("/{maPhien}")
    Map<String, Object> doc(@PathVariable String maPhien) {
        return TraLoi.ok(dv.doc(TraLoi.docMa(maPhien, "Mã phiên")));
    }

    @PostMapping("/{maPhien}/bat-dau")
    Map<String, Object> batDau(@PathVariable String maPhien) {
        dv.batDau(TraLoi.docMa(maPhien, "Mã phiên"));
        return TraLoi.ok(null);
    }

    @PostMapping("/{maPhien}/tien-do")
    Map<String, Object> tienDo(@PathVariable String maPhien, @RequestBody YeuCauWh v) {
        return TraLoi.ok(Map.of("soTien", dv.tienDo(TraLoi.docMa(maPhien, "Mã phiên"), v.wh())));
    }

    @PostMapping("/{maPhien}/ket-thuc")
    Map<String, Object> ketThuc(@PathVariable String maPhien, @RequestBody YeuCauWh v) {
        return TraLoi.ok(Map.of("soTien", dv.ketThuc(TraLoi.docMa(maPhien, "Mã phiên"), v.wh())));
    }

    @PostMapping("/{maPhien}/huy")
    Map<String, Object> huy(@PathVariable String maPhien) {
        dv.huy(TraLoi.docMa(maPhien, "Mã phiên"));
        return TraLoi.ok(null);
    }
}
