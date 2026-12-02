package thesac;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.RSAPublicKeySpec;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/** User Story 3: GET_PUBKEY (INS 03). */
class KhoaCongKhaiTest {

    @Test
    void theTrangBiTuChoi() { // 3.4
        assertEquals(0x6985, new TheGia().gui(0x03, null, 128));
    }

    @Test
    void sauPhatHanhCo128Byte() { // 3.1
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x9000, the.gui(0x03, null, 128));
        assertEquals(128, the.duLieu().length);
        assertTrue(the.duLieu()[0] < 0, "bit cao nhat phai bang 1");
    }

    @Test
    void layLaiVanGiongNhau() { // 3.2
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(0x03, null, 128);
        String lan1 = TheGia.hex(the.duLieu());
        the.gui(0x03, null, 128);
        assertEquals(lan1, TheGia.hex(the.duLieu()));
        the.camLai();
        the.gui(0x03, null, 128);
        assertEquals(lan1, TheGia.hex(the.duLieu()));
    }

    @Test
    @Disabled("jCardSim 3.0.6.0 sinh khoa RSA bang nguon ngau nhien co dinh (SecureRandomNullProvider): "
        + "moi the gia deu ra cung mot khoa. Kiem tra kich ban 3.3 tren JCIDE.")
    void haiTheKhacKhoa() { // 3.3
        TheGia a = DuLieuMau.theDaPhatHanh();
        TheGia b = DuLieuMau.theDaPhatHanh();
        a.gui(0x03, null, 128);
        b.gui(0x03, null, 128);
        assertNotEquals(TheGia.hex(a.duLieu()), TheGia.hex(b.duLieu()));
    }

    @Test
    void javaDocDuocKhoa() throws Exception { // chuan bi cho doi soat
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(0x03, null, 128);
        PublicKey k = KeyFactory.getInstance("RSA").generatePublic(
            new RSAPublicKeySpec(new BigInteger(1, the.duLieu()), BigInteger.valueOf(65537)));
        assertEquals("RSA", k.getAlgorithm());
    }
}
