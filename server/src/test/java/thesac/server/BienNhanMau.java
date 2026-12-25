package thesac.server;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAKeyGenParameterSpec;
import java.util.Arrays;
import java.util.HexFormat;

/**
 * Dung bien nhan mau 46 byte dung bo cuc data-model.md muc 2 (big-endian, khong dau) de test server khong can the.
 * [0]ver [1]loai [2..10)ma the [10..14)counter [14..22)ma tham chieu [22..26)ma tram [26..30)so tien
 * [30..34)Wh [34..38)so du sau [38..42)tong chi sau [42..46)thoi diem.
 */
final class BienNhanMau {
    static final int DAI = 46;
    static final long THOI_DIEM = 1_797_000_000L;

    /** Cap khoa dong vai "the" (moi lan chay test), dang ky len server qua HoTroTest.khoaMau(). */
    private static final KeyPair KHOA = taoKhoa();

    private BienNhanMau() {}

    private static KeyPair taoKhoa() {
        try {
            KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
            g.initialize(new RSAKeyGenParameterSpec(1024, RSAKeyGenParameterSpec.F4));
            return g.generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Modulus 128 byte khong dau. */
    static byte[] modulus() {
        byte[] m = ((RSAPublicKey) KHOA.getPublic()).getModulus().toByteArray();
        return m.length == 128 ? m : Arrays.copyOfRange(m, m.length - 128, m.length);
    }

    /** SHA256withRSA tren 46 byte, nhu the ky. */
    static byte[] ky(byte[] bienNhan) {
        try {
            Signature s = Signature.getInstance("SHA256withRSA");
            s.initSign(KHOA.getPrivate());
            s.update(bienNhan, 0, DAI);
            return s.sign();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }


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

    /** 46 byte + 128 byte chu ky, nhu the tra ve. chuKy null = ky dung bang khoa cua "the". */
    static byte[] kemChuKy(byte[] bienNhan, byte[] chuKy) {
        byte[] kq = new byte[DAI + 128];
        System.arraycopy(bienNhan, 0, kq, 0, DAI);
        System.arraycopy(chuKy != null ? chuKy : ky(bienNhan), 0, kq, DAI, 128);
        return kq;
    }

    /** 46 byte + 128 byte 0 (bien nhan khong chu ky, kieu buoc 1 cu). */
    static byte[] khongKy(byte[] bienNhan) {
        return Arrays.copyOf(bienNhan, DAI + 128);
    }

    /** Hex gui server: mang 46 byte duoc ky tu dong (nhu the that); mang khac giu nguyen. */
    static String hex(byte[] b) {
        return HexFormat.of().withUpperCase().formatHex(b.length == DAI ? kemChuKy(b, null) : b);
    }

    /** Hex dung nguyen byte (khong ky them). */
    static String hexTho(byte[] b) {
        return HexFormat.of().withUpperCase().formatHex(b);
    }
}
