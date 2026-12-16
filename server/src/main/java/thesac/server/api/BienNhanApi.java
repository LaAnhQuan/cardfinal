package thesac.server.api;

import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import thesac.server.dich_vu.DoiSoat;
import thesac.server.du_lieu.BienNhanRepository;
import thesac.server.du_lieu.KetQuaDoiSoat;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** POST /api/bien-nhan: { hex } 46 hoac 174 byte → ketQua, ghiChu, soDuServer. */
@RestController
@RequestMapping("/api/bien-nhan")
class BienNhanApi {
    private final DoiSoat doiSoat;
    private final BienNhanRepository repo;

    BienNhanApi(DoiSoat doiSoat, BienNhanRepository repo) {
        this.doiSoat = doiSoat;
        this.repo = repo;
    }

    /** Danh sach bien nhan (admin), moi nhat truoc; ?ketQua=CAN_XEM de loc. */
    @GetMapping
    Map<String, Object> danhSach(@RequestParam(required = false) String ketQua) {
        List<Map<String, Object>> ds = repo.findAll(Sort.by(Sort.Direction.DESC, "id")).stream()
            .filter(b -> ketQua == null || ketQua.isBlank() || b.getKetQua() == KetQuaDoiSoat.valueOf(ketQua))
            .limit(500)
            .map(b -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", b.getId());
                m.put("maThe", b.getMaThe());
                m.put("counter", b.getCounter());
                m.put("loai", b.getLoai());
                m.put("maThamChieu", Long.toString(b.getMaThamChieu()));
                m.put("soTien", b.getSoTien());
                m.put("soDuSau", b.getSoDuSau());
                m.put("ketQua", b.getKetQua().name());
                m.put("ghiChu", b.getGhiChu());
                m.put("nhanLuc", String.valueOf(b.getNhanLuc()));
                return m;
            }).toList();
        return TraLoi.ok(Map.of("bienNhan", ds));
    }

    record YeuCauBienNhan(String hex) {}

    @PostMapping
    Map<String, Object> nhan(@RequestBody YeuCauBienNhan v) {
        return TraLoi.ok(doiSoat.nhan(v.hex()));
    }
}
