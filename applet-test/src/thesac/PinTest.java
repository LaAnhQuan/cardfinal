package thesac;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/** Moc 1: VERIFY_PIN (10), CHANGE_PIN (11), UNBLOCK_PIN (12). */
class PinTest {
    static final int VERIFY = 0x10, CHANGE = 0x11, UNBLOCK = 0x12, STATUS = 0x01;

    static byte[] b(String s) { return s.getBytes(); }

    static int trangThai(TheGia the) { the.gui(STATUS, null, 25); return the.duLieu()[0]; }
    static int lanPin(TheGia the) { the.gui(STATUS, null, 25); return the.duLieu()[1]; }
    static int lanPuk(TheGia the) { the.gui(STATUS, null, 25); return the.duLieu()[2]; }

    // ---------- VERIFY_PIN ----------

    @Test
    void verifyTheTrang6985() {
        assertEquals(0x6985, new TheGia().gui(VERIFY, b("123456"), -1));
    }

    @Test
    void verifyDung9000() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x9000, the.gui(VERIFY, b(DuLieuMau.PIN_TAM), -1));
        assertEquals(5, lanPin(the));
    }

    @Test
    void verifySaiTraSoLanConLai() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x63C4, the.gui(VERIFY, b("000000"), -1));
        assertEquals(0x63C3, the.gui(VERIFY, b("000000"), -1));
        assertEquals(3, lanPin(the));
    }

    @Test
    void verifyDungSauKhiSaiThiDatLai5() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(VERIFY, b("000000"), -1);
        assertEquals(0x9000, the.gui(VERIFY, b(DuLieuMau.PIN_TAM), -1));
        assertEquals(5, lanPin(the));
    }

    @Test
    void sai5LanThiKhoaPin() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        for (int i = 4; i >= 0; i--)
            assertEquals(0x63C0 | i, the.gui(VERIFY, b("000000"), -1));
        assertEquals(0x6983, the.gui(VERIFY, b(DuLieuMau.PIN_TAM), -1), "PIN dung cung bi tu choi");
        assertEquals(0, lanPin(the));
        the.camLai();
        assertEquals(0x6983, the.gui(VERIFY, b(DuLieuMau.PIN_TAM), -1), "rut the ra van khoa");
    }

    @Test
    void verifySaiDoDai6700() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x6700, the.gui(VERIFY, b("12345"), -1));
        assertEquals(5, lanPin(the), "khong tru lan thu");
    }

    // ---------- CHANGE_PIN ----------

    @Test
    void changeChuaVerify6982() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x6982, the.gui(CHANGE, b(DuLieuMau.PIN_TAM + DuLieuMau.PIN_MOI), -1));
    }

    @Test
    void changeDungThiSangHoatDong() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(VERIFY, b(DuLieuMau.PIN_TAM), -1);
        assertEquals(0x9000, the.gui(CHANGE, b(DuLieuMau.PIN_TAM + DuLieuMau.PIN_MOI), -1));
        assertEquals(Ma.HOAT_DONG, trangThai(the));
        the.camLai();
        assertEquals(0x63C4, the.gui(VERIFY, b(DuLieuMau.PIN_TAM), -1), "PIN cu het dung");
        assertEquals(0x9000, the.gui(VERIFY, b(DuLieuMau.PIN_MOI), -1), "PIN moi dung");
    }

    @Test
    void changeSaiPinCu() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(VERIFY, b(DuLieuMau.PIN_TAM), -1);
        assertEquals(0x63C4, the.gui(CHANGE, b("000000" + DuLieuMau.PIN_MOI), -1));
        assertEquals(Ma.CHO_DOI_PIN, trangThai(the));
    }

    @Test
    void changePinMoiKhongPhaiChuSo() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(VERIFY, b(DuLieuMau.PIN_TAM), -1);
        assertEquals(0x6A80, the.gui(CHANGE, b(DuLieuMau.PIN_TAM + "12a456"), -1));
        assertEquals(Ma.CHO_DOI_PIN, trangThai(the));
    }

    @Test
    void changePinMoiTrungPinCu() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(VERIFY, b(DuLieuMau.PIN_TAM), -1);
        assertEquals(0x6A80, the.gui(CHANGE, b(DuLieuMau.PIN_TAM + DuLieuMau.PIN_TAM), -1));
    }

    @Test
    void changeSaiDoDai6700() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(VERIFY, b(DuLieuMau.PIN_TAM), -1);
        assertEquals(0x6700, the.gui(CHANGE, b(DuLieuMau.PIN_TAM), -1));
    }

    @Test
    void rutTheThiMatXacThuc() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(VERIFY, b(DuLieuMau.PIN_TAM), -1);
        the.camLai();
        assertEquals(0x6982, the.gui(CHANGE, b(DuLieuMau.PIN_TAM + DuLieuMau.PIN_MOI), -1));
    }

    @Test
    void chonLaiAppletThiMatXacThuc() { // loi phat hien tren JCIDE: SELECT lai khong reset the
        TheGia the = DuLieuMau.theDaDoiPin();
        assertEquals(0x9000, the.gui(0x20, null, 128), "vua doi PIN thi doc duoc");
        assertTrue(the.chon());
        assertEquals(0x6982, the.gui(0x20, null, 128), "chon lai applet phai nhap lai PIN");
        assertEquals(0x6982, the.gui(CHANGE, b(DuLieuMau.PIN_MOI + "111111"), -1));
    }

    @Test
    void doiPinNhieuLan() {
        TheGia the = DuLieuMau.theDaDoiPin();
        assertEquals(0x9000, the.gui(CHANGE, b(DuLieuMau.PIN_MOI + "111111"), -1));
        the.camLai();
        assertEquals(0x9000, the.gui(VERIFY, b("111111"), -1));
    }

    // ---------- UNBLOCK_PIN ----------

    @Test
    void unblockMoKhoaPin() {
        TheGia the = DuLieuMau.theDaDoiPin();
        for (int i = 0; i < 5; i++) the.gui(VERIFY, b("000000"), -1);
        assertEquals(0x9000, the.gui(UNBLOCK, b(DuLieuMau.PUK + "777777"), -1));
        assertEquals(5, lanPin(the));
        assertEquals(10, lanPuk(the));
        the.camLai();
        assertEquals(0x9000, the.gui(VERIFY, b("777777"), -1));
        assertEquals(Ma.HOAT_DONG, trangThai(the));
    }

    @Test
    void unblockOChoDoiPinVanPhaiDoiPin() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x9000, the.gui(UNBLOCK, b(DuLieuMau.PUK + "777777"), -1));
        assertEquals(Ma.CHO_DOI_PIN, trangThai(the));
    }

    @Test
    void unblockSaiPuk() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x63C9, the.gui(UNBLOCK, b("000000000000" + "777777"), -1));
        assertEquals(9, lanPuk(the));
    }

    @Test
    void unblockPinMoiSaiKhongTruLanPuk() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x6A80, the.gui(UNBLOCK, b(DuLieuMau.PUK + "77a777"), -1));
        assertEquals(10, lanPuk(the));
    }

    @Test
    void sai10LanPukThiKhoaHan() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        for (int i = 9; i >= 0; i--)
            assertEquals(0x63C0 | i, the.gui(UNBLOCK, b("000000000000" + "777777"), -1));
        assertEquals(Ma.KHOA_HAN, trangThai(the));
        assertEquals(0x6985, the.gui(UNBLOCK, b(DuLieuMau.PUK + "777777"), -1));
        assertEquals(0x6985, the.gui(VERIFY, b(DuLieuMau.PIN_TAM), -1));
    }

    @Test
    void unblockSaiDoDai6700() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        assertEquals(0x6700, the.gui(UNBLOCK, b(DuLieuMau.PUK), -1));
    }
}
