package thesac.server.api;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import thesac.server.dich_vu.DichVuNhatKy;
import thesac.server.dich_vu.DichVuQuanTri;
import thesac.server.dich_vu.DichVuThe;

/** Web Admin: tram, bang gia, danh sach den, thong ke, nhat ky. Phan quyen (ADMIN) o BoLocPhanQuyen. */
@RestController
class QuanTriApi {
    private final DichVuQuanTri dv;
    private final DichVuThe dvThe;
    private final DichVuNhatKy nhatKy;

    QuanTriApi(DichVuQuanTri dv, DichVuThe dvThe, DichVuNhatKy nhatKy) {
        this.dv = dv;
        this.dvThe = dvThe;
        this.nhatKy = nhatKy;
    }

    record YeuCauTram(Integer maTram, String ten, String loaiCong, Integer congSuatToiDaW, Boolean hoatDong) {}

    record YeuCauGia(String loaiCong, Long giaKwh, String hieuLucTu) {}

    record YeuCauKhoa(String lyDo) {}

    @GetMapping("/api/tram")
    Map<String, Object> dsTram() { return TraLoi.ok(Map.of("tram", dv.danhSachTram())); }

    @PostMapping("/api/tram")
    Map<String, Object> themTram(@RequestBody YeuCauTram v) {
        return TraLoi.ok(dv.luuTram(v.maTram(), v.ten(), v.loaiCong(), v.congSuatToiDaW(), v.hoatDong(), true));
    }

    @PostMapping("/api/tram/{maTram}")
    Map<String, Object> suaTram(@PathVariable int maTram, @RequestBody YeuCauTram v) {
        return TraLoi.ok(dv.luuTram(maTram, v.ten(), v.loaiCong(), v.congSuatToiDaW(), v.hoatDong(), false));
    }

    @GetMapping("/api/bang-gia")
    Map<String, Object> dsGia() { return TraLoi.ok(Map.of("gia", dv.lichSuGia())); }

    @PostMapping("/api/bang-gia")
    Map<String, Object> themGia(@RequestBody YeuCauGia v) {
        return TraLoi.ok(dv.themGia(v.loaiCong(), v.giaKwh(), v.hieuLucTu()));
    }

    @GetMapping("/api/danh-sach-den")
    Map<String, Object> danhSachDen() { return TraLoi.ok(Map.of("the", dvThe.danhSachDen())); }

    @PostMapping("/api/the/{maThe}/khoa")
    Map<String, Object> khoaThe(@PathVariable String maThe, @RequestBody YeuCauKhoa v) {
        dvThe.khoa(maThe, v.lyDo());
        return TraLoi.ok(null);
    }

    @GetMapping("/api/thong-ke")
    Map<String, Object> thongKe(@RequestParam(required = false) String tu, @RequestParam(required = false) String den) {
        return TraLoi.ok(dv.thongKe(tu, den));
    }

    @GetMapping("/api/nhat-ky")
    Map<String, Object> nhatKy(@RequestParam(required = false) String maThe, @RequestParam(required = false) String loai) {
        return TraLoi.ok(Map.of("nhatKy", nhatKy.danhSach(maThe, loai)));
    }

    @GetMapping("/api/nhat-ky/kiem")
    Map<String, Object> kiemNhatKy() { return TraLoi.ok(nhatKy.kiem()); }
}
