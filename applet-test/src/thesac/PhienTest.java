package thesac;

import static org.junit.jupiter.api.Assertions.*;
import static thesac.TheGia.*;
import org.junit.jupiter.api.Test;

/** BEGIN_SESSION, END_SESSION, GET_SESSION. */
class PhienTest {
    static final long PHIEN = 0x1234_5678_9ABC_DEFL;

    // ---------- BEGIN_SESSION ----------

    @Test
    void batDauSaiTrangThai() {
        TheGia the = ViMau.theCoTien(500_000);
        the.datTrangThai(Ma.KHOA);
        assertEquals(0x6985, ViMau.batDau(the, PHIEN, 1));
    }

    @Test
    void batDauKhiDaCoPhien() {
        TheGia the = ViMau.theCoTien(500_000);
        assertEquals(0x9000, ViMau.batDau(the, PHIEN, 1));
        assertEquals(0x6985, ViMau.batDau(the, PHIEN + 1, 1));
    }

    @Test
    void batDauChuaPin() {
        TheGia the = ViMau.theCoTien(500_000);
        the.camLai();
        assertEquals(0x6982, ViMau.batDau(the, PHIEN, 1));
    }

    @Test
    void batDauSaiDoDai() {
        TheGia the = ViMau.theCoTien(500_000);
        assertEquals(0x6700, the.gui(0x40, new byte[15], -1));
    }

    @Test
    void batDauMaPhien0() {
        TheGia the = ViMau.theCoTien(500_000);
        assertEquals(0x6A80, ViMau.batDau(the, 0, 1));
    }

    @Test
    void batDauSoDu0() {
        TheGia the = DuLieuMau.phatHanhVaDoiPin();
        assertEquals(0x6A84, ViMau.batDau(the, PHIEN, 1));
    }

    @Test
    void batDauThanhCong() {
        TheGia the = ViMau.theCoTien(500_000);
        assertEquals(0x9000, ViMau.batDau(the, PHIEN, 7));
        assertEquals(0x9000, the.gui(0x42, null, 17));
        assertEquals(hex(noi(new byte[] { 1 }, so8(PHIEN), so4(7), so4(ViMau.TG))), hex(the.duLieu()));
        assertEquals(500_000, ViMau.soDu(the));
        assertEquals(1, ViMau.counter(the));
        assertEquals(1, ViMau.trangThai(the)[16]);
    }

    // ---------- END_SESSION ----------

    @Test
    void ketThucChuaPin() {
        TheGia the = ViMau.theCoTien(500_000);
        ViMau.batDau(the, PHIEN, 1);
        the.camLai();
        assertEquals(0x6982, ViMau.ketThuc(the, PHIEN, 100, 10));
    }

    @Test
    void ketThucSaiDoDai() {
        TheGia the = ViMau.theCoTien(500_000);
        ViMau.batDau(the, PHIEN, 1);
        assertEquals(0x6700, the.gui(0x41, new byte[19], 0xB2));
    }

    @Test
    void ketThucKhongCoPhien() {
        TheGia the = ViMau.theCoTien(500_000);
        assertEquals(0x6985, ViMau.ketThuc(the, PHIEN, 100, 10));
    }

    @Test
    void ketThucSaiMaPhienKhongTru() {
        TheGia the = ViMau.theCoTien(500_000);
        ViMau.batDau(the, PHIEN, 1);
        assertEquals(0x6A80, ViMau.ketThuc(the, PHIEN + 1, 12_500, 3500));
        assertEquals(500_000, ViMau.soDu(the));
        assertEquals(1, ViMau.trangThai(the)[16]);
    }

    @Test
    void ketThucThanhCongSoTungByte() {
        TheGia the = ViMau.theCoTien(500_000);
        ViMau.batDau(the, PHIEN, 3);
        assertEquals(0x9000, ViMau.ketThuc(the, PHIEN, 12_500, 3500));
        byte[] r = the.duLieu();
        assertEquals(178, r.length);
        byte[] mong = noi(new byte[] { 2, 2 }, DuLieuMau.MA_THE.getBytes(), so4(2), so8(PHIEN), so4(3),
            so4(12_500), so4(3500), so4(487_500), so4(12_500), so4(ViMau.TG + 600));
        assertEquals(hex(mong), hex(java.util.Arrays.copyOf(r, 50)));

        long[] v = ViMau.vi(the);
        assertEquals(487_500, v[0]);
        assertEquals(12_500, v[1]);
        assertEquals(2, ViMau.counter(the));
        the.gui(0x42, null, 17);
        assertArrayEquals(new byte[17], the.duLieu());
        assertArrayEquals(r, ViMau.bienNhanCuoi(the));
    }

    @Test
    void ketThucOTrangThaiKhoa() { // kich ban 2.7: bi khoa giua phien van ket thuc duoc
        TheGia the = ViMau.theCoTien(500_000);
        ViMau.batDau(the, PHIEN, 1);
        the.datTrangThai(Ma.KHOA);
        assertEquals(0x9000, ViMau.ketThuc(the, PHIEN, 10_000, 2000));
        assertEquals(490_000, ViMau.soDu(the));
    }

    @Test
    void ketThucVuotSoDuChiTruSoDu() { // kich ban 3.4: luoi an toan cuoi
        TheGia the = ViMau.theCoTien(10_000);
        ViMau.batDau(the, PHIEN, 1);
        assertEquals(0x9000, ViMau.ketThuc(the, PHIEN, 15_000, 4000));
        byte[] r = the.duLieu();
        assertEquals(10_000, docSo4(r, 30));
        assertEquals(0, docSo4(r, 38));
        assertEquals(0, ViMau.soDu(the));
        assertEquals(0, ViMau.trangThai(the)[16]);
    }

    @Test
    void ketThucSoTien0() {
        TheGia the = ViMau.theCoTien(10_000);
        ViMau.batDau(the, PHIEN, 1);
        assertEquals(0x9000, ViMau.ketThuc(the, PHIEN, 0, 0));
        assertEquals(10_000, ViMau.soDu(the));
        assertEquals(2, ViMau.counter(the));
    }
}
