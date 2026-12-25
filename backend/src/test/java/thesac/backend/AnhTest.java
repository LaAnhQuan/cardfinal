package thesac.backend;

import static thesac.backend.DichVuTheTest.loi;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Base64;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Anh dai dien: base64 JPEG toi da 8192 byte, bridge chia goi 240 byte. */
class AnhTest {

    /** JPEG gia: bat dau FF D8, n byte. */
    static byte[] jpeg(int n) {
        byte[] a = new byte[n];
        new Random(n).nextBytes(a);
        a[0] = (byte) 0xFF;
        a[1] = (byte) 0xD8;
        return a;
    }

    static String b64(byte[] a) { return Base64.getEncoder().encodeToString(a); }

    /** The da phat hanh, da doi PIN, dang xac thuc. */
    static DichVuThe theSanSang() {
        DichVuThe dv = DichVuTheTest.moi();
        String pin = (String) dv.phatHanh("001260000011").get("pinMacDinh");
        dv.xacThucPin(pin);
        dv.doiPin(pin, "654321");
        return dv;
    }

    @Test
    void ghiRoiDocLai() {
        DichVuThe dv = theSanSang();
        byte[] a = jpeg(5000);
        dv.ghiAnh(b64(a));
        assertEquals(b64(a), dv.docAnh());
    }

    @Test
    void anhDung240ByteVanDocDu() {
        DichVuThe dv = theSanSang();
        byte[] a = jpeg(480);
        dv.ghiAnh(b64(a));
        assertEquals(b64(a), dv.docAnh());
    }

    @Test
    void chuaCoAnhTraChuoiRong() {
        assertEquals("", theSanSang().docAnh());
    }

    @Test
    void xoaAnh() {
        DichVuThe dv = theSanSang();
        dv.ghiAnh(b64(jpeg(1000)));
        dv.ghiAnh("");
        assertEquals("", dv.docAnh());
    }

    @Test
    void anhQuaLon400KhongGuiXuongThe() {
        DichVuThe dv = theSanSang();
        byte[] cu = jpeg(300);
        dv.ghiAnh(b64(cu));
        LoiThe e = loi(() -> dv.ghiAnh(b64(jpeg(8193))));
        assertEquals(400, e.http);
        assertTrue(e.getMessage().contains("8192"), e.getMessage());
        assertEquals(b64(cu), dv.docAnh());
    }

    @Test
    void khongPhaiJpeg400() {
        assertEquals(400, loi(() -> theSanSang().ghiAnh(b64(new byte[] {1, 2, 3}))).http);
    }

    @Test
    void base64Hong400() {
        assertEquals(400, loi(() -> theSanSang().ghiAnh("@@@")).http);
    }

    @Test
    void chuaNhapPin403() {
        DichVuThe dv = theSanSang();
        dv.rutThe();
        LoiThe e = loi(() -> dv.docAnh());
        assertEquals(403, e.http);
        assertEquals("6982", e.sw);
    }
}
