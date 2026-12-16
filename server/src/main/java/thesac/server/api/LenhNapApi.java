package thesac.server.api;

import java.util.Map;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import thesac.server.dich_vu.DichVuNap;

/** POST /api/lenh-nap, POST /api/lenh-nap/{maLenh}/huy. Ma lenh di dang chuoi so thap phan. */
@RestController
@RequestMapping("/api/lenh-nap")
class LenhNapApi {
    private final DichVuNap dv;

    LenhNapApi(DichVuNap dv) {
        this.dv = dv;
    }

    record YeuCauTaoLenh(String maThe, Long soTien, String hinhThuc) {}

    @PostMapping
    Map<String, Object> tao(@RequestBody YeuCauTaoLenh v) {
        long ma = dv.taoLenh(v.maThe(), v.soTien(), v.hinhThuc());
        return TraLoi.ok(Map.of("maLenh", String.valueOf(ma)));
    }

    @PostMapping("/{maLenh}/huy")
    Map<String, Object> huy(@PathVariable String maLenh) {
        dv.huy(TraLoi.docMa(maLenh, "Mã lệnh"));
        return TraLoi.ok(null);
    }
}
