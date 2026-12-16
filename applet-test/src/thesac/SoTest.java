package thesac;

import static org.junit.jupiter.api.Assertions.*;
import static thesac.TheGia.*;
import org.junit.jupiter.api.Test;

/** Ham so hoc khong dau tren mang byte big-endian cua Vi. */
class SoTest {
    private static final short K = 0;

    @Test
    void congCoNhoQuaByte() {
        byte[] kq = new byte[4];
        assertFalse(Vi.cong(so4(0x000000FF), K, so4(1), K, kq, K, (short) 4));
        assertArrayEquals(so4(0x100), kq);
        assertFalse(Vi.cong(so4(0x00FFFFFF), K, so4(1), K, kq, K, (short) 4));
        assertArrayEquals(so4(0x01000000), kq);
    }

    @Test
    void congTranO2Mu32() {
        byte[] kq = new byte[4];
        assertTrue(Vi.cong(so4(0xFFFFFFFFL), K, so4(1), K, kq, K, (short) 4));
        assertArrayEquals(so4(0), kq);
    }

    @Test
    void congTaiCho() {
        byte[] a = so4(500000);
        Vi.cong(a, K, so4(12500), K, a, K, (short) 4);
        assertEquals(512500, docSo4(a, 0));
    }

    @Test
    void truCoMuon() {
        byte[] kq = new byte[4];
        assertFalse(Vi.tru(so4(0x100), K, so4(1), K, kq, K, (short) 4));
        assertArrayEquals(so4(0xFF), kq);
        assertFalse(Vi.tru(so4(500000), K, so4(12500), K, kq, K, (short) 4));
        assertEquals(487500, docSo4(kq, 0));
        assertTrue(Vi.tru(so4(0), K, so4(1), K, kq, K, (short) 4));
    }

    @Test
    void soSanhKhongDau() {
        assertEquals(1, Vi.soSanh(hex("80000000"), K, hex("7FFFFFFF"), K, (short) 4));
        assertEquals(-1, Vi.soSanh(hex("7FFFFFFF"), K, hex("80000000"), K, (short) 4));
        assertEquals(0, Vi.soSanh(so4(123), K, so4(123), K, (short) 4));
        assertEquals(1, Vi.soSanh(so8(0x0100000000000000L), K, so8(0x00FFFFFFFFFFFFFFL), K, (short) 8));
        assertEquals(-1, Vi.soSanh(so8(1), K, so8(2), K, (short) 8));
        assertEquals(1, Vi.soSanh(hex("FF"), K, hex("01"), K, (short) 1));
    }

    @Test
    void laKhong() {
        assertTrue(Vi.laKhong(new byte[8], K, (short) 8));
        assertFalse(Vi.laKhong(so8(1), K, (short) 8));
    }
}
