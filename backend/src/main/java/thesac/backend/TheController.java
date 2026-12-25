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
 * PIN chi di qua day xuong the, khong ghi log, khong luu.
 */
@RestController
@RequestMapping("/api")
class TheController {
    private final CacDauDoc cacDauDoc;
    private final jakarta.servlet.http.HttpServletRequest yeuCau; // proxy theo request dang xu ly

    TheController(CacDauDoc cacDauDoc, jakarta.servlet.http.HttpServletRequest yeuCau) {
        this.cacDauDoc = cacDauDoc;
        this.yeuCau = yeuCau;
    }

    /** Dau doc ung voi cong ma request nay goi vao (8090, 8091, ...). */
    private DichVuThe dv() { return cacDauDoc.theoCong(yeuCau.getLocalPort()); }

    @GetMapping("/trang-thai")
    Map<String, Object> trangThai() {
        Map<String, Object> m = ok(dv().trangThai());
        m.put("cheDo", dv().moTa());
        return m;
    }

    @PostMapping("/phat-hanh")
    Map<String, Object> phatHanh(@RequestBody Map<String, String> v) {
        return ok(dv().phatHanh(v.get("maThe"), v.get("khoaServer")));
    }

    /** Dot 2: quen PIN. Lay nonce | ban du phong tu the. */
    @PostMapping("/khoi-phuc/du-lieu")
    Map<String, Object> duLieuKhoiPhuc() {
        return ok(dv().layDuLieuKhoiPhuc());
    }

    /** Dot 2: nap K server tra ve. Body {"khoaMoi","chuKy"}. */
    @PostMapping("/khoi-phuc/nap")
    Map<String, Object> napKhoaKhoiPhuc(@RequestBody Map<String, Object> v) {
        dv().napKhoaKhoiPhuc(chuoi(v, "khoaMoi"), chuoi(v, "chuKy"));
        return ok(null);
    }

    /** 7b thu hoi: the cap nonce. */
    @PostMapping("/thu-hoi/nonce")
    Map<String, Object> nonceThuHoi() {
        return ok(dv().layNonceThuHoi());
    }

    /** 7b thu hoi: body {"chuKy"} (server ky). The xoa sach. */
    @PostMapping("/thu-hoi")
    Map<String, Object> thuHoi(@RequestBody Map<String, Object> v) {
        dv().thuHoi(chuoi(v, "chuKy"));
        return ok(null);
    }

    @PostMapping("/pin/xac-thuc")
    Map<String, Object> xacThucPin(@RequestBody Map<String, String> v) {
        dv().xacThucPin(v.get("pin"));
        return ok(null);
    }

    @PostMapping("/pin/doi")
    Map<String, Object> doiPin(@RequestBody Map<String, String> v) {
        dv().doiPin(v.get("pinCu"), v.get("pinMoi"));
        return ok(null);
    }

    @GetMapping("/ho-so")
    Map<String, Object> docHoSo() {
        return ok(Map.of("hoSo", dv().docHoSo()));
    }

    @PutMapping("/ho-so")
    Map<String, Object> ghiHoSo(@RequestBody Map<String, String> v) {
        dv().ghiHoSo(v);
        return ok(null);
    }

    @GetMapping("/anh")
    Map<String, Object> docAnh() {
        return ok(Map.of("anh", dv().docAnh()));
    }

    @PutMapping("/anh")
    Map<String, Object> ghiAnh(@RequestBody Map<String, String> v) {
        dv().ghiAnh(v.get("anh"));
        return ok(null);
    }

    @GetMapping("/khoa-cong-khai")
    Map<String, Object> khoaCongKhai() {
        return ok(dv().khoaCongKhai());
    }

    /** Moc 2: xac thuc the bang RSA. Khong can PIN. */
    @PostMapping("/xac-thuc-the")
    Map<String, Object> xacThucThe() {
        return ok(dv().xacThucThe());
    }

    /** Hop 16/12: the ky challenge do server sinh; server kiem. Body {"thachThuc": "<32 hex>"}. */
    @PostMapping("/ky-thach-thuc")
    Map<String, Object> kyThachThuc(@RequestBody Map<String, Object> v) {
        return ok(dv().kyThachThuc(chuoi(v, "thachThuc")));
    }

    // ---------- Moc 3 buoc 1: vi va phien sac ----------

    @GetMapping("/vi")
    Map<String, Object> vi() { return ok(dv().vi()); }

    @PostMapping("/nap")
    Map<String, Object> nap(@RequestBody Map<String, Object> v) {
        return ok(dv().nap(so(v, "soTien"), chuoi(v, "maLenh")));
    }

    @PostMapping("/phien/bat-dau")
    Map<String, Object> batDauPhien(@RequestBody Map<String, Object> v) {
        dv().batDauPhien(chuoi(v, "maPhien"), so(v, "maTram"));
        return ok(null);
    }

    @PostMapping("/phien/ket-thuc")
    Map<String, Object> ketThucPhien(@RequestBody Map<String, Object> v) {
        return ok(dv().ketThucPhien(chuoi(v, "maPhien"), so(v, "soTien"), so(v, "wh")));
    }

    @GetMapping("/phien")
    Map<String, Object> phien() { return ok(dv().phien()); }

    @GetMapping("/bien-nhan")
    Map<String, Object> bienNhan() { return ok(dv().bienNhanCuoi()); }

    private static long so(Map<String, Object> v, String ten) {
        Object o = v.get(ten);
        if (o instanceof Number n && n.doubleValue() == n.longValue()) return n.longValue();
        if (o instanceof String s && s.matches("-?\\d{1,18}")) return Long.parseLong(s);
        throw new LoiThe(400, "Thiếu hoặc sai trường " + ten);
    }

    private static String chuoi(Map<String, Object> v, String ten) {
        Object o = v.get(ten);
        return o == null ? null : o.toString();
    }

    @PostMapping("/rut-the")
    Map<String, Object> rutThe() {
        dv().rutThe();
        return ok(null);
    }

    @PostMapping("/the-moi")
    Map<String, Object> theMoi() {
        dv().theMoi();
        return ok(null);
    }

    // ---- Dau doc gia lap giu nhieu the ----

    @GetMapping("/the-gia")
    Map<String, Object> danhSachTheGia() {
        return ok(Map.of("the", dv().danhSachTheGia(), "cheDo", dv().moTa()));
    }

    @PostMapping("/the-gia/cam")
    Map<String, Object> camTheGia(@RequestBody Map<String, Object> v) {
        dv().camTheGia((int) so(v, "so"));
        return ok(null);
    }

    @PostMapping("/the-gia/rut-ra")
    Map<String, Object> rutTheRa() {
        dv().rutTheRa();
        return ok(null);
    }

    /** Gui APDU tho (de go loi/demo). */
    @PostMapping("/apdu")
    Map<String, Object> apdu(@RequestBody Map<String, String> v) {
        return ok(Map.of("phanHoi", dv().guiTho(v.get("apdu"))));
    }

    private static Map<String, Object> ok(Map<String, ?> them) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", true);
        if (them != null) m.putAll(them);
        return m;
    }
}
