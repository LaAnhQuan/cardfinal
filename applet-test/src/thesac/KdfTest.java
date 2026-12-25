package thesac;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

/**
 * Hop 16/12: khoa boc master key K dan xuat tu PIN bang PBKDF2-HMAC-SHA256.
 * So ket qua cua the (tu viet tren Java Card) voi PBKDF2WithHmacSHA256 chuan cua Java.
 */
class KdfTest {

    /** PBKDF2 chuan cua Java: 16 byte (AES-128). */
    static byte[] pbkdf2(String pin, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, MatMa.SO_VONG, 128);
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
    }

    private static MatMa matMa(TheGia the) { return (MatMa) TheGia.truong(the.applet(), "matMa"); }

    @Test
    void danXuatKhoaGiongPbkdf2ChuanCuaJava() throws Exception {
        TheGia the = new TheGia();
        byte[] salt = new byte[16];
        for (int i = 0; i < 16; i++) salt[i] = (byte) (i * 17 + 3);
        for (String pin : new String[] {"111111", "654321", "000000"}) {
            byte[] ra = new byte[32];
            matMa(the).danXuatKhoa(pin.getBytes(), (short) 0, (short) 6, salt, (short) 0, ra, (short) 0);
            assertArrayEquals(pbkdf2(pin, salt), Arrays.copyOf(ra, 16), "PIN " + pin);
        }
    }

    @Test
    void cungPinKhacSaltThiKhacKhoa() {
        TheGia the = new TheGia();
        byte[] a = new byte[32], b = new byte[32];
        byte[] s1 = new byte[16], s2 = new byte[16];
        s2[15] = 1;
        matMa(the).danXuatKhoa("111111".getBytes(), (short) 0, (short) 6, s1, (short) 0, a, (short) 0);
        matMa(the).danXuatKhoa("111111".getBytes(), (short) 0, (short) 6, s2, (short) 0, b, (short) 0);
        assertFalse(Arrays.equals(a, b));
    }

    /**
     * Tu ben ngoai, chi bang PBKDF2 chuan + AES: lay salt va hop tren the, mo ra K, giai duoc ho so.
     * Chung minh: du lieu ma bang K (master key), K boc bang khoa dan xuat tu PIN.
     */
    @Test
    void moKBangPbkdf2ChuanRoiGiaiDuocHoSo() throws Exception {
        TheGia the = DuLieuMau.theDaDoiPin();             // PIN 654321, dang xac thuc
        byte[] hoSo = HoSoTest.hoSoMau();
        assertEquals(0x9000, the.gui(0x21, hoSo, -1));

        Object app = the.applet();
        byte[] salt = (byte[]) TheGia.truong(app, "quanLyPin.saltPin");
        byte[] hop = (byte[]) TheGia.truong(app, "quanLyPin.hopPin");
        byte[] maHoSo = (byte[]) TheGia.truong(app, "hoSo.maHoSo"); // IV 16 | AES-CBC(K, ho so)

        Cipher ecb = Cipher.getInstance("AES/ECB/NoPadding");
        ecb.init(Cipher.DECRYPT_MODE, new SecretKeySpec(pbkdf2(DuLieuMau.PIN_MOI, salt), "AES"));
        byte[] k = ecb.doFinal(hop);

        Cipher cbc = Cipher.getInstance("AES/CBC/NoPadding");
        cbc.init(Cipher.DECRYPT_MODE, new SecretKeySpec(k, "AES"), new IvParameterSpec(maHoSo, 0, 16));
        assertArrayEquals(hoSo, cbc.doFinal(maHoSo, 16, maHoSo.length - 16));

        // PIN sai -> khoa sai -> K sai -> khong ra ho so
        ecb.init(Cipher.DECRYPT_MODE, new SecretKeySpec(pbkdf2("111111", salt), "AES"));
        byte[] kSai = ecb.doFinal(hop);
        assertFalse(Arrays.equals(k, kSai));
    }

    /** Doi PIN: salt moi, hop moi, nhung K khong doi (ho so khong phai ma lai). */
    @Test
    void doiPinThiSaltVaHopDoiConKGiuNguyen() throws Exception {
        TheGia the = DuLieuMau.theDaDoiPin();
        the.gui(0x21, HoSoTest.hoSoMau(), -1);
        Object app = the.applet();
        byte[] salt1 = ((byte[]) TheGia.truong(app, "quanLyPin.saltPin")).clone();
        byte[] hop1 = ((byte[]) TheGia.truong(app, "quanLyPin.hopPin")).clone();
        byte[] maHoSo1 = ((byte[]) TheGia.truong(app, "hoSo.maHoSo")).clone();

        assertEquals(0x9000, the.gui(0x11, (DuLieuMau.PIN_MOI + "246810").getBytes(), -1));
        byte[] salt2 = (byte[]) TheGia.truong(app, "quanLyPin.saltPin");
        byte[] hop2 = (byte[]) TheGia.truong(app, "quanLyPin.hopPin");
        assertFalse(Arrays.equals(salt1, salt2), "salt moi");
        assertFalse(Arrays.equals(hop1, hop2), "hop moi");
        assertArrayEquals(maHoSo1, (byte[]) TheGia.truong(app, "hoSo.maHoSo"), "ho so ma khong doi");

        Cipher ecb = Cipher.getInstance("AES/ECB/NoPadding");
        ecb.init(Cipher.DECRYPT_MODE, new SecretKeySpec(pbkdf2(DuLieuMau.PIN_MOI, salt1), "AES"));
        byte[] k1 = ecb.doFinal(hop1);
        ecb.init(Cipher.DECRYPT_MODE, new SecretKeySpec(pbkdf2("246810", salt2), "AES"));
        assertArrayEquals(k1, ecb.doFinal(hop2), "cung mot K");
    }

    /** Do thoi gian VERIFY_PIN tren jCardSim (chi in ra; the that cham hon nhieu). */
    @Test
    void doThoiGianVerify() {
        TheGia the = DuLieuMau.theDaDoiPin();
        int n = 20;
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) assertEquals(0x9000, the.gui(0x10, DuLieuMau.PIN_MOI.getBytes(), -1));
        double ms = (System.nanoTime() - t0) / 1e6 / n;
        System.out.printf("[DO] VERIFY_PIN voi PBKDF2 %d vong tren jCardSim: %.1f ms/lan%n", MatMa.SO_VONG, ms);
    }
}
