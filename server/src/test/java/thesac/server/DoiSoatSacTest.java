package thesac.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import thesac.server.du_lieu.BienNhanRepository;
import thesac.server.du_lieu.KetQuaDoiSoat;
import thesac.server.du_lieu.PhienSac;
import thesac.server.du_lieu.The;
import thesac.server.du_lieu.TrangThaiPhien;

/** T049 (sac hop le, sai tram), T056 (tien it hon), T062 (gui lai, phien HUY), T070 (hang). */
class DoiSoatSacTest extends HoTroPhien {
    @Autowired BienNhanRepository bienNhanRepo;

    @Test
    void sacHopLe() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        long p = phienChoBienNhan(ma, 3_500);
        JsonNode kq = guiBienNhan(BienNhanMau.kemChuKy(BienNhanMau.sac(ma, 1, p, 1, 13_503, 3_500, 486_497, 13_503), null), 200);
        assertEquals("HOP_LE", kq.get("ketQua").asText());
        assertEquals(486_497, kq.get("soDuServer").asLong());

        PhienSac ph = phienRepo.findById(p).orElseThrow();
        assertEquals(TrangThaiPhien.KET_THUC, ph.getTrangThai());
        assertNotNull(ph.getKetThucLuc());
        The t = theRepo.findById(ma).orElseThrow();
        assertEquals(486_497, t.getSoDu());
        assertEquals(13_503, t.getTongChi());
        assertEquals(1, t.getCounterCuoi());
        assertEquals(0, t.getHang());
    }

    @Test
    void saiTramCanXem() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        long p = phienChoBienNhan(ma, 3_500);
        JsonNode kq = guiBienNhan(BienNhanMau.sac(ma, 1, p, 7, 13_503, 3_500, 486_497, 13_503), 200);
        assertEquals("CAN_XEM", kq.get("ketQua").asText());
        assertTrue(kq.get("ghiChu").asText().contains("trạm"));
        assertEquals(486_497, theRepo.findById(ma).orElseThrow().getSoDu());
    }

    @Test
    void phienCuaTheKhacHoacKhongCoCanXem() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        long pKhac = phienChoBienNhan(taoTheCoSoDu(500_000, 0, 0), 3_500);
        assertEquals("CAN_XEM", guiBienNhan(BienNhanMau.sac(ma, 1, pKhac, 1, 13_503, 3_500, 486_497, 13_503), 200)
            .get("ketQua").asText());
        assertEquals(TrangThaiPhien.CHO_BIEN_NHAN, phienRepo.findById(pKhac).orElseThrow().getTrangThai());
        assertEquals("CAN_XEM", guiBienNhan(BienNhanMau.sac(ma, 2, 123_456_789L, 1, 0, 0, 486_497, 13_503), 200)
            .get("ketQua").asText());
        assertEquals(2, theRepo.findById(ma).orElseThrow().getCounterCuoi());
    }

    @Test
    void bienNhanTruocKhiServerTinhTienCanXem() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        long p = taoPhienMa(ma);
        batDau(p, 200);
        JsonNode kq = guiBienNhan(BienNhanMau.sac(ma, 1, p, 1, 1_000, 300, 499_000, 1_000), 200);
        assertEquals("CAN_XEM", kq.get("ketQua").asText());
        assertEquals(TrangThaiPhien.KET_THUC, phienRepo.findById(p).orElseThrow().getTrangThai());
        assertEquals(499_000, theRepo.findById(ma).orElseThrow().getSoDu());
    }

    // ---- T056 ----

    @Test
    void tienItHonServerTinhCanXemNhungVanCapNhat() throws Exception {
        String ma = taoTheCoSoDu(10_000, 0, 0);
        The t = theRepo.findById(ma).orElseThrow();
        t.setSoDu(60_000);
        theRepo.save(t);
        long p = phienChoBienNhan(ma, 10_000);                 // server: min(38.580, 60.000) = 38.580
        // the chi tru duoc 30.000 (vd. so du thuc tren the thap hon)
        JsonNode kq = guiBienNhan(BienNhanMau.sac(ma, 1, p, 1, 30_000, 10_000, 0, 30_000), 200);
        assertEquals("CAN_XEM", kq.get("ketQua").asText());
        assertTrue(kq.get("ghiChu").asText().contains("38580"));
        assertEquals(0, kq.get("soDuServer").asLong());
        assertEquals(30_000, theRepo.findById(ma).orElseThrow().getTongChi());
        assertEquals(KetQuaDoiSoat.CAN_XEM, bienNhanRepo.findByMaTheAndCounter(ma, 1).orElseThrow().getKetQua());
    }

    // ---- T062 ----

    @Test
    void guiLaiDungByteDaNhan() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        long p = phienChoBienNhan(ma, 3_500);
        byte[] bn = BienNhanMau.sac(ma, 1, p, 1, 13_503, 3_500, 486_497, 13_503);
        guiBienNhan(bn, 200);
        JsonNode kq = guiBienNhan(bn, 200);
        assertEquals("DA_NHAN", kq.get("ketQua").asText());
        assertEquals(486_497, kq.get("soDuServer").asLong());
        assertEquals(1, bienNhanRepo.countByMaThe(ma));
    }

    @Test
    void cungCounterKhacByteKhongTinh() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        long p = phienChoBienNhan(ma, 3_500);
        guiBienNhan(BienNhanMau.sac(ma, 1, p, 1, 13_503, 3_500, 486_497, 13_503), 200);
        JsonNode kq = guiBienNhan(BienNhanMau.sac(ma, 1, p, 1, 1, 3_500, 499_999, 1), 200);
        assertEquals("CAN_XEM", kq.get("ketQua").asText());
        assertEquals(486_497, theRepo.findById(ma).orElseThrow().getSoDu());
        assertEquals(1, bienNhanRepo.countByMaThe(ma));
    }

    @Test
    void phienDaHuyVanTinhNhungCanXem() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        long p = taoPhienMa(ma);
        goiPost("/api/phien/" + p + "/huy", null, 200);
        JsonNode kq = guiBienNhan(BienNhanMau.sac(ma, 1, p, 1, 0, 0, 500_000, 0), 200);
        assertEquals("CAN_XEM", kq.get("ketQua").asText());
        assertTrue(kq.get("ghiChu").asText().contains("đến sau khi đã hủy"));
        assertEquals(TrangThaiPhien.KET_THUC, phienRepo.findById(p).orElseThrow().getTrangThai());
        assertEquals(1, theRepo.findById(ma).orElseThrow().getCounterCuoi());
    }

    // ---- T070 ----

    @Test
    void hangServerTinhTuTongChi() throws Exception {
        String ma = taoTheCoSoDu(500_000, 1_990_000, 0);
        long p = phienChoBienNhan(ma, 3_500);
        guiBienNhan(BienNhanMau.sac(ma, 1, p, 1, 13_503, 3_500, 486_497, 2_003_503), 200);
        assertEquals(1, theRepo.findById(ma).orElseThrow().getHang());

        long q = phienChoBienNhan(ma, 1_000_000);              // so tien = so du server (gioi han)
        long tien = phienRepo.findById(q).orElseThrow().getSoTien();
        guiBienNhan(BienNhanMau.sac(ma, 2, q, 1, tien, 1_000_000, 486_497 - tien, 5_000_000), 200);
        assertEquals(2, theRepo.findById(ma).orElseThrow().getHang());
    }

    @Test
    void hangKhongHa() throws Exception {
        String ma = taoTheCoSoDu(500_000, 5_000_000, 2);
        long p = phienChoBienNhan(ma, 1_000);
        long tien = phienRepo.findById(p).orElseThrow().getSoTien();
        // tong chi tren bien nhan (bat thuong) thap hon nguong Gold: hang van giu 2
        guiBienNhan(BienNhanMau.sac(ma, 1, p, 1, tien, 1_000, 500_000 - tien, 100_000), 200);
        assertEquals(2, theRepo.findById(ma).orElseThrow().getHang());
    }
}
