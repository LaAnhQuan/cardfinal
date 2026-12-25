package thesac.backend;

import static org.junit.jupiter.api.Assertions.*;
import static thesac.backend.DichVuTheTest.loi;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Dau doc gia lap giu nhieu the: rut ra van giu du lieu, cam lai phai nhap lai PIN. */
class DauDocNhieuTheTest {

    @Test
    void haiTheRiengBietGiuDuLieuKhiRutRa() {
        DichVuThe dv = ViBridgeTest.sanSang(); // the so 1: 001260000011, PIN 654321
        dv.nap(300_000, "1");

        dv.theMoi(); // the so 2 trang, the 1 rut ra
        assertEquals(0, dv.trangThai().get("trangThai"));
        String pin = (String) dv.phatHanh("001260000029").get("pinMacDinh");
        dv.xacThucPin(pin);
        dv.doiPin(pin, "222333");

        List<Map<String, Object>> ds = dv.danhSachTheGia();
        assertEquals(2, ds.size());
        assertEquals("001260000011", ds.get(0).get("maThe"));
        assertEquals(false, ds.get(0).get("dangCam"));
        assertEquals("001260000029", ds.get(1).get("maThe"));
        assertEquals(true, ds.get(1).get("dangCam"));

        dv.camTheGia(1);
        assertEquals("001260000011", dv.trangThai().get("maThe"));
        assertEquals("6982", loi(dv::vi).sw); // cam lai = phai nhap lai PIN
        dv.xacThucPin("654321");
        assertEquals(300_000L, dv.vi().get("soDu"));
    }

    @Test
    void rutRaThiDauDocTrong() {
        DichVuThe dv = DichVuTheTest.moi();
        dv.rutTheRa();
        LoiThe e = loi(dv::trangThai);
        assertEquals(409, e.http);
        assertEquals("Chưa cắm thẻ vào đầu đọc", e.getMessage());
        assertEquals(false, dv.danhSachTheGia().get(0).get("dangCam"));
        dv.camTheGia(1);
        assertEquals(0, dv.trangThai().get("trangThai"));
    }

    @Test
    void camTheKhongCoThi404() {
        assertEquals(404, loi(() -> DichVuTheTest.moi().camTheGia(9)).http);
    }

    @Test
    void docDanhSachKhongLamMatPinTheDangCam() {
        DichVuThe dv = ViBridgeTest.sanSang();
        dv.theMoi();
        dv.camTheGia(1);
        dv.xacThucPin("654321");
        dv.danhSachTheGia();
        assertEquals(0L, dv.vi().get("soDu"));
    }

    /** Quay (8090) va tram (8091) dung chung kho the: cam the o tram thi the roi quay. */
    @Test
    void chuyenTheTuQuaySangTram() {
        KhoTheGia kho = new KhoTheGia();
        byte[] mod = DichVuTheTest.KHOA_SERVER;
        SoKhoaThe soKhoa = new SoKhoaThe();
        TheJCardSim dauQuay = new TheJCardSim(kho, 8090);
        TheJCardSim dauTram = new TheJCardSim(kho, 8091);
        DichVuThe quay = new DichVuThe(dauQuay, mod, soKhoa);
        DichVuThe tram = new DichVuThe(dauTram, mod, soKhoa);

        quay.theMoi();
        String pin = (String) quay.phatHanh("001260000052").get("pinMacDinh");
        quay.xacThucPin(pin);
        quay.doiPin(pin, "654321");
        quay.nap(200_000, "1");

        assertEquals(409, loi(tram::trangThai).http); // tram chua co the
        int so = (Integer) tram.danhSachTheGia().get(0).get("so");
        assertEquals(8090, tram.danhSachTheGia().get(0).get("oDauDoc"));
        tram.camTheGia(so);

        assertEquals(409, loi(quay::trangThai).http); // the da roi quay
        assertEquals("001260000052", tram.trangThai().get("maThe"));
        tram.xacThucPin("654321");
        assertEquals(200_000L, tram.vi().get("soDu"));
        assertEquals(true, tram.xacThucThe().get("thatThe")); // so khoa dung chung
    }
}
