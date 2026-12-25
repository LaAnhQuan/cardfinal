package thesac.backend;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** DichVuThe chay voi the jCardSim that (applet TheSacApplet). */
class DichVuTheTest {

    /** Khoa server RSA that (sinh mot lan): the ma ban du phong K bang no nen khoa gia bi tu choi. */
    static final byte[] KHOA_SERVER;
    static {
        try {
            KHOA_SERVER = CauHinhThe.taoModulusServer();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static DichVuThe moi() {
        return new DichVuThe(new TheJCardSim(), KHOA_SERVER);
    }

    static LoiThe loi(Executable e) { return assertThrows(LoiThe.class, e); }

    static Map<String, String> hoSoMau() {
        return Map.of("hoTen", "Nguyễn Văn Á", "soDienThoai", "0912345678",
            "bienSo", "30A-123.45", "loaiXe", "VinFast VF8", "congSac", "CCS2");
    }

    @Test
    void theTrang() {
        Map<String, Object> t = moi().trangThai();
        assertEquals(0, t.get("trangThai"));
        assertEquals("CHUA_PHAT_HANH", t.get("tenTrangThai"));
        assertNull(t.get("maThe"));
    }

    @Test
    void phatHanhDungPinMacDinh() { // hop 16/12: PIN mac dinh 111111, khong co PUK
        DichVuThe dv = moi();
        Map<String, Object> kq = dv.phatHanh("001260000011");
        assertEquals("111111", kq.get("pinMacDinh"));
        assertFalse(kq.containsKey("puk"));
        Map<String, Object> t = dv.trangThai();
        assertEquals(1, t.get("trangThai"));
        assertEquals("CHO_DOI_PIN", t.get("tenTrangThai"));
        assertEquals("001260000011", t.get("maThe"));
        assertEquals(5, t.get("lanPin"));
        assertFalse(t.containsKey("lanPuk"));
        dv.xacThucPin("111111");
        assertEquals(400, loi(() -> dv.doiPin("111111", "111111")).http);
    }

    @Test
    void maTheSaiKhongGuiXuongThe() {
        DichVuThe dv = moi();
        assertEquals(400, loi(() -> dv.phatHanh("AB000001")).http);
        assertEquals(400, loi(() -> dv.phatHanh("001260000012")).http); // sai so kiem tra Luhn
        assertEquals(400, loi(() -> dv.phatHanh("EV000001")).http);     // dang ma cu
        assertEquals(0, dv.trangThai().get("trangThai"));
    }

    @Test
    void phatHanhLan2BiTuChoi() {
        DichVuThe dv = moi();
        dv.phatHanh("001260000011");
        LoiThe e = loi(() -> dv.phatHanh("001260000029"));
        assertEquals(409, e.http);
        assertEquals("6985", e.sw);
    }

    @Test
    void saiPinTraSoLanConLai() {
        DichVuThe dv = moi();
        dv.phatHanh("001260000011");
        LoiThe e = loi(() -> dv.xacThucPin("000000"));
        assertEquals(401, e.http);
        assertEquals("63C4", e.sw);
        assertEquals(4, e.conLai);
        assertTrue(e.getMessage().contains("còn 4 lần"), e.getMessage());
    }

    @Test
    void pinKhongPhaiChuSoKhongTruLanThu() {
        DichVuThe dv = moi();
        dv.phatHanh("001260000011");
        assertEquals(400, loi(() -> dv.xacThucPin("12a456")).http);
        assertEquals(400, loi(() -> dv.xacThucPin(null)).http);
        assertEquals(5, dv.trangThai().get("lanPin"));
    }

    @Test
    void quyTrinhTaiQuay() {
        DichVuThe dv = moi();
        String pin = (String) dv.phatHanh("001260000011").get("pinMacDinh");
        dv.xacThucPin(pin);
        dv.ghiHoSo(hoSoMau());
        dv.doiPin(pin, "654321");
        assertEquals("HOAT_DONG", dv.trangThai().get("tenTrangThai"));
        Map<String, Object> h = dv.docHoSo();
        assertEquals("Nguyễn Văn Á", h.get("hoTen"));
        assertEquals("0912345678", h.get("soDienThoai"));
        assertEquals("30A-123.45", h.get("bienSo"));
        assertEquals("VinFast VF8", h.get("loaiXe"));
        assertEquals("CCS2", h.get("congSac"));
    }

    @Test
    void hoSoQuaDai() {
        DichVuThe dv = moi();
        String pin = (String) dv.phatHanh("001260000011").get("pinMacDinh");
        dv.xacThucPin(pin);
        LoiThe e = loi(() -> dv.ghiHoSo(Map.of("hoTen", "x".repeat(65))));
        assertEquals(400, e.http);
        assertTrue(e.getMessage().contains("Họ tên"), e.getMessage());
    }

    @Test
    void docHoSoKhiChuaDoiPinTam() {
        DichVuThe dv = moi();
        String pin = (String) dv.phatHanh("001260000011").get("pinMacDinh");
        dv.xacThucPin(pin);
        assertEquals(409, loi(dv::docHoSo).http);
    }

    @Test
    void rutTheThiPhaiNhapLaiPin() {
        DichVuThe dv = moi();
        String pin = (String) dv.phatHanh("001260000011").get("pinMacDinh");
        dv.xacThucPin(pin);
        dv.doiPin(pin, "654321");
        dv.rutThe();
        LoiThe e = loi(dv::docHoSo);
        assertEquals(403, e.http);
        assertEquals("6982", e.sw);
    }

    @Test
    void doiPinTrungPinCu() {
        DichVuThe dv = moi();
        String pin = (String) dv.phatHanh("001260000011").get("pinMacDinh");
        dv.xacThucPin(pin);
        assertEquals(400, loi(() -> dv.doiPin(pin, pin)).http);
    }

    @Test
    void sai5LanThiKhoaPinChoAdminKhoiPhuc() {
        DichVuThe dv = moi();
        dv.phatHanh("001260000011");
        for (int i = 4; i >= 0; i--) assertEquals(i, loi(() -> dv.xacThucPin("000000")).conLai);
        LoiThe e = loi(() -> dv.xacThucPin("111111"));
        assertEquals(403, e.http);
        assertEquals("6983", e.sw);
        assertTrue(e.getMessage().contains("admin"), e.getMessage());
    }

    @Test
    void khoaCongKhai() {
        DichVuThe dv = moi();
        assertEquals(409, loi(dv::khoaCongKhai).http);
        dv.phatHanh("001260000011");
        assertEquals(256, ((String) dv.khoaCongKhai().get("modulus")).length());
    }

    @Test
    void guiApduTho() {
        String r = moi().guiTho("80 01 00 00 1D");
        assertEquals(31 * 2, r.length());
        assertTrue(r.endsWith("9000"));
    }

    @Test
    void theMoiLaTheTrang() {
        DichVuThe dv = moi();
        dv.phatHanh("001260000011");
        dv.theMoi();
        assertEquals(0, dv.trangThai().get("trangThai"));
    }
}
