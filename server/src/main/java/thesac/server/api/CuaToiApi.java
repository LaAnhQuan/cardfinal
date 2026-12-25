package thesac.server.api;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import thesac.server.dich_vu.DichVuCuaToi;

/** Trang chu the (chi vai tro CHU_THE — BoLocPhanQuyen kiem). Chu the xac dinh tu token, khong tu tham so. */
@RestController
@RequestMapping("/api/cua-toi")
class CuaToiApi {
    private final DichVuCuaToi dv;

    CuaToiApi(DichVuCuaToi dv) {
        this.dv = dv;
    }

    private long chuThe(HttpServletRequest req) { return dv.chuTheCua(NguoiDungApi.nguoiGoi(req).id()); }

    /** Ho so + cac the (so du theo server). */
    @GetMapping("/the")
    Map<String, Object> the(HttpServletRequest req) {
        return TraLoi.ok(dv.hoSoVaThe(chuThe(req)));
    }

    @GetMapping("/phien")
    Map<String, Object> phien(HttpServletRequest req) {
        return TraLoi.ok(Map.of("phien", dv.phien(chuThe(req))));
    }

    @GetMapping("/nap")
    Map<String, Object> nap(HttpServletRequest req) {
        return TraLoi.ok(Map.of("nap", dv.nap(chuThe(req))));
    }

    /** Bao mat the: server khoa the, tram khong mo phien moi, quay khong nap. Mo lai o quay. */
    @PostMapping("/the/{maThe}/bao-mat")
    Map<String, Object> baoMat(@PathVariable String maThe, HttpServletRequest req) {
        dv.baoMat(chuThe(req), maThe);
        return TraLoi.ok(null);
    }
}
