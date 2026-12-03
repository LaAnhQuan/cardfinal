package thesac.backend;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Cac duong dan /api cho giao dien Angular.
 * Thanh cong: {"ok":true,...}. Loi: XuLyLoi tra {"ok":false,"loi":"...","sw":"63C4","conLai":4}.
 * PIN/PUK chi di qua day xuong the, khong ghi log, khong luu.
 */
@RestController
@RequestMapping("/api")
class TheController {
    private final DichVuThe dv;
    private final KetNoiThe the;

    TheController(DichVuThe dv, KetNoiThe the) {
        this.dv = dv;
        this.the = the;
    }

    @GetMapping("/trang-thai")
    Map<String, Object> trangThai() {
        Map<String, Object> m = ok(dv.trangThai());
        m.put("cheDo", the.moTa());
        return m;
    }

    @PostMapping("/phat-hanh")
    Map<String, Object> phatHanh(@RequestBody Map<String, String> v) {
        return ok(dv.phatHanh(v.get("maThe")));
    }

    @PostMapping("/pin/xac-thuc")
    Map<String, Object> xacThucPin(@RequestBody Map<String, String> v) {
        dv.xacThucPin(v.get("pin"));
        return ok(null);
    }

    @PostMapping("/pin/doi")
    Map<String, Object> doiPin(@RequestBody Map<String, String> v) {
        dv.doiPin(v.get("pinCu"), v.get("pinMoi"));
        return ok(null);
    }

    @PostMapping("/pin/mo-khoa")
    Map<String, Object> moKhoaPin(@RequestBody Map<String, String> v) {
        dv.moKhoaPin(v.get("puk"), v.get("pinMoi"));
        return ok(null);
    }

    @GetMapping("/ho-so")
    Map<String, Object> docHoSo() {
        return ok(Map.of("hoSo", dv.docHoSo()));
    }

    @PutMapping("/ho-so")
    Map<String, Object> ghiHoSo(@RequestBody Map<String, String> v) {
        dv.ghiHoSo(v);
        return ok(null);
    }

    @GetMapping("/anh")
    Map<String, Object> docAnh() {
        return ok(Map.of("anh", dv.docAnh()));
    }

    @PutMapping("/anh")
    Map<String, Object> ghiAnh(@RequestBody Map<String, String> v) {
        dv.ghiAnh(v.get("anh"));
        return ok(null);
    }

    @GetMapping("/khoa-cong-khai")
    Map<String, Object> khoaCongKhai() {
        return ok(dv.khoaCongKhai());
    }

    @PostMapping("/rut-the")
    Map<String, Object> rutThe() {
        dv.rutThe();
        return ok(null);
    }

    @PostMapping("/the-moi")
    Map<String, Object> theMoi() {
        dv.theMoi();
        return ok(null);
    }

    /** Gui APDU tho (de go loi/demo). */
    @PostMapping("/apdu")
    Map<String, Object> apdu(@RequestBody Map<String, String> v) {
        return ok(Map.of("phanHoi", dv.guiTho(v.get("apdu"))));
    }

    private static Map<String, Object> ok(Map<String, ?> them) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", true);
        if (them != null) m.putAll(them);
        return m;
    }
}
