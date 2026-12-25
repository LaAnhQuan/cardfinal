package thesac;

import static org.junit.jupiter.api.Assertions.*;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.RSAPublicKeySpec;
import org.junit.jupiter.api.Test;

/** Moc 2: AUTHENTICATE (INS 04) - the ky "EVA1" | ma the | R bang SHA-256 + PKCS#1 v1.5. */
class XacThucTest {
    static final int AUTH = 0x04;

    static byte[] r(int seed) {
        byte[] r = new byte[16];
        new java.util.Random(seed).nextBytes(r);
        return r;
    }

    static PublicKey khoaCongKhai(TheGia the) throws Exception {
        assertEquals(0x9000, the.gui(0x03, null, 128));
        return KeyFactory.getInstance("RSA").generatePublic(
            new RSAPublicKeySpec(new BigInteger(1, the.duLieu()), BigInteger.valueOf(65537)));
    }

    static boolean kiem(PublicKey k, String maThe, byte[] r, byte[] chuKy) throws Exception {
        ByteArrayOutputStream m = new ByteArrayOutputStream();
        m.write("EVA1".getBytes());
        m.write(maThe.getBytes());
        m.write(r);
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initVerify(k);
        s.update(m.toByteArray());
        return s.verify(chuKy);
    }

    @Test
    void theTrang6985() {
        assertEquals(0x6985, new TheGia().gui(AUTH, r(1), 128));
    }

    @Test
    void saiDoDai6700() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x6700, the.gui(AUTH, new byte[15], 128));
    }

    @Test
    void chuKyKiemDungKhongCanPin() throws Exception {
        TheGia the = DuLieuMau.theDaPhatHanh(); // chua VERIFY
        PublicKey k = khoaCongKhai(the);
        assertEquals(0x9000, the.gui(AUTH, r(1), 128));
        assertEquals(128, the.duLieu().length);
        assertTrue(kiem(k, DuLieuMau.MA_THE, r(1), the.duLieu()));
    }

    @Test
    void chuKyKhongDungChoRKhac() throws Exception {
        TheGia the = DuLieuMau.theDaPhatHanh();
        PublicKey k = khoaCongKhai(the);
        the.gui(AUTH, r(1), 128);
        byte[] ky1 = the.duLieu();
        assertFalse(kiem(k, DuLieuMau.MA_THE, r(2), ky1));
        the.gui(AUTH, r(2), 128);
        assertNotEquals(TheGia.hex(ky1), TheGia.hex(the.duLieu()));
    }

    @Test
    void chuKyKhongDungChoMaTheKhac() throws Exception {
        TheGia the = DuLieuMau.theDaPhatHanh();
        PublicKey k = khoaCongKhai(the);
        the.gui(AUTH, r(1), 128);
        assertFalse(kiem(k, "001260000029", r(1), the.duLieu()));
    }

    @Test
    void khongLamMatKhoaK() throws Exception {
        TheGia the = DuLieuMau.theDaDoiPin();
        assertEquals(0x9000, the.gui(0x21, HoSoTest.hoSoMau(), -1));
        assertEquals(0x9000, the.gui(AUTH, r(3), 128));
        assertEquals(0x9000, the.gui(0x20, null, 128));
        assertArrayEquals(HoSoTest.hoSoMau(), the.duLieu());
    }

    @Test
    void chayDuocOMoiTrangThaiDaPhatHanh() throws Exception {
        TheGia the = DuLieuMau.theDaDoiPin(); // HOAT_DONG
        PublicKey k = khoaCongKhai(the);
        the.camLai();
        assertEquals(0x9000, the.gui(AUTH, r(4), 128));
        assertTrue(kiem(k, DuLieuMau.MA_THE, r(4), the.duLieu()));
    }
}
