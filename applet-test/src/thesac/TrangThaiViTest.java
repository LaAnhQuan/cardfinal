package thesac;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/** GET_STATUS, GET_SESSION, GET_LAST_RECEIPT tren the moi phat hanh. */
class TrangThaiViTest {

    @Test
    void getStatusPhanViToanKhong() {
        TheGia the = DuLieuMau.phatHanhVaDoiPin();
        byte[] st = ViMau.trangThai(the);
        assertEquals(0, st[3]);
        for (int i = 16; i < 29; i++) assertEquals(0, st[i], "byte " + i);
    }

    @Test
    void getSessionKhongPhien() {
        TheGia the = DuLieuMau.phatHanhVaDoiPin();
        assertEquals(0x9000, the.gui(0x42, null, 17));
        assertArrayEquals(new byte[17], the.duLieu());
    }

    @Test
    void getLastReceiptChuaCo() {
        TheGia the = DuLieuMau.phatHanhVaDoiPin();
        assertEquals(0x9000, the.gui(0x43, null, 0xB2));
        assertArrayEquals(new byte[178], the.duLieu());
    }

    @Test
    void getSessionVaReceiptKhongCanPin() {
        TheGia the = DuLieuMau.theDaPhatHanh(); // CHO_DOI_PIN, chua VERIFY
        assertEquals(0x9000, the.gui(0x42, null, 17));
        assertEquals(0x9000, the.gui(0x43, null, 0xB2));
    }

    @Test
    void theTrangThi6985() {
        TheGia the = new TheGia();
        assertEquals(0x6985, the.gui(0x42, null, 17));
        assertEquals(0x6985, the.gui(0x43, null, 0xB2));
        assertEquals(0x6985, the.gui(0x30, null, 9));
        assertEquals(0x6985, ViMau.nap(the, 1000, 1));
        assertEquals(0x6985, ViMau.batDau(the, 1, 1));
        assertEquals(0x6985, ViMau.ketThuc(the, 1, 1, 1));
    }
}
