package thesac;

import static thesac.TheGia.*;

/** Tien ich gui lenh vi/phien trong test. Thoi diem mau co dinh de so tung byte bien nhan. */
final class ViMau {
    static final long TG = 1765180800L; // 2025-12-08 08:00:00 UTC

    /** TOPUP: so tien 4 | ma lenh 8 | thoi diem 4. */
    static int nap(TheGia the, long soTien, long maLenh) {
        return the.gui(0x32, noi(so4(soTien), so8(maLenh), so4(TG)), 0xAE);
    }

    /** BEGIN_SESSION: ma phien 8 | ma tram 4 | thoi diem 4. */
    static int batDau(TheGia the, long maPhien, long maTram) {
        return the.gui(0x40, noi(so8(maPhien), so4(maTram), so4(TG)), -1);
    }

    /** END_SESSION: ma phien 8 | so tien 4 | Wh 4 | thoi diem 4. */
    static int ketThuc(TheGia the, long maPhien, long soTien, long wh) {
        return the.gui(0x41, noi(so8(maPhien), so4(soTien), so4(wh), so4(TG + 600)), 0xAE);
    }

    /** GET_BALANCE -> {soDu, tongChi, hang}. */
    static long[] vi(TheGia the) {
        int sw = the.gui(0x30, null, 9);
        if (sw != 0x9000) throw new IllegalStateException("GET_BALANCE " + Integer.toHexString(sw));
        byte[] d = the.duLieu();
        return new long[] { docSo4(d, 0), docSo4(d, 4), d[8] };
    }

    static long soDu(TheGia the) { return vi(the)[0]; }

    /** GET_STATUS -> 25 byte. */
    static byte[] trangThai(TheGia the) {
        the.gui(0x01, null, 25);
        return the.duLieu();
    }

    static long counter(TheGia the) { return docSo4(trangThai(the), 13); }

    /** GET_LAST_RECEIPT -> 174 byte. */
    static byte[] bienNhanCuoi(TheGia the) {
        the.gui(0x43, null, 0xAE);
        return the.duLieu();
    }

    /** The da nap san 'soTien' (ma lenh 1). */
    static TheGia theCoTien(long soTien) {
        TheGia the = DuLieuMau.phatHanhVaDoiPin();
        if (nap(the, soTien, 1) != 0x9000) throw new IllegalStateException("TOPUP " + Integer.toHexString(the.sw()));
        return the;
    }

    private ViMau() {}
}
