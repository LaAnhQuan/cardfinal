package thesac.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import thesac.server.du_lieu.BangGia;
import thesac.server.du_lieu.BangGiaRepository;
import thesac.server.du_lieu.Tram;
import thesac.server.du_lieu.TramRepository;
import thesac.server.du_lieu.TrangThaiPhien;

/** T047 (tao, bat dau, tien do, ket thuc), T054 (so du toi thieu), T064 (huy, goi lai, phien do), T070 (hang). */
class PhienApiTest extends HoTroPhien {
    private static final AtomicInteger SO_TRAM = new AtomicInteger(100);

    @Autowired TramRepository tramRepo;
    @Autowired BangGiaRepository giaRepo;

    /** Tram rieng voi loai cong rieng, de doi gia khong anh huong test khac. */
    private Tram taoTramRieng(long gia) {
        int ma = SO_TRAM.incrementAndGet();
        Tram t = new Tram();
        t.setMaTram(ma);
        t.setTen("Trạm thử " + ma);
        t.setLoaiCong("TG" + ma);
        t.setCongSuatToiDaW(22000);
        tramRepo.save(t);
        themGia(t.getLoaiCong(), gia, LocalDateTime.now().minusHours(1));
        return t;
    }

    private void themGia(String loaiCong, long gia, LocalDateTime tu) {
        BangGia g = new BangGia();
        g.setLoaiCong(loaiCong);
        g.setGiaKwh(gia);
        g.setHieuLucTu(tu);
        giaRepo.save(g);
    }

    // ---- T047 ----

