package thesac.server.api;

import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import thesac.server.dich_vu.DichVuXacThucThe;

/** Challenge-response xac thuc the (quay, tram, admin). */
@RestController
@RequestMapping("/api/xac-thuc-the")
class XacThucTheApi {
    private final DichVuXacThucThe dv;

    XacThucTheApi(DichVuXacThucThe dv) {
        this.dv = dv;
    }

    record YeuCauThachThuc(String maThe) {}

    record YeuCauKiem(String maThachThuc, String chuKy) {}

    @PostMapping("/thach-thuc")
    Map<String, Object> thachThuc(@RequestBody YeuCauThachThuc v) {
        return TraLoi.ok(dv.taoThachThuc(v.maThe()));
    }

    @PostMapping("/kiem")
    Map<String, Object> kiem(@RequestBody YeuCauKiem v) {
        return TraLoi.ok(dv.kiem(TraLoi.docMa(v.maThachThuc(), "maThachThuc"), v.chuKy()));
    }
}
