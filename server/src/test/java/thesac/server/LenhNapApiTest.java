package thesac.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import thesac.server.du_lieu.LenhNapRepository;
import thesac.server.du_lieu.TrangThaiLenh;

/** T034: tao lenh nap, huy lenh. */
class LenhNapApiTest extends HoTroTest {
    @Autowired LenhNapRepository lenhRepo;

    private long taoLenh(String maThe, long soTien) throws Exception {
        JsonNode kq = goiPost("/api/lenh-nap", Map.of("maThe", maThe, "soTien", soTien, "hinhThuc", "TIEN_MAT"), 200);
        assertTrue(kq.get("ok").asBoolean());
        assertTrue(kq.get("maLenh").isTextual(), "maLenh phai la chuoi so thap phan");
        return Long.parseLong(kq.get("maLenh").asText());
    }

    @Test
    void maLenhTangDan() throws Exception {
        String ma = taoThe();
        long a = taoLenh(ma, 100_000);
        long b = taoLenh(ma, 200_000);
        long c = taoLenh(taoThe(), 300_000);
        assertTrue(a > 0 && b > a && c > b);
        assertEquals(TrangThaiLenh.TAO, lenhRepo.findById(c).orElseThrow().getTrangThai());
    }

    @Test
    void hinhThucQrDuoc() throws Exception {
        goiPost("/api/lenh-nap", Map.of("maThe", taoThe(), "soTien", 100_000, "hinhThuc", "QR"), 200);
    }

    @Test
    void theLa404() throws Exception {
        JsonNode kq = goiPost("/api/lenh-nap", Map.of("maThe", "096999999988", "soTien", 100_000, "hinhThuc", "QR"), 404);
        assertFalse(kq.get("ok").asBoolean());
    }

    @Test
    void soTienSai400() throws Exception {
        String ma = taoThe();
        goiPost("/api/lenh-nap", Map.of("maThe", ma, "soTien", 0, "hinhThuc", "QR"), 400);
        goiPost("/api/lenh-nap", Map.of("maThe", ma, "soTien", -5, "hinhThuc", "QR"), 400);
        goiPost("/api/lenh-nap", Map.of("maThe", ma, "hinhThuc", "QR"), 400);
        goiPost("/api/lenh-nap", Map.of("maThe", ma, "soTien", 1000, "hinhThuc", "THE_TIN_DUNG"), 400);
        goiPost("/api/lenh-nap", Map.of("maThe", ma, "soTien", 1000), 400);
    }

    @Test
    void vuotSoDuToiDa400() throws Exception {
        String ma = taoTheCoSoDu(49_900_000, 0, 0);
        JsonNode kq = goiPost("/api/lenh-nap", Map.of("maThe", ma, "soTien", 200_000, "hinhThuc", "TIEN_MAT"), 400);
        assertTrue(kq.get("loi").asText().contains("50.000.000"));
        taoLenh(ma, 100_000); // vua dung 50.000.000 thi duoc
    }

    @Test
    void lenhMoiHuyLenhTaoCu() throws Exception {
        String ma = taoThe();
        long cu = taoLenh(ma, 100_000);
        long moi = taoLenh(ma, 200_000);
        assertEquals(TrangThaiLenh.HUY, lenhRepo.findById(cu).orElseThrow().getTrangThai());
        assertEquals(TrangThaiLenh.TAO, lenhRepo.findById(moi).orElseThrow().getTrangThai());
    }

    @Test
    void huyLenh() throws Exception {
        String ma = taoThe();
        long lenh = taoLenh(ma, 100_000);
        JsonNode kq = goiPost("/api/lenh-nap/" + lenh + "/huy", null, 200);
        assertTrue(kq.get("ok").asBoolean());
        assertEquals(TrangThaiLenh.HUY, lenhRepo.findById(lenh).orElseThrow().getTrangThai());
        goiPost("/api/lenh-nap/" + lenh + "/huy", null, 409);
        goiPost("/api/lenh-nap/987654321/huy", null, 404);
        goiPost("/api/lenh-nap/abc/huy", null, 400);
    }

    @Test
    void huyLenhDaNap409() throws Exception {
        String ma = taoThe();
        long lenh = taoLenh(ma, 100_000);
        goiPost("/api/bien-nhan", Map.of("hex", BienNhanMau.hex(BienNhanMau.nap(ma, 1, lenh, 100_000, 100_000, 0))), 200);
        assertEquals(TrangThaiLenh.DA_NAP, lenhRepo.findById(lenh).orElseThrow().getTrangThai());
        goiPost("/api/lenh-nap/" + lenh + "/huy", null, 409);
    }
}
