package thesac.server;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import thesac.server.du_lieu.BienNhan;
import thesac.server.du_lieu.BienNhanRepository;
import thesac.server.du_lieu.KetQuaDoiSoat;
import thesac.server.du_lieu.LenhNapRepository;
import thesac.server.du_lieu.The;
import thesac.server.du_lieu.TrangThaiLenh;

/** T036 (+ T062 phan nap): doi soat bien nhan nap tien. */
class DoiSoatNapTest extends HoTroTest {
    @Autowired LenhNapRepository lenhRepo;
    @Autowired BienNhanRepository bienNhanRepo;

    long taoLenh(String maThe, long soTien) throws Exception {
        JsonNode kq = goiPost("/api/lenh-nap", Map.of("maThe", maThe, "soTien", soTien, "hinhThuc", "TIEN_MAT"), 200);
        return Long.parseLong(kq.get("maLenh").asText());
    }

    JsonNode gui(byte[] b, int ma) throws Exception {
        return goiPost("/api/bien-nhan", Map.of("hex", BienNhanMau.hex(b)), ma);
    }

    @Test
    void napHopLe() throws Exception {
        String ma = taoThe();
        long lenh = taoLenh(ma, 500_000);
        byte[] bn = BienNhanMau.nap(ma, 1, lenh, 500_000, 500_000, 0);
        JsonNode kq = gui(BienNhanMau.kemChuKy(bn, null), 200);
        assertTrue(kq.get("ok").asBoolean());
        assertEquals("HOP_LE", kq.get("ketQua").asText());
        assertEquals(500_000, kq.get("soDuServer").asLong());

        The t = theRepo.findById(ma).orElseThrow();
        assertEquals(500_000, t.getSoDu());
        assertEquals(1, t.getCounterCuoi());
        assertEquals(TrangThaiLenh.DA_NAP, lenhRepo.findById(lenh).orElseThrow().getTrangThai());

        BienNhan d = bienNhanRepo.findByMaTheAndCounter(ma, 1).orElseThrow();
        assertEquals(KetQuaDoiSoat.HOP_LE, d.getKetQua());
        assertEquals(1, d.getLoai());
        assertEquals(lenh, d.getMaThamChieu());
        assertEquals(500_000, d.getSoTien());
        assertEquals(500_000, d.getSoDuSau());
        assertEquals(BienNhanMau.THOI_DIEM, d.getThoiDiem());
        assertArrayEquals(bn, d.getDuLieuGoc());
        assertArrayEquals(BienNhanMau.ky(bn), d.getChuKy(), "luu chu ky cua the");
    }

    @Test
    void chuKySaiKhongGhiNhan() throws Exception {
        String ma = taoThe();
        long lenh = taoLenh(ma, 100_000);
        byte[] ck = new byte[128];
        ck[5] = 7;
        JsonNode kq = gui(BienNhanMau.kemChuKy(BienNhanMau.nap(ma, 1, lenh, 100_000, 100_000, 0), ck), 200);
        assertEquals("CAN_XEM", kq.get("ketQua").asText());
        assertTrue(kq.get("ghiChu").asText().contains("Chữ ký"), kq.toString());
        assertEquals(0, bienNhanRepo.countByMaThe(ma));
        assertEquals(0, theRepo.findById(ma).orElseThrow().getSoDu());
    }

    @Test
    void bienNhanGiaSuaSoTienBiChan() throws Exception {
        String ma = taoThe();
        long lenh = taoLenh(ma, 100_000);
        byte[] that = BienNhanMau.nap(ma, 1, lenh, 100_000, 100_000, 0);
        byte[] ck = BienNhanMau.ky(that);
        byte[] gia = BienNhanMau.nap(ma, 1, lenh, 100_000, 9_000_000, 0);   // sua so du sau, giu chu ky cu
        assertEquals("CAN_XEM", gui(BienNhanMau.kemChuKy(gia, ck), 200).get("ketQua").asText());
        assertEquals(0, theRepo.findById(ma).orElseThrow().getSoDu());
        // ban that van duoc nhan
        assertEquals("HOP_LE", gui(BienNhanMau.kemChuKy(that, ck), 200).get("ketQua").asText());
        assertEquals(100_000, theRepo.findById(ma).orElseThrow().getSoDu());
    }

    @Test
    void khongChuKyKhongGhiNhan() throws Exception {
        String ma = taoThe();
        long lenh = taoLenh(ma, 100_000);
        byte[] bn = BienNhanMau.nap(ma, 1, lenh, 100_000, 100_000, 0);
        goiPost("/api/bien-nhan", Map.of("hex", BienNhanMau.hexTho(bn)), 200);           // 50 byte tran
        goiPost("/api/bien-nhan", Map.of("hex", BienNhanMau.hexTho(BienNhanMau.khongKy(bn))), 200);
        assertEquals(0, bienNhanRepo.countByMaThe(ma));
        assertEquals(0, theRepo.findById(ma).orElseThrow().getSoDu());
    }

