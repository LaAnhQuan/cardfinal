package thesac;

import static org.junit.jupiter.api.Assertions.*;
import static thesac.TheGia.*;
import org.junit.jupiter.api.Test;

/** Hang thanh vien: tong chi sac >= 2.000.000 -> Silver (1), >= 5.000.000 -> Gold (2), khong ha. */
class HangTest {
    private static long phien = 100;

    private static void sac(TheGia the, long soTien) {
        long ma = ++phien;
        assertEquals(0x9000, ViMau.batDau(the, ma, 1));
        assertEquals(0x9000, ViMau.ketThuc(the, ma, soTien, 1000));
    }

    @Test
    void lenSilverTrongCungLenh() { // kich ban 5.1
        TheGia the = ViMau.theCoTien(10_000_000);
        sac(the, 1_990_000);
        assertEquals(0, ViMau.vi(the)[2]);
        sac(the, 20_000);
        byte[] bn = the.duLieu();
        assertEquals(2_010_000, docSo4(bn, 42));
        assertEquals(1, ViMau.vi(the)[2]);
        assertEquals(1, ViMau.trangThai(the)[3]);
    }

    @Test
    void lenGold() {
        TheGia the = ViMau.theCoTien(10_000_000);
        sac(the, 4_999_999);
        assertEquals(1, ViMau.vi(the)[2]);
        sac(the, 1);
        assertEquals(2, ViMau.vi(the)[2]);
    }

    @Test
    void napKhongTinhVaoTongChi() { // kich ban 5.3
        TheGia the = ViMau.theCoTien(30_000_000);
        ViMau.nap(the, 10_000_000, 2);
        long[] v = ViMau.vi(the);
        assertEquals(0, v[1]);
        assertEquals(0, v[2]);
    }

    @Test
    void khongHaHang() { // kich ban 5.4
        TheGia the = ViMau.theCoTien(10_000_000);
        sac(the, 2_000_000);
        assertEquals(1, ViMau.vi(the)[2]);
        sac(the, 0);
        assertEquals(1, ViMau.vi(the)[2]);
    }
}
