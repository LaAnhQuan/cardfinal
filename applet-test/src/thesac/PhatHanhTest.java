package thesac;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** User Story 2: ISSUE (INS 02). */
class PhatHanhTest {

    private static void vanTrang(TheGia the) {
        the.gui(0x01, null, 25);
        assertArrayEquals(new byte[25], the.duLieu(), "the phai con trang");
    }

    @Test
    void phatHanhThanhCong() { // 2.1
        TheGia the = new TheGia();
        assertEquals(0x9000, the.gui(0x02, DuLieuMau.issue(), -1));
        the.gui(0x01, null, 25);
        assertEquals(0x01, the.duLieu()[0]);
    }

    @Test
    void phatHanhLanHaiBiTuChoi() { // 2.2
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(0x01, null, 25);
        byte[] trangThai = the.duLieu();
        the.gui(0x03, null, 128);
        byte[] khoa = the.duLieu();

        assertEquals(0x6985, the.gui(0x02, DuLieuMau.issue("EV000002", "111111", "999999999999"), -1));
        the.gui(0x01, null, 25);
        assertArrayEquals(trangThai, the.duLieu());
        the.gui(0x03, null, 128);
        assertArrayEquals(khoa, the.duLieu());
    }

    @Test
    void thieuHoacThuaByte() { // 2.3
        TheGia the = new TheGia();
        byte[] d = DuLieuMau.issue();
        assertEquals(0x6700, the.gui(0x02, Arrays.copyOf(d, 153), -1));
        assertEquals(0x6700, the.gui(0x02, Arrays.copyOf(d, 155), -1));
        assertEquals(0x6700, the.gui(0x02, null, -1));
        vanTrang(the);
    }

    @Test
    void maTheSai() { // 2.4
        TheGia the = new TheGia();
        for (String ma : new String[] {"EX000001", "ev000001", "EV00000A", "EV 00001", "12345678"}) {
            assertEquals(0x6A80, the.gui(0x02, DuLieuMau.issue(ma, "123456", "123456789012"), -1), ma);
        }
        vanTrang(the);
    }

    @Test
    void pinHoacPukKhongPhaiChuSo() { // 2.5
        TheGia the = new TheGia();
        assertEquals(0x6A80, the.gui(0x02, DuLieuMau.issue("EV000001", "12345A", "123456789012"), -1));
        assertEquals(0x6A80, the.gui(0x02, DuLieuMau.issue("EV000001", "123456", "12345678901/"), -1));
        assertEquals(0x6A80, the.gui(0x02, DuLieuMau.issue("EV000001", "123456", "12345678901:"), -1));
        vanTrang(the);
    }

    @Test
    void loiRoiPhatHanhLaiDuoc() { // 2.6
        TheGia the = new TheGia();
        the.gui(0x02, DuLieuMau.issue("EV000001", "12345A", "123456789012"), -1);
        assertEquals(0x9000, the.gui(0x02, DuLieuMau.issue(), -1));
    }

    @Test
    void saiTrangThaiBaoTruocSaiDoDai() { // edge case: thu tu kiem tra
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x6985, the.gui(0x02, new byte[3], -1));
    }
}
