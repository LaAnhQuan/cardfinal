package thesac;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/** Gui lai lenh, chong tru/cong hai lan (US4). */
class BienNhanTest {
    static final long PHIEN = 9_000_000_001L;

    @Test
    void ketThucGuiLaiTraBienNhanCu() { // kich ban 4.2
        TheGia the = ViMau.theCoTien(500_000);
        ViMau.batDau(the, PHIEN, 1);
        ViMau.ketThuc(the, PHIEN, 12_500, 3500);
        byte[] lan1 = the.duLieu();
        assertEquals(0x9000, ViMau.ketThuc(the, PHIEN, 12_500, 3500));
        assertArrayEquals(lan1, the.duLieu());
        assertEquals(487_500, ViMau.soDu(the));
        assertEquals(2, ViMau.counter(the));
    }

    @Test
    void ketThucCuSauKhiNapMoiThi6A88() {
        TheGia the = ViMau.theCoTien(500_000);
        ViMau.batDau(the, PHIEN, 1);
        ViMau.ketThuc(the, PHIEN, 12_500, 3500);
        ViMau.nap(the, 1000, 2);
        assertEquals(0x6A88, ViMau.ketThuc(the, PHIEN, 12_500, 3500));
        assertEquals(488_500, ViMau.soDu(the));
    }

    @Test
    void napCuSauKhiSacMoiThi6A88() {
        TheGia the = ViMau.theCoTien(500_000); // ma lenh 1
        ViMau.batDau(the, PHIEN, 1);
        ViMau.ketThuc(the, PHIEN, 12_500, 3500);
        assertEquals(0x6A88, ViMau.nap(the, 500_000, 1));
        assertEquals(487_500, ViMau.soDu(the));
    }

    @Test
    void batDauLaiMaPhienVuaDongThi6A80() {
        TheGia the = ViMau.theCoTien(500_000);
        ViMau.batDau(the, PHIEN, 1);
        ViMau.ketThuc(the, PHIEN, 12_500, 3500);
        assertEquals(0x6A80, ViMau.batDau(the, PHIEN, 1));
    }

    @Test
    void getLastReceiptKhongCanPin() { // kich ban 4.3, 4.6
        TheGia the = ViMau.theCoTien(500_000);
        byte[] bn = the.duLieu();
        the.camLai();
        assertEquals(0x9000, the.gui(0x43, null, 0xAE));
        assertArrayEquals(bn, the.duLieu());
    }

    @Test
    void boChonGiuaHaiLenhPhaiVerifyLai() {
        TheGia the = ViMau.theCoTien(500_000);
        ViMau.batDau(the, PHIEN, 1);
        the.camLai();
        assertEquals(0x6982, ViMau.ketThuc(the, PHIEN, 100, 10));
        assertEquals(0x9000, the.gui(0x10, DuLieuMau.PIN_MOI.getBytes(), -1));
        assertEquals(500_000, ViMau.soDu(the));
        assertEquals(1, ViMau.trangThai(the)[12]); // phien van con sau khi rut the
        assertEquals(0x9000, ViMau.ketThuc(the, PHIEN, 100, 10));
        assertEquals(499_900, ViMau.soDu(the));
    }

    /** research muc 6: jCardSim co hoan tac transaction khong? Ghi ket qua vao research.md. */
    @Test
    void abortTransactionHoanTac() {
        byte[] a = new byte[4];
        javacard.framework.JCSystem.beginTransaction();
        javacard.framework.Util.arrayCopy(TheGia.so4(12345), (short) 0, a, (short) 0, (short) 4);
        javacard.framework.JCSystem.abortTransaction();
        // jCardSim: mang Java thuong khong duoc theo doi -> khong hoan tac. Test ghi nhan hanh vi thuc te.
        System.out.println("jCardSim abortTransaction hoan tac mang: " + (TheGia.docSo4(a, 0) == 0));
    }
}
