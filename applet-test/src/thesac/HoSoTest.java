package thesac;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** READ_PROFILE (20), WRITE_PROFILE (21). Moc 2: luu dang ma AES. */
class HoSoTest {
    static final int READ = 0x20, WRITE = 0x21, VERIFY = 0x10;

    static byte[] hoSoMau() {
        byte[] h = new byte[128];
        byte[] ten = "Nguyen Van A".getBytes();
        System.arraycopy(ten, 0, h, 0, ten.length);
        byte[] bien = "30A-12345".getBytes();
        System.arraycopy(bien, 0, h, 80, bien.length);
        return h;
    }

    @Test
    void theTrang6985() {
        assertEquals(0x6985, new TheGia().gui(WRITE, hoSoMau(), -1));
    }

    @Test
    void ghiChuaVerify6982() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x6982, the.gui(WRITE, hoSoMau(), -1));
    }

    @Test
    void docChuaVerify6982() {
        TheGia the = DuLieuMau.theDaDoiPin();
        the.camLai();
        assertEquals(0x6982, the.gui(READ, null, 128));
    }

    @Test
    void quayGhiLucChoDoiPinNhungChuaDocDuoc() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(VERIFY, PinTest.b(DuLieuMau.PIN_TAM), -1);
        assertEquals(0x9000, the.gui(WRITE, hoSoMau(), -1));
        assertEquals(0x6985, the.gui(READ, null, 128));
    }

    @Test
    void ghiRoiDocLai() {
        TheGia the = DuLieuMau.theDaDoiPin();
        assertEquals(0x9000, the.gui(WRITE, hoSoMau(), -1));
        assertEquals(0x9000, the.gui(READ, null, 128));
        assertArrayEquals(hoSoMau(), the.duLieu());
    }

    @Test
    void rutTheVanConHoSo() {
        TheGia the = DuLieuMau.theDaDoiPin();
        the.gui(WRITE, hoSoMau(), -1);
        the.camLai();
        the.gui(VERIFY, PinTest.b(DuLieuMau.PIN_MOI), -1);
        assertEquals(0x9000, the.gui(READ, null, 128));
        assertArrayEquals(hoSoMau(), the.duLieu());
    }

    @Test
    void hoSoGhiLucChoDoiPinVanConSauDoiPin() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(VERIFY, PinTest.b(DuLieuMau.PIN_TAM), -1);
        the.gui(WRITE, hoSoMau(), -1);
        the.gui(0x11, PinTest.b(DuLieuMau.PIN_TAM + DuLieuMau.PIN_MOI), -1);
        assertEquals(0x9000, the.gui(READ, null, 128));
        assertArrayEquals(hoSoMau(), the.duLieu());
    }

    @Test
    void ghiSaiDoDai6700() {
        TheGia the = DuLieuMau.theDaDoiPin();
        assertEquals(0x6700, the.gui(WRITE, Arrays.copyOf(hoSoMau(), 100), -1));
    }

    @Test
    void theMoiHoSoRong() {
        TheGia the = DuLieuMau.theDaDoiPin();
        assertEquals(0x9000, the.gui(READ, null, 128));
        assertArrayEquals(new byte[128], the.duLieu());
    }

    // ===== Moc 2: ho so luu dang AES-CBC (IV 16 | ban ma 128) =====

    static byte[] boNho(TheGia the) {
        return ((byte[]) TheGia.truong(the.applet(), "hoSo.maHoSo")).clone();
    }

    static boolean chua(byte[] lon, byte[] nho) {
        outer:
        for (int i = 0; i + nho.length <= lon.length; i++) {
            for (int j = 0; j < nho.length; j++) if (lon[i + j] != nho[j]) continue outer;
            return true;
        }
        return false;
    }

    @Test
    void boNhoTheKhongChuaChuRo() {
        TheGia the = DuLieuMau.theDaDoiPin();
        the.gui(WRITE, hoSoMau(), -1);
        byte[] m = boNho(the);
        assertEquals(144, m.length);
        assertFalse(chua(m, "Nguyen".getBytes()));
        assertFalse(chua(m, "30A-12345".getBytes()));
        assertFalse(chua(m, new byte[16]), "16 byte 0 cua ho so phai bi ma");
    }

    @Test
    void ghiLaiCungNoiDungBanMaKhac() {
        TheGia the = DuLieuMau.theDaDoiPin();
        the.gui(WRITE, hoSoMau(), -1);
        byte[] lan1 = boNho(the);
        the.gui(WRITE, hoSoMau(), -1);
        assertNotEquals(TheGia.hex(lan1), TheGia.hex(boNho(the)));
    }

    @Test
    void moKhoaBangPukVanDocDuoc() {
        TheGia the = DuLieuMau.theDaDoiPin();
        the.gui(WRITE, hoSoMau(), -1);
        the.camLai();
        assertEquals(0x9000, the.gui(0x12, PinTest.b(DuLieuMau.PUK + "111222"), -1));
        assertEquals(0x9000, the.gui(READ, null, 128));
        assertArrayEquals(hoSoMau(), the.duLieu());
        the.camLai();
        the.gui(VERIFY, PinTest.b("111222"), -1);
        assertEquals(0x9000, the.gui(READ, null, 128));
        assertArrayEquals(hoSoMau(), the.duLieu());
    }
}