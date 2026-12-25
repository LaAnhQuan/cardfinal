package thesac.backend;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tach 178 byte bien nhan thanh doi tuong (contracts/bridge-api.md). */
class BienNhanTest {

    static byte[] mau() {
        byte[] b = new byte[178];
        b[0] = 2; b[1] = 2;
        System.arraycopy("001260000011".getBytes(), 0, b, 2, 12);
        BienNhan.ghi4(3, b, 14);
        BienNhan.ghi8(0x7FFF_FFFF_FFFF_FFF0L, b, 18);
        BienNhan.ghi4(1, b, 26);
        BienNhan.ghi4(12_500, b, 30);
        BienNhan.ghi4(3_500, b, 34);
        BienNhan.ghi4(487_500, b, 38);
        BienNhan.ghi4(12_500, b, 42);
        BienNhan.ghi4(1_765_180_800L, b, 46);
        return b;
    }

    @Test
    void tachDuTruong() {
        Map<String, Object> m = BienNhan.tach(mau());
        assertEquals(2, m.get("loai"));
        assertEquals("001260000011", m.get("maThe"));
        assertEquals(3L, m.get("counter"));
        assertEquals("9223372036854775792", m.get("maThamChieu"));
        assertEquals(1L, m.get("maTram"));
        assertEquals(12_500L, m.get("soTien"));
        assertEquals(3_500L, m.get("wh"));
        assertEquals(487_500L, m.get("soDuSau"));
        assertEquals(12_500L, m.get("tongChiSau"));
        assertEquals(1_765_180_800L, m.get("thoiDiem"));
        assertEquals(356, ((String) m.get("hex")).length());
    }

    @Test
    void soLonKhongBiAm() {
        byte[] b = mau();
        BienNhan.ghi4(0xFFFF_FFFFL, b, 46);
        assertEquals(0xFFFF_FFFFL, BienNhan.tach(b).get("thoiDiem"));
    }

    @Test
    void toanKhongLaNull() {
        assertNull(BienNhan.tach(new byte[178]));
    }

    @Test
    void saiDoDaiThiLoi() {
        assertThrows(LoiThe.class, () -> BienNhan.tach(new byte[174]));
        assertThrows(LoiThe.class, () -> BienNhan.tach(null));
    }
}