    @Test
    void taoPhienDuTien() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        JsonNode kq = taoPhien(ma, 1);
        assertTrue(kq.get("ok").asBoolean());
        assertTrue(kq.get("maPhien").isTextual(), "maPhien phai la chuoi so thap phan");
        long p = Long.parseLong(kq.get("maPhien").asText());
        assertTrue(p > 0);
        assertEquals(3_858, kq.get("giaKwh").asLong());
        assertEquals(0, kq.get("phanTramGiam").asInt());
        assertEquals(500_000, kq.get("soDu").asLong());
        assertEquals(TrangThaiPhien.TAO, phienRepo.findById(p).orElseThrow().getTrangThai());
    }

    @Test
    void maPhienNgauNhienKhacNhau() throws Exception {
        long a = taoPhienMa(taoTheCoSoDu(500_000, 0, 0));
        long b = taoPhienMa(taoTheCoSoDu(500_000, 0, 0));
        assertNotEquals(a, b);
        assertNotEquals(a + 1, b, "ma phien khong tang dan");
    }

    @Test
    void theHoacTramLa404() throws Exception {
        goiPost("/api/phien", Map.of("maThe", "096999999962", "maTram", 1), 404);
        goiPost("/api/phien", Map.of("maThe", taoTheCoSoDu(500_000, 0, 0), "maTram", 9999), 404);
        goiPost("/api/phien", Map.of("maThe", taoTheCoSoDu(500_000, 0, 0)), 400);
    }

    @Test
    void doiGiaSauKhiTaoPhienGiuGiaCu() throws Exception {
        Tram t = taoTramRieng(1_000);
        String the1 = taoTheCoSoDu(500_000, 0, 0);
        long p = Long.parseLong(taoPhien(the1, t.getMaTram()).get("maPhien").asText());

        themGia(t.getLoaiCong(), 2_000, LocalDateTime.now().minusSeconds(1));
        themGia(t.getLoaiCong(), 9_000, LocalDateTime.now().plusDays(1));   // chua hieu luc

        assertEquals(1_000, goiGet("/api/phien/" + p, 200).get("giaKwh").asLong());
        batDau(p, 200);
        assertEquals(1_000, tienDo(p, 1_000, 200).get("soTien").asLong());
        assertEquals(2_000, taoPhien(taoTheCoSoDu(500_000, 0, 0), t.getMaTram()).get("giaKwh").asLong());
    }

    @Test
    void theConPhienDangSacHoacChoBienNhan409() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        long p = taoPhienMa(ma);
        batDau(p, 200);
        JsonNode kq = taoPhien409(ma);
        assertFalse(kq.get("ok").asBoolean());
        ketThuc(p, 100, 200);
        taoPhien409(ma);
    }

    private JsonNode taoPhien409(String ma) throws Exception {
        return goiPost("/api/phien", Map.of("maThe", ma, "maTram", 1), 409);
    }

    @Test
    void batDauChiTuTao() throws Exception {
        long p = taoPhienMa(taoTheCoSoDu(500_000, 0, 0));
        batDau(p, 200);
        assertEquals(TrangThaiPhien.DANG_SAC, phienRepo.findById(p).orElseThrow().getTrangThai());
        batDau(p, 409);
        batDau(123, 404);
    }

    @Test
    void tienDo() throws Exception {
        long p = taoPhienMa(taoTheCoSoDu(500_000, 0, 0));
        tienDo(p, 100, 409);                                   // con o TAO
        batDau(p, 200);
        assertEquals(13_503, tienDo(p, 3_500, 200).get("soTien").asLong());
        assertEquals(3_500, phienRepo.findById(p).orElseThrow().getWhCuoi());
        tienDo(p, 3_500, 200);                                 // bang thi duoc
        tienDo(p, 3_499, 400);                                 // giam → 400
        assertEquals(3_500, phienRepo.findById(p).orElseThrow().getWhCuoi());
        goiPost("/api/phien/" + p + "/tien-do", Map.of(), 400);
        tienDo(p, -1, 400);
    }

    @Test
    void ketThucVaDocPhien() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        long p = taoPhienMa(ma);
        batDau(p, 200);
        tienDo(p, 1_000, 200);
        assertEquals(13_503, ketThuc(p, 3_500, 200).get("soTien").asLong());

        JsonNode ph = goiGet("/api/phien/" + p, 200);
        assertEquals("CHO_BIEN_NHAN", ph.get("trangThai").asText());
        assertEquals(ma, ph.get("maThe").asText());
        assertEquals(1, ph.get("maTram").asInt());
        assertEquals(3_858, ph.get("giaKwh").asLong());
        assertEquals(0, ph.get("phanTramGiam").asInt());
        assertEquals(3_500, ph.get("whCuoi").asLong());
        assertEquals(13_503, ph.get("soTien").asLong());
        goiGet("/api/phien/42", 404);
        goiGet("/api/phien/abc", 400);
    }

    @Test
    void phienMoiChuaCoSoTien() throws Exception {
        long p = taoPhienMa(taoTheCoSoDu(500_000, 0, 0));
        JsonNode ph = goiGet("/api/phien/" + p, 200);
        assertEquals("TAO", ph.get("trangThai").asText());
        assertTrue(ph.get("soTien").isNull());
        assertEquals(0, ph.get("whCuoi").asLong());
    }

    // ---- T054: so du toi thieu, gioi han o /ket-thuc ----

    @Test
    void soDuDuoiToiThieu400() throws Exception {
        JsonNode kq = goiPost("/api/phien", Map.of("maThe", taoTheCoSoDu(49_999, 0, 0), "maTram", 1), 400);
        assertEquals("Số dư dưới 50.000 đ, vui lòng nạp tiền tại quầy", kq.get("loi").asText());
        taoPhien(taoTheCoSoDu(50_000, 0, 0), 1);
    }

    @Test
    void ketThucGioiHanBangSoDuServer() throws Exception {
        long p = taoPhienMa(taoTheCoSoDu(60_000, 0, 0));
        batDau(p, 200);
        assertEquals(77_160, tienDo(p, 20_000, 200).get("soTien").asLong());    // tien do: chua gioi han
        assertEquals(60_000, ketThuc(p, 20_000, 200).get("soTien").asLong());
        assertEquals(60_000, phienRepo.findById(p).orElseThrow().getSoTien());
    }

    // ---- T064: huy, goi lai /ket-thuc, phien do ----

    @Test
    void huyPhienTao() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        long p = taoPhienMa(ma);
        goiPost("/api/phien/" + p + "/huy", null, 200);
        assertEquals(TrangThaiPhien.HUY, phienRepo.findById(p).orElseThrow().getTrangThai());
        goiPost("/api/phien/" + p + "/huy", null, 409);
        ketThuc(p, 100, 409);                                   // HUY → 409
        batDau(p, 409);

        long q = taoPhienMa(ma);
        batDau(q, 200);
        goiPost("/api/phien/" + q + "/huy", null, 409);         // DANG_SAC → 409
        ketThuc(q, 0, 200);
        goiPost("/api/phien/" + q + "/huy", null, 409);         // CHO_BIEN_NHAN → 409
        goiPost("/api/phien/77/huy", null, 404);
    }

    @Test
    void ketThucGoiLaiTraSoCu() throws Exception {
        long p = taoPhienMa(taoTheCoSoDu(500_000, 0, 0));
        batDau(p, 200);
        assertEquals(13_503, ketThuc(p, 3_500, 200).get("soTien").asLong());
        assertEquals(13_503, ketThuc(p, 9_999, 200).get("soTien").asLong());
        assertEquals(3_500, phienRepo.findById(p).orElseThrow().getWhCuoi());
    }

    @Test
    void ketThucTuTao() throws Exception {
        long p = taoPhienMa(taoTheCoSoDu(500_000, 0, 0));
        assertEquals(3_858, ketThuc(p, 1_000, 200).get("soTien").asLong());
        assertEquals(TrangThaiPhien.CHO_BIEN_NHAN, phienRepo.findById(p).orElseThrow().getTrangThai());
    }

    @Test
    void ketThucWhNhoHonTienDo400() throws Exception {
        long p = taoPhienMa(taoTheCoSoDu(500_000, 0, 0));
        batDau(p, 200);
        tienDo(p, 2_000, 200);
        ketThuc(p, 1_000, 400);
        ketThuc(p, 2_000, 200);
    }

    @Test
    void docTheCoPhienDangMo() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        long p = taoPhienMa(ma);
        assertEquals(String.valueOf(p), goiGet("/api/the/" + ma, 200).get("phienDangMo").asText());
        batDau(p, 200);
        assertEquals(String.valueOf(p), goiGet("/api/the/" + ma, 200).get("phienDangMo").asText());
        ketThuc(p, 0, 200);
        assertEquals(String.valueOf(p), goiGet("/api/the/" + ma, 200).get("phienDangMo").asText());
        guiBienNhan(BienNhanMau.sac(ma, 1, p, 1, 0, 0, 500_000, 0), 200);
        assertTrue(goiGet("/api/the/" + ma, 200).get("phienDangMo").isNull());
    }

    // ---- T070: % giam theo hang server ----

    @Test
    void phanTramGiamTheoHangServer() throws Exception {
        assertEquals(5, taoPhien(taoTheCoSoDu(500_000, 2_000_000, 1), 1).get("phanTramGiam").asInt());
        assertEquals(10, taoPhien(taoTheCoSoDu(500_000, 5_000_000, 2), 1).get("phanTramGiam").asInt());
    }

    @Test
    void khongNhanHangTuRequest() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        JsonNode kq = goiPost("/api/phien", Map.of("maThe", ma, "maTram", 1, "hang", 2, "phanTramGiam", 10), 200);
        assertEquals(0, kq.get("phanTramGiam").asInt());
    }

    @Test
    void sauBienNhanLenSilverThiPhienSauGiam5() throws Exception {
        String ma = taoTheCoSoDu(500_000, 1_990_000, 0);
        long p = phienChoBienNhan(ma, 5_184);                   // 5.184 Wh * 3.858 = 19.999,87 → 19.999
        long tien = phienRepo.findById(p).orElseThrow().getSoTien();
        assertEquals(19_999, tien);
        // the tinh tong chi = 2.009.999 (sau khi nhan) – server tu tinh hang
        guiBienNhan(BienNhanMau.sac(ma, 1, p, 1, tien, 5_184, 500_000 - tien, 1_990_000 + tien), 200);
        assertEquals(1, theRepo.findById(ma).orElseThrow().getHang());
        assertEquals(5, taoPhien(ma, 1).get("phanTramGiam").asInt());
    }
}
