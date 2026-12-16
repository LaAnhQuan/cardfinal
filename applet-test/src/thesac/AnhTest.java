package thesac;

import static org.junit.jupiter.api.Assertions.*;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Moc 1: anh dai dien. WRITE_PHOTO (22) / READ_PHOTO (23), P1P2 = vi tri, toi da 8192 byte. */
class AnhTest {
    static final int GHI = 0x22, DOC = 0x23, VERIFY = 0x10;
    static final int GOI = 240;

    static byte[] anh(int n) {
        byte[] a = new byte[n];
        new Random(n).nextBytes(a);
        return a;
    }

    /** Ghi ca anh thanh tung goi 240 byte. Tra ve SW cuoi cung (dung o goi loi dau tien). */
    static int ghiAnh(TheGia the, byte[] a) {
        for (int vt = 0; vt < a.length; vt += GOI) {
            int sw = the.gui(0x80, GHI, vt, Arrays.copyOfRange(a, vt, Math.min(a.length, vt + GOI)), -1);
            if (sw != 0x9000) return sw;
        }
        return 0x9000;
    }

    /** Doc tung goi den khi the tra it hon so yeu cau. */
    static byte[] docAnh(TheGia the) {
        ByteArrayOutputStream ra = new ByteArrayOutputStream();
        for (int vt = 0; ; vt += GOI) {
            assertEquals(0x9000, the.gui(0x80, DOC, vt, null, GOI), "doc o vi tri " + vt);
            ra.write(the.duLieu(), 0, the.duLieu().length);
            if (the.duLieu().length < GOI) return ra.toByteArray();
        }
    }

    @Test
    void theTrang6985() {
        assertEquals(0x6985, new TheGia().gui(0x80, GHI, 0, anh(10), -1));
    }

    @Test
    void ghiChuaVerify6982() {
        assertEquals(0x6982, DuLieuMau.theDaPhatHanh().gui(0x80, GHI, 0, anh(10), -1));
    }

    @Test
    void docChuaVerify6982() {
        TheGia the = DuLieuMau.theDaDoiPin();
        the.camLai();
        assertEquals(0x6982, the.gui(0x80, DOC, 0, null, GOI));
    }

    @Test
    void docLucChoDoiPin6985() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(VERIFY, PinTest.b(DuLieuMau.PIN_TAM), -1);
        assertEquals(0x9000, ghiAnh(the, anh(500)));
        assertEquals(0x6985, the.gui(0x80, DOC, 0, null, GOI));
    }

    @Test
    void theMoiChuaCoAnh() {
        TheGia the = DuLieuMau.theDaDoiPin();
        assertArrayEquals(new byte[0], docAnh(the));
    }

    @Test
    void ghiRoiDocLai() {
        TheGia the = DuLieuMau.theDaDoiPin();
        byte[] a = anh(3000);
        assertEquals(0x9000, ghiAnh(the, a));
        assertArrayEquals(a, docAnh(the));
    }

    @Test
    void anhDung8192Byte() {
        TheGia the = DuLieuMau.theDaDoiPin();
        byte[] a = anh(8192);
        assertEquals(0x9000, ghiAnh(the, a));
        assertArrayEquals(a, docAnh(the));
    }

    @Test
    void anhQua8192Byte6A84() {
        TheGia the = DuLieuMau.theDaDoiPin();
        assertEquals(0x6A84, the.gui(0x80, GHI, 8100, anh(100), -1));
    }

    @Test
    void viTriAm6B00() {
        TheGia the = DuLieuMau.theDaDoiPin();
        assertEquals(0x6B00, the.gui(0x80, GHI, 0x8000, anh(10), -1));
        assertEquals(0x6B00, the.gui(0x80, DOC, 0x8000, null, GOI));
    }

    @Test
    void ghiNhayCoc6B00() {
        TheGia the = DuLieuMau.theDaDoiPin();
        the.gui(0x80, GHI, 0, anh(240), -1);
        assertEquals(0x6B00, the.gui(0x80, GHI, 480, anh(240), -1));
    }

    @Test
    void anhMoiNganHonThayAnhCu() {
        TheGia the = DuLieuMau.theDaDoiPin();
        ghiAnh(the, anh(3000));
        byte[] moi = anh(700);
        assertEquals(0x9000, ghiAnh(the, moi));
        assertArrayEquals(moi, docAnh(the));
    }

    @Test
    void xoaAnh() {
        TheGia the = DuLieuMau.theDaDoiPin();
        ghiAnh(the, anh(1000));
        assertEquals(0x9000, the.gui(0x80, GHI, 0, null, -1));
        assertArrayEquals(new byte[0], docAnh(the));
    }

    @Test
    void rutTheVanConAnh() {
        TheGia the = DuLieuMau.theDaDoiPin();
        byte[] a = anh(1500);
        ghiAnh(the, a);
        the.camLai();
        the.gui(VERIFY, PinTest.b(DuLieuMau.PIN_MOI), -1);
        assertArrayEquals(a, docAnh(the));
    }

    @Test
    void anhKhongDeLenHoSo() {
        TheGia the = DuLieuMau.theDaDoiPin();
        the.gui(0x21, HoSoTest.hoSoMau(), -1);
        ghiAnh(the, anh(2000));
        assertEquals(0x9000, the.gui(0x20, null, 128));
        assertArrayEquals(HoSoTest.hoSoMau(), the.duLieu());
    }

    // ===== Moc 2: anh luu dang AES-CBC, moi khoi 240 byte mot chuoi rieng =====

    @Test
    void boNhoTheKhongChuaAnhRo() {
        TheGia the = DuLieuMau.theDaDoiPin();
        byte[] a = new byte[3000];
        java.util.Arrays.fill(a, (byte) 0x41);           // anh "toan chu A" de de thay neu lo
        System.arraycopy("JFIF-ANH-THAT".getBytes(), 0, a, 500, 13);
        assertEquals(0x9000, ghiAnh(the, a));
        byte[] m = (byte[]) TheGia.truong(the.applet(), "hoSo.anh");
        assertFalse(HoSoTest.chua(m, "JFIF-ANH-THAT".getBytes()));
        byte[] aaa = new byte[32];
        java.util.Arrays.fill(aaa, (byte) 0x41);
        assertFalse(HoSoTest.chua(m, aaa));
        assertArrayEquals(a, docAnh(the));
    }

    @Test
    void viTriKhongBoi240Thi6B00() {
        TheGia the = DuLieuMau.theDaDoiPin();
        ghiAnh(the, anh(1000));
        assertEquals(0x6B00, the.gui(0x80, GHI, 100, anh(10), -1));
        assertEquals(0x6B00, the.gui(0x80, DOC, 100, null, GOI));
    }

    @Test
    void goiQua240Byte6700() {
        TheGia the = DuLieuMau.theDaDoiPin();
        assertEquals(0x6700, the.gui(0x80, GHI, 0, anh(241), -1));
    }

    @Test
    void anhLeCuoiKhongBoi16() {
        TheGia the = DuLieuMau.theDaDoiPin();
        byte[] a = anh(245); // khoi 2 chi co 5 byte
        assertEquals(0x9000, ghiAnh(the, a));
        assertArrayEquals(a, docAnh(the));
    }
}