    @Test
    void hexSai400() throws Exception {
        String ma = taoThe();
        byte[] bn = BienNhanMau.nap(ma, 1, 1, 1000, 1000, 0);
        goiPost("/api/bien-nhan", Map.of("hex", BienNhanMau.hex(bn).substring(2)), 400);   // 45 byte
        goiPost("/api/bien-nhan", Map.of("hex", BienNhanMau.hex(bn) + "00"), 400);         // 47 byte
        goiPost("/api/bien-nhan", Map.of("hex", "ZZ" + BienNhanMau.hex(bn).substring(2)), 400);
        goiPost("/api/bien-nhan", Map.of(), 400);
        gui(BienNhanMau.dung(1, 1, ma, 1, 1, 0, 1000, 0, 1000, 0, 1), 400);   // phien ban 1 (ma the 8 byte cu)
        gui(BienNhanMau.dung(2, 3, ma, 1, 1, 0, 1000, 0, 1000, 0, 1), 400);   // loai la
        assertEquals(0, bienNhanRepo.countByMaThe(ma));
    }

    @Test
    void maTheLa404() throws Exception {
        gui(BienNhanMau.nap("096999999970", 1, 1, 1000, 1000, 0), 404);
    }

    // ---- T062: gui lai, cung counter khac byte, lenh HUY ----

    @Test
    void guiLaiDungByteDaNhan() throws Exception {
        String ma = taoThe();
        long lenh = taoLenh(ma, 300_000);
        byte[] bn = BienNhanMau.nap(ma, 1, lenh, 300_000, 300_000, 0);
        assertEquals("HOP_LE", gui(bn, 200).get("ketQua").asText());
        JsonNode kq = gui(BienNhanMau.kemChuKy(bn, null), 200);
        assertEquals("DA_NHAN", kq.get("ketQua").asText());
        assertEquals(300_000, kq.get("soDuServer").asLong());
        assertEquals(1, bienNhanRepo.countByMaThe(ma));
        assertEquals(300_000, theRepo.findById(ma).orElseThrow().getSoDu());
    }

    @Test
    void cungCounterKhacByteCanXemKhongTinh() throws Exception {
        String ma = taoThe();
        long lenh = taoLenh(ma, 300_000);
        gui(BienNhanMau.nap(ma, 1, lenh, 300_000, 300_000, 0), 200);
        JsonNode kq = gui(BienNhanMau.nap(ma, 1, lenh, 900_000, 900_000, 0), 200);
        assertEquals("CAN_XEM", kq.get("ketQua").asText());
        assertTrue(kq.get("ghiChu").asText().length() > 0);
        assertEquals(300_000, kq.get("soDuServer").asLong());
        assertEquals(1, bienNhanRepo.countByMaThe(ma));
        assertEquals(300_000, theRepo.findById(ma).orElseThrow().getSoDu());
    }

    @Test
    void lenhDaHuyVanTinhNhungCanXem() throws Exception {
        String ma = taoThe();
        long lenh = taoLenh(ma, 200_000);
        goiPost("/api/lenh-nap/" + lenh + "/huy", null, 200);
        JsonNode kq = gui(BienNhanMau.nap(ma, 1, lenh, 200_000, 200_000, 0), 200);
        assertEquals("CAN_XEM", kq.get("ketQua").asText());
        assertTrue(kq.get("ghiChu").asText().contains("đến sau khi đã hủy"));
        assertEquals(200_000, theRepo.findById(ma).orElseThrow().getSoDu());
        assertEquals(TrangThaiLenh.DA_NAP, lenhRepo.findById(lenh).orElseThrow().getTrangThai());
    }

    @Test
    void lenhKhongTonTaiCanXem() throws Exception {
        String ma = taoThe();
        JsonNode kq = gui(BienNhanMau.nap(ma, 1, 999_999_999L, 50_000, 50_000, 0), 200);
        assertEquals("CAN_XEM", kq.get("ketQua").asText());
        assertEquals(50_000, kq.get("soDuServer").asLong());
    }

    @Test
    void lenhCuaTheKhacCanXem() throws Exception {
        String ma = taoThe();
        long lenhTheKhac = taoLenh(taoThe(), 50_000);
        JsonNode kq = gui(BienNhanMau.nap(ma, 1, lenhTheKhac, 50_000, 50_000, 0), 200);
        assertEquals("CAN_XEM", kq.get("ketQua").asText());
        assertEquals(TrangThaiLenh.TAO, lenhRepo.findById(lenhTheKhac).orElseThrow().getTrangThai());
    }
}
