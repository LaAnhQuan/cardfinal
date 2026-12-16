package thesac.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import thesac.server.dich_vu.TinhTien;

/** T045: soTien = floor(wh * gia * (100 - giam) / 100000), so nguyen, nhan het roi chia mot lan. */
class TinhTienTest {

    @Test
    void khongGiam() {
        assertEquals(13_503, TinhTien.soTien(3_500, 3_858, 0));   // 13.503,0
        assertEquals(3, TinhTien.soTien(1, 3_858, 0));            // 3,858 → 3
        assertEquals(0, TinhTien.soTien(0, 3_858, 0));
        assertEquals(3_858, TinhTien.soTien(1_000, 3_858, 0));    // dung 1 kWh
    }

    @Test
    void giam5Va10LamTronXuong() {
        assertEquals(12_827, TinhTien.soTien(3_500, 3_858, 5));   // 12.827,85
        assertEquals(12_152, TinhTien.soTien(3_500, 3_858, 10));  // 12.152,7
        assertEquals(3, TinhTien.soTien(1, 3_858, 5));            // 3,6651 → 3
        assertEquals(0, TinhTien.soTien(1, 999, 10));             // 0,8991 → 0
    }

    @Test
    void nhanHetRoiMoiChia() {
        // Chia tung buoc se ra 1 (1*3500/1000 = 3 → *95/100 = 2): phai ra 3 (3,325)
        assertEquals(3, TinhTien.soTien(1, 3_500, 5));
    }

    @Test
    void khongTranOMucToiDa() {
        long whToiDa = 0xFFFF_FFFFL;
        assertEquals(whToiDa * 1_000L, TinhTien.soTien(whToiDa, 1_000_000L, 0));
        assertEquals(whToiDa * 3_858L / 1_000L, TinhTien.soTien(whToiDa, 3_858, 0));
    }

    @Test
    void thamSoSaiBaoLoi() {
        assertThrows(RuntimeException.class, () -> TinhTien.soTien(-1, 3_858, 0));
        assertThrows(RuntimeException.class, () -> TinhTien.soTien(0x1_0000_0000L, 3_858, 0));
        assertThrows(RuntimeException.class, () -> TinhTien.soTien(1, 3_858, 101));
        assertThrows(RuntimeException.class, () -> TinhTien.soTien(1, -1, 0));
        assertThrows(RuntimeException.class, () -> TinhTien.soTien(0xFFFF_FFFFL, Long.MAX_VALUE / 2, 0));
    }
}
