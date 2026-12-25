package thesac.backend;

import static org.junit.jupiter.api.Assertions.*;
import static thesac.backend.DichVuTheTest.loi;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Ham vi va phien sac cua DichVuThe tren the jCardSim. */
class ViBridgeTest {

    /** Phat hanh, doi PIN tam -> 654321, VERIFY lai: san sang nap/sac. */
    static DichVuThe sanSang() {
        DichVuThe dv = DichVuTheTest.moi();
        String pin = (String) dv.phatHanh("001260000011").get("pinMacDinh");
        dv.xacThucPin(pin);
        dv.doiPin(pin, "654321");
        dv.xacThucPin("654321");
        return dv;
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> bn(Map<String, Object> kq) { return (Map<String, Object>) kq.get("bienNhan"); }

    @Test
    void trangThaiCoPhanVi() {
        Map<String, Object> t = sanSang().trangThai();
        assertEquals(0, t.get("hang"));
        assertEquals(false, t.get("coPhien"));
        assertEquals(0L, t.get("counter"));
        assertEquals("0", t.get("maLenhCuoi"));
    }

    @Test
    void theMoiPhatHanh() {
        DichVuThe dv = sanSang();
        Map<String, Object> v = dv.vi();
        assertEquals(0L, v.get("soDu"));
        assertEquals(0L, v.get("tongChi"));
        assertEquals(0, v.get("hang"));
        assertEquals(false, dv.phien().get("coPhien"));
        assertNull(dv.phien().get("maPhien"));
        assertNull(dv.bienNhanCuoi().get("bienNhan"));
    }

    @Test
    void napTraBienNhan() {
        DichVuThe dv = sanSang();
        long truoc = System.currentTimeMillis() / 1000;
        Map<String, Object> b = bn(dv.nap(500_000, "1"));
        assertEquals(1, b.get("loai"));
        assertEquals(1L, b.get("counter"));
        assertEquals("1", b.get("maThamChieu"));
        assertEquals(500_000L, b.get("soDuSau"));
        assertTrue((Long) b.get("thoiDiem") >= truoc);
        assertEquals(500_000L, dv.vi().get("soDu"));
        assertEquals("1", dv.trangThai().get("maLenhCuoi"));
        assertEquals(b, dv.bienNhanCuoi().get("bienNhan"));
    }

    @Test
    void napKiemDauVao() {
        DichVuThe dv = sanSang();
        assertEquals(400, loi(() -> dv.nap(0, "1")).http);
        assertEquals(400, loi(() -> dv.nap(50_000_001, "1")).http);
        assertEquals(400, loi(() -> dv.nap(1000, "-5")).http);
        assertEquals(400, loi(() -> dv.nap(1000, "abc")).http);
        assertEquals(0L, dv.trangThai().get("counter"));
    }

    @Test
    void napVuotToiDaRaCauDung() {
        DichVuThe dv = sanSang();
        dv.nap(49_900_000, "1");
        LoiThe e = loi(() -> dv.nap(200_000, "2"));
        assertEquals("6A84", e.sw);
        assertEquals("Số dư sau khi nạp vượt mức tối đa 50.000.000 đ", e.getMessage());
    }

    @Test
    void napMaCuRaCauDung() {
        DichVuThe dv = sanSang();
        dv.nap(1000, "5");
        assertEquals("Mã lệnh nạp cũ hoặc số tiền bằng 0", loi(() -> dv.nap(1000, "4")).getMessage());
    }

    @Test
    void phienDayDu() {
        DichVuThe dv = sanSang();
        dv.nap(500_000, "1");
        dv.batDauPhien("8146000000000001", 1);
        Map<String, Object> p = dv.phien();
        assertEquals(true, p.get("coPhien"));
        assertEquals("8146000000000001", p.get("maPhien"));
        assertEquals(1L, p.get("maTram"));
        assertEquals(true, dv.trangThai().get("coPhien"));

        Map<String, Object> b = bn(dv.ketThucPhien("8146000000000001", 12_500, 3_500));
        assertEquals(2, b.get("loai"));
        assertEquals(12_500L, b.get("soTien"));
        assertEquals(3_500L, b.get("wh"));
        assertEquals(487_500L, b.get("soDuSau"));
        assertEquals(false, dv.phien().get("coPhien"));
    }

    @Test
    void phienLoiRaCauDung() {
        DichVuThe dv = sanSang();
        LoiThe e = loi(() -> dv.batDauPhien("1", 1));
        assertEquals("Số dư bằng 0, không thể bắt đầu sạc", e.getMessage());
        dv.nap(500_000, "1");
        dv.batDauPhien("7", 1);
        assertEquals(409, loi(() -> dv.batDauPhien("8", 1)).http); // 6985: dang co phien
        assertEquals("Mã phiên không khớp", loi(() -> dv.ketThucPhien("8", 100, 1)).getMessage());
        dv.ketThucPhien("7", 100, 1);
        dv.nap(1000, "2");
        LoiThe lai = loi(() -> dv.ketThucPhien("7", 100, 1));
        assertEquals("6A88", lai.sw);
        assertEquals(409, lai.http);
    }

    @Test
    void ketThucKiemDauVao() {
        DichVuThe dv = sanSang();
        assertEquals(400, loi(() -> dv.ketThucPhien("1", -1, 0)).http);
        assertEquals(400, loi(() -> dv.ketThucPhien("1", 0, 0x1_0000_0000L)).http);
        assertEquals(400, loi(() -> dv.batDauPhien("1", 0)).http);
    }
}
