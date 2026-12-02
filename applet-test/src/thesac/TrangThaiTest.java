package thesac;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/** User Story 1: GET_STATUS (INS 01). */
class TrangThaiTest {

    @Test
    void theTrangTraVe25Byte0() { // 1.1
        TheGia the = new TheGia();
        assertEquals(0x9000, the.gui(0x01, null, 25));
        assertArrayEquals(new byte[25], the.duLieu());
    }

    @Test
    void sauPhatHanh() { // 1.2
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x9000, the.gui(0x01, null, 25));
        assertEquals("01050A00" + "4556303030303031" + "00" + "00000000" + "0000000000000000",
            TheGia.hex(the.duLieu()));
    }

    @Test
    void camLaiKhongMat() { // 1.3
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(0x01, null, 25);
        String truoc = TheGia.hex(the.duLieu());
        the.camLai();
        the.gui(0x01, null, 25);
        assertEquals(truoc, TheGia.hex(the.duLieu()));
    }
}
