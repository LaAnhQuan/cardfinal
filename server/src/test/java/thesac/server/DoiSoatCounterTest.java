package thesac.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import thesac.server.du_lieu.BienNhan;
import thesac.server.du_lieu.BienNhanRepository;
import thesac.server.du_lieu.The;

/** T073: counter nhay coc, bien nhan den muon, so tien nap khac lenh. */
class DoiSoatCounterTest extends HoTroTest {
    @Autowired BienNhanRepository bienNhanRepo;

    long taoLenh(String maThe, long soTien) throws Exception {
        return Long.parseLong(goiPost("/api/lenh-nap", Map.of("maThe", maThe, "soTien", soTien, "hinhThuc", "QR"), 200)
            .get("maLenh").asText());
    }

    JsonNode gui(byte[] b) throws Exception {
        return goiPost("/api/bien-nhan", Map.of("hex", BienNhanMau.hex(b)), 200);
    }

    @Test
    void nhayCocRoiDenMuon() throws Exception {
        String ma = taoThe();
        long l1 = taoLenh(ma, 100_000);
        assertEquals("HOP_LE", gui(BienNhanMau.nap(ma, 1, l1, 100_000, 100_000, 0)).get("ketQua").asText());
        long l2 = taoLenh(ma, 200_000);
        long l3 = taoLenh(ma, 300_000);   // lenh 2 bi huy tu dong; the van nap duoc lenh 2 truoc do

        // counter 3 den truoc (counter 2 bi mat): nhan, ghi chu thieu counter 2
        JsonNode kq3 = gui(BienNhanMau.nap(ma, 3, l3, 300_000, 600_000, 0));
        assertTrue(kq3.get("ghiChu").asText().contains("Thiếu counter 2"), kq3.toString());
        assertEquals(600_000, kq3.get("soDuServer").asLong());
        The t = theRepo.findById(ma).orElseThrow();
        assertEquals(3, t.getCounterCuoi());
        assertEquals(600_000, t.getSoDu());

        // counter 2 den muon: luu, khong ghi de so du theo counter 3
        JsonNode kq2 = gui(BienNhanMau.nap(ma, 2, l2, 200_000, 300_000, 0));
        assertEquals(600_000, kq2.get("soDuServer").asLong());
        assertTrue(kq2.get("ghiChu").asText().contains("muộn"), kq2.toString());
        BienNhan d2 = bienNhanRepo.findByMaTheAndCounter(ma, 2).orElseThrow();
        assertEquals(300_000, d2.getSoDuSau());
        t = theRepo.findById(ma).orElseThrow();
        assertEquals(3, t.getCounterCuoi());
        assertEquals(600_000, t.getSoDu());
        assertEquals(3, bienNhanRepo.countByMaThe(ma));
    }

    @Test
    void nhayCocNhieuCounter() throws Exception {
        String ma = taoThe();
        long l = taoLenh(ma, 100_000);
        JsonNode kq = gui(BienNhanMau.nap(ma, 5, l, 100_000, 100_000, 0));
        assertTrue(kq.get("ghiChu").asText().contains("Thiếu counter 1–4"), kq.toString());
    }

    @Test
    void soTienNapKhacLenhCanXemNhungVanCapNhat() throws Exception {
        String ma = taoThe();
        long l = taoLenh(ma, 100_000);
        JsonNode kq = gui(BienNhanMau.nap(ma, 1, l, 150_000, 150_000, 0));
        assertEquals("CAN_XEM", kq.get("ketQua").asText());
        assertTrue(kq.get("ghiChu").asText().contains("khác lệnh"));
        assertEquals(150_000, kq.get("soDuServer").asLong());
        assertEquals(150_000, theRepo.findById(ma).orElseThrow().getSoDu());
    }
}
