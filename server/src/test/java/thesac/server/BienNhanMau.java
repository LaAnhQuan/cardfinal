package thesac.server;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

/**
 * Dung bien nhan mau 46 byte dung bo cuc data-model.md muc 2 (big-endian, khong dau) de test server khong can the.
 * [0]ver [1]loai [2..10)ma the [10..14)counter [14..22)ma tham chieu [22..26)ma tram [26..30)so tien
 * [30..34)Wh [34..38)so du sau [38..42)tong chi sau [42..46)thoi diem.
 */
final class BienNhanMau {
    static final int DAI = 46;
    static final long THOI_DIEM = 1_797_000_000L;

    private BienNhanMau() {}

    static byte[] dung(int phienBan, int loai, String maThe, long counter, long maThamChieu, long maTram,
                       long soTien, long wh, long soDuSau, long tongChiSau, long thoiDiem) {
        ByteBuffer b = ByteBuffer.allocate(DAI);
        b.put((byte) phienBan).put((byte) loai);
        b.put(maThe.getBytes(StandardCharsets.US_ASCII), 0, 8);
        b.putInt((int) counter).putLong(maThamChieu).putInt((int) maTram);
        b.putInt((int) soTien).putInt((int) wh).putInt((int) soDuSau).putInt((int) tongChiSau).putInt((int) thoiDiem);
        return b.array();
    }

    /** Bien nhan nap: ma tram 0, Wh 0. */
    static byte[] nap(String maThe, long counter, long maLenh, long soTien, long soDuSau, long tongChiSau) {
        return dung(1, 1, maThe, counter, maLenh, 0, soTien, 0, soDuSau, tongChiSau, THOI_DIEM);
    }

    /** Bien nhan sac. */
    static byte[] sac(String maThe, long counter, long maPhien, long maTram, long soTien, long wh,
                      long soDuSau, long tongChiSau) {
        return dung(1, 2, maThe, counter, maPhien, maTram, soTien, wh, soDuSau, tongChiSau, THOI_DIEM);
    }

    /** 46 byte + 128 byte chu ky (buoc 1: toan 0), nhu the tra ve. */
    static byte[] kemChuKy(byte[] bienNhan, byte[] chuKy) {
        byte[] kq = new byte[DAI + 128];
        System.arraycopy(bienNhan, 0, kq, 0, DAI);
        if (chuKy != null) System.arraycopy(chuKy, 0, kq, DAI, 128);
        return kq;
    }

    static String hex(byte[] b) {
        return HexFormat.of().withUpperCase().formatHex(b);
    }
}
