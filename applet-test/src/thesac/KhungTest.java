package thesac;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/** Loi chung: sai CLA, INS khong co. */
class KhungTest {

    @Test
    void chonAppletDuoc() {
        assertTrue(new TheGia().chon());
    }

    @Test
    void saiClaThi6E00() {
        assertEquals(0x6E00, new TheGia().gui(0x00, 0x01, null, 25));
    }

    @Test
    void insKhongCoThi6D00() {
        assertEquals(0x6D00, new TheGia().gui(0x7F, null, -1));
    }

    @Test
    void chiCoCacLenhDaKhaiBao() { // FR-010: khong co lenh an nao lam lo bi mat
        java.util.Set<Integer> co = new java.util.HashSet<>(
            java.util.Arrays.asList(0x01, 0x02, 0x03, 0x04, 0x10, 0x11, 0x20, 0x21, 0x22, 0x23,
                          0x30, 0x32, 0x40, 0x41, 0x42, 0x43, 0x50, 0x51, 0x52, 0x53));
        TheGia the = new TheGia();
        for (int ins = 0; ins <= 0xFF; ins++) {
            if (co.contains(ins)) continue;
            if ((ins & 0xF0) == 0x60 || (ins & 0xF0) == 0x90) continue; // ISO cam dung
            assertEquals(0x6D00, the.gui(ins, null, -1), String.format("INS %02X", ins));
        }
    }
}
