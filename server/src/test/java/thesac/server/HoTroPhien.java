package thesac.server;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import thesac.server.du_lieu.PhienSacRepository;

/** Lop cha cho test phien sac / doi soat sac: ham tao phien va goi cac buoc. */
abstract class HoTroPhien extends HoTroTest {
    @Autowired protected PhienSacRepository phienRepo;

    protected JsonNode taoPhien(String maThe, int maTram) throws Exception {
        return goiPost("/api/phien", Map.of("maThe", maThe, "maTram", maTram), 200);
    }

    protected long taoPhienMa(String maThe) throws Exception {
        return Long.parseLong(taoPhien(maThe, 1).get("maPhien").asText());
    }

    protected JsonNode batDau(long maPhien, int ma) throws Exception {
        return goiPost("/api/phien/" + maPhien + "/bat-dau", null, ma);
    }

    protected JsonNode tienDo(long maPhien, long wh, int ma) throws Exception {
        return goiPost("/api/phien/" + maPhien + "/tien-do", Map.of("wh", wh), ma);
    }

    protected JsonNode ketThuc(long maPhien, long wh, int ma) throws Exception {
        return goiPost("/api/phien/" + maPhien + "/ket-thuc", Map.of("wh", wh), ma);
    }

    protected JsonNode guiBienNhan(byte[] b, int ma) throws Exception {
        return goiPost("/api/bien-nhan", Map.of("hex", BienNhanMau.hex(b)), ma);
    }

    /** Tao phien tram 1, bat dau, ket thuc voi wh; tra ma phien. */
    protected long phienChoBienNhan(String maThe, long wh) throws Exception {
        long p = taoPhienMa(maThe);
        batDau(p, 200);
        ketThuc(p, wh, 200);
        return p;
    }
}
