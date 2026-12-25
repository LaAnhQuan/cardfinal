package thesac;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** User Story 2: ISSUE (INS 02). */
class PhatHanhTest {

    private static void vanTrang(TheGia the) {
        the.gui(0x01, null, 29);
        assertArrayEquals(new byte[29], the.duLieu(), "the phai con trang");
    }

    @Test
    void phatHanhThanhCong() { // 2.1
        TheGia the = new TheGia();
        assertEquals(0x9000, the.gui(0x02, DuLieuMau.issue(), -1));
        the.gui(0x01, null, 29);
        assertEquals(0x01, the.duLieu()[0]);
        assertEquals(0, the.duLieu()[2], "khong con so lan PUK");
    }

    @Test
    void pinMacDinhLa111111VaBatDoi() { // hop 16/12: PIN mac dinh co dinh, lan dau bat buoc doi
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x63C4, the.gui(0x10, "123456".getBytes(), -1));
        assertEquals(0x9000, the.gui(0x10, "111111".getBytes(), -1));
        assertEquals(0x6985, the.gui(0x20, null, 128), "chua doi PIN thi chua doc ho so");
        assertEquals(0x6985, the.gui(0x30, null, 9), "chua doi PIN thi chua dung vi");
        assertEquals(0x6A80, the.gui(0x11, "111111111111".getBytes(), -1), "PIN moi khong duoc trung 111111");
        assertEquals(0x9000, the.gui(0x11, "111111654321".getBytes(), -1));
        the.gui(0x01, null, 29);
        assertEquals(Ma.HOAT_DONG, the.duLieu()[0]);
    }

    @Test
    void phatHanhLanHaiBiTuChoi() { // 2.2
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(0x01, null, 29);
        byte[] trangThai = the.duLieu();
        the.gui(0x03, null, 128);
        byte[] khoa = the.duLieu();

        assertEquals(0x6985, the.gui(0x02, DuLieuMau.issue("001260000029"), -1));
        the.gui(0x01, null, 29);
        assertArrayEquals(trangThai, the.duLieu());
        the.gui(0x03, null, 128);
        assertArrayEquals(khoa, the.duLieu());
    }

    @Test
    void thieuHoacThuaByte() { // 2.3
        TheGia the = new TheGia();
        byte[] d = DuLieuMau.issue();
        assertEquals(0x6700, the.gui(0x02, Arrays.copyOf(d, 139), -1));
        assertEquals(0x6700, the.gui(0x02, Arrays.copyOf(d, 141), -1));
        assertEquals(0x6700, the.gui(0x02, null, -1));
        vanTrang(the);
    }

    @Test
    void maTheSai() { // 2.4
        TheGia the = new TheGia();
        for (String ma : new String[] {"001260000012", "00126000001A", "00126 000011", "EV0000010000", "000000000001"}) {
            assertEquals(0x6A80, the.gui(0x02, DuLieuMau.issue(ma), -1), ma);
        }
        vanTrang(the);
    }

    @Test
    void loiRoiPhatHanhLaiDuoc() { // 2.6
        TheGia the = new TheGia();
        the.gui(0x02, DuLieuMau.issue("00126000001A"), -1);
        assertEquals(0x9000, the.gui(0x02, DuLieuMau.issue(), -1));
    }

    @Test
    void saiTrangThaiBaoTruocSaiDoDai() { // edge case: thu tu kiem tra
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x6985, the.gui(0x02, new byte[3], -1));
    }
}
