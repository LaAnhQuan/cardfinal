package thesac.server.api;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import thesac.server.LoiNghiepVu;
import thesac.server.dich_vu.DichVuTram;

/** GET /api/tram/{maTram}: thong tin tram, gia hien hanh, so du toi thieu. */
@RestController
@RequestMapping("/api/tram")
class TramApi {
    private final DichVuTram dv;

    TramApi(DichVuTram dv) {
        this.dv = dv;
    }

    @GetMapping("/{maTram}")
    Map<String, Object> doc(@PathVariable String maTram) {
        long ma = TraLoi.docMa(maTram, "Mã trạm");
        if (ma > Integer.MAX_VALUE) throw LoiNghiepVu.khongCo("Không có trạm " + maTram);
        return TraLoi.ok(dv.thongTin((int) ma));
    }
}
