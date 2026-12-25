package thesac;

import static org.junit.jupiter.api.Assertions.*;
import static thesac.TheGia.*;
import org.junit.jupiter.api.Test;

/** GET_BALANCE va TOPUP (buoc 1, chua chu ky). */
class ViTest {

    // ---------- GET_BALANCE ----------

    @Test
    void balanceChoDoiPinThi6985() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(0x10, DuLieuMau.PIN_TAM.getBytes(), -1);
        assertEquals(0x6985, the.gui(0x30, null, 9));
    }

    @Test
    void balanceChuaPinThi6982() {
        TheGia the = DuLieuMau.theDaDoiPin();
        the.camLai();
        assertEquals(0x6982, the.gui(0x30, null, 9));
    }

    @Test
    void balanceTheMoi() {
        TheGia the = DuLieuMau.phatHanhVaDoiPin();
        assertEquals(0x9000, the.gui(0x30, null, 9));
        assertEquals("000000000000000000", hex(the.duLieu()));
    }

    @Test
    void balanceOKhoaVanDocDuoc() {
        TheGia the = ViMau.theCoTien(300000);
        the.datTrangThai(Ma.KHOA);
        assertEquals(300000, ViMau.soDu(the));
    }

    // ---------- TOPUP: tu choi ----------

    @Test
    void napSaiTrangThai() {
        TheGia the = DuLieuMau.theDaPhatHanh();
        the.gui(0x10, DuLieuMau.PIN_TAM.getBytes(), -1);
        assertEquals(0x6985, ViMau.nap(the, 1000, 1));
        TheGia khoa = DuLieuMau.phatHanhVaDoiPin();
        khoa.datTrangThai(Ma.KHOA);
        assertEquals(0x6985, ViMau.nap(khoa, 1000, 1));
    }

    @Test
    void napChuaPin() {
        TheGia the = DuLieuMau.theDaDoiPin();
        the.camLai();
        assertEquals(0x6982, ViMau.nap(the, 1000, 1));
    }

    @Test
    void napSaiDoDai() {
        TheGia the = DuLieuMau.phatHanhVaDoiPin();
        assertEquals(0x6700, the.gui(0x32, new byte[15], 0xB2));
        assertEquals(0x6700, the.gui(0x32, new byte[17], 0xB2));
    }

    @Test
    void napMaLenh0HoacSoTien0() {
        TheGia the = DuLieuMau.phatHanhVaDoiPin();
        assertEquals(0x6A80, ViMau.nap(the, 1000, 0));
        assertEquals(0x6A80, ViMau.nap(the, 0, 1));
        assertEquals(0, ViMau.soDu(the));
        assertEquals(0, ViMau.counter(the));
    }

    @Test
    void napVuotToiDa() { // 49.900.000 + 200.000 > 50.000.000
        TheGia the = ViMau.theCoTien(49_900_000);
        assertEquals(0x6A84, ViMau.nap(the, 200_000, 2));
        assertEquals(49_900_000, ViMau.soDu(the));
        assertEquals(1, ViMau.counter(the));
        assertEquals(0x9000, ViMau.nap(the, 100_000, 2)); // dung bang toi da thi duoc
        assertEquals(50_000_000, ViMau.soDu(the));
    }

    @Test
    void napSoTienRatLonKhongTran() {
        TheGia the = ViMau.theCoTien(1000);
        assertEquals(0x6A84, ViMau.nap(the, 0xFFFFFFFFL, 2));
        assertEquals(1000, ViMau.soDu(the));
    }

    // ---------- TOPUP: thanh cong ----------

    @Test
    void napThanhCongSoTungByte() {
        TheGia the = DuLieuMau.phatHanhVaDoiPin();
        assertEquals(0x9000, ViMau.nap(the, 500_000, 1));
        byte[] r = the.duLieu();
        assertEquals(178, r.length);
        byte[] mong = noi(new byte[] { 2, 1 }, DuLieuMau.MA_THE.getBytes(), so4(1), so8(1), so4(0),
            so4(500_000), so4(0), so4(500_000), so4(0), so4(ViMau.TG));
        assertEquals(hex(mong), hex(java.util.Arrays.copyOf(r, 50)));
        assertTrue(kiemChuKyThe(the, java.util.Arrays.copyOf(r, 50), java.util.Arrays.copyOfRange(r, 50, 178)),
            "bien nhan ky bang khoa rieng cua the");

        assertEquals(500_000, ViMau.soDu(the));
        byte[] st = ViMau.trangThai(the);
        assertEquals(1, docSo4(st, 17));
        assertEquals(1, docSo8(st, 21));
        assertArrayEquals(r, ViMau.bienNhanCuoi(the));
    }

    @Test
    void napLanHaiCounterTang() {
        TheGia the = ViMau.theCoTien(500_000);
        assertEquals(0x9000, ViMau.nap(the, 100_000, 2));
        assertEquals(600_000, ViMau.soDu(the));
        assertEquals(2, ViMau.counter(the));
        assertEquals(0x6A80, ViMau.nap(the, 100_000, 1)); // ma lenh cu
        assertEquals(600_000, ViMau.soDu(the));
    }

    @Test
    void napGuiLaiTraBienNhanCu() { // kich ban 1.4
        TheGia the = DuLieuMau.phatHanhVaDoiPin();
        ViMau.nap(the, 500_000, 1);
        byte[] lan1 = the.duLieu();
        assertEquals(0x9000, ViMau.nap(the, 500_000, 1));
        assertArrayEquals(lan1, the.duLieu());
        assertEquals(500_000, ViMau.soDu(the));
        assertEquals(1, ViMau.counter(the));
    }

    @Test
    void napKhiCoPhienThi6985() { // kich ban 1.6
        TheGia the = ViMau.theCoTien(500_000);
        assertEquals(0x9000, ViMau.batDau(the, 77, 1));
        assertEquals(0x6985, ViMau.nap(the, 1000, 2));
    }

    /** SHA256withRSA, kiem bang khoa cong khai cua the (GET_PUBKEY) - giong server doi soat. */
    static boolean kiemChuKyThe(TheGia the, byte[] bienNhan, byte[] chuKy) {
        try {
            the.gui(0x03, null, 0x80);
            java.security.PublicKey k = java.security.KeyFactory.getInstance("RSA").generatePublic(
                new java.security.spec.RSAPublicKeySpec(new java.math.BigInteger(1, the.duLieu()),
                    java.math.BigInteger.valueOf(65537)));
            java.security.Signature s = java.security.Signature.getInstance("SHA256withRSA");
            s.initVerify(k);
            s.update(bienNhan);
            return s.verify(chuKy);
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void bienNhanSacCungDuocKyVaSuaMotByteLaSai() {
        TheGia the = DuLieuMau.phatHanhVaDoiPin();
        assertEquals(0x9000, the.gui(0x32, noi(so4(500_000), so8(1), so4(ViMau.TG)), 0xB2));
        assertEquals(0x9000, the.gui(0x40, noi(so8(0x1234), so4(1), so4(ViMau.TG)), -1));
        assertEquals(0x9000, the.gui(0x41, noi(so8(0x1234), so4(12_500), so4(3_500), so4(ViMau.TG)), 0xB2));
        byte[] r = the.duLieu().clone();
        byte[] bn = java.util.Arrays.copyOf(r, 50);
        byte[] ck = java.util.Arrays.copyOfRange(r, 50, 178);
        assertTrue(kiemChuKyThe(the, bn, ck));
        bn[33] ^= 1; // sua so tien
        assertFalse(kiemChuKyThe(the, bn, ck), "sua bien nhan thi chu ky sai");
        // GET_LAST_RECEIPT tra dung ban da ky
        assertEquals(0x9000, the.gui(0x43, null, 0xB2));
        assertArrayEquals(r, the.duLieu());
    }
}
