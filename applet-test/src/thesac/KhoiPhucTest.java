package thesac;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.util.Arrays;
import javax.crypto.Cipher;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Dot 2 (hop 16/12 muc 8): quen PIN -> admin lay lai master key K.
 * O day test dong vai SERVER bang mot cap khoa RSA-1024 that (khoa rieng chi server giu).
 */
class KhoiPhucTest {
    static KeyPair server;

    @BeforeAll
    static void taoKhoaServer() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(1024);
        server = g.generateKeyPair();
    }

    static byte[] modulus128(BigInteger n) {
        byte[] b = n.toByteArray();
        return Arrays.copyOfRange(b, b.length - 128, b.length);
    }

    /** ISSUE voi khoa cong khai THAT cua server, roi doi PIN sang 654321 va ghi ho so. */
    static TheGia theCoHoSo() {
        TheGia the = new TheGia();
        byte[] d = new byte[140];
        System.arraycopy(DuLieuMau.MA_THE.getBytes(), 0, d, 0, 12);
        System.arraycopy(modulus128(((RSAPublicKey) server.getPublic()).getModulus()), 0, d, 12, 128);
        assertEquals(0x9000, the.gui(0x02, d, -1));
        the.gui(0x10, DuLieuMau.PIN_TAM.getBytes(), -1);
        assertEquals(0x9000, the.gui(0x11, (DuLieuMau.PIN_TAM + DuLieuMau.PIN_MOI).getBytes(), -1));
        assertEquals(0x9000, the.gui(0x21, HoSoTest.hoSoMau(), -1));
        return the;
    }

    static void khoaPin(TheGia the) {
        for (int i = 0; i < 5; i++) the.gui(0x10, "000000".getBytes(), -1);
        assertEquals(0x6983, the.gui(0x10, DuLieuMau.PIN_MOI.getBytes(), -1), "PIN da khoa");
    }

    /** Server: mo ban du phong lay K, ma K bang khoa cong khai cua the, ky "EVR1"|ma the|nonce|goi 1. */
    static byte[][] serverLam(byte[] nonceVaDuPhong, byte[] modulusThe, String maThe) throws Exception {
        byte[] nonce = Arrays.copyOf(nonceVaDuPhong, 16);
        byte[] duPhong = Arrays.copyOfRange(nonceVaDuPhong, 16, 144);
        Cipher c = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        c.init(Cipher.DECRYPT_MODE, server.getPrivate());
        byte[] k = c.doFinal(duPhong);
        assertEquals(16, k.length);

        PublicKey khoaThe = KeyFactory.getInstance("RSA")
            .generatePublic(new RSAPublicKeySpec(new BigInteger(1, modulusThe), BigInteger.valueOf(65537)));
        c.init(Cipher.ENCRYPT_MODE, khoaThe);
        byte[] khoaMoi = c.doFinal(k);

        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(server.getPrivate());
        s.update("EVR1".getBytes());
        s.update(maThe.getBytes());
        s.update(nonce);
        s.update(khoaMoi);
        return new byte[][] { khoaMoi, s.sign(), k };
    }

    static byte[] layModulusThe(TheGia the) {
        assertEquals(0x9000, the.gui(0x03, null, 0x80));
        return the.duLieu().clone();
    }

    @Test
    void quenPinAdminKhoiPhucThiVanDocDuocHoSoCu() throws Exception {
        TheGia the = theCoHoSo();
        byte[] modThe = layModulusThe(the);
        khoaPin(the);

        assertEquals(0x9000, the.gui(0x50, null, 0x90));
        assertEquals(144, the.duLieu().length);
        byte[][] sv = serverLam(the.duLieu(), modThe, DuLieuMau.MA_THE);

        assertEquals(0x9000, the.gui(0x80, 0x51, 0x0100, sv[0], -1));
        assertEquals(0x9000, the.gui(0x80, 0x51, 0x0200, sv[1], -1));

        // PIN ve 111111, mo khoa, bat doi PIN
        assertEquals(0x9000, the.gui(0x01, null, 0x19));
        assertEquals(1, the.duLieu()[0], "CHO_DOI_PIN");
        assertEquals(5, the.duLieu()[1], "so lan PIN ve 5");
        assertEquals(0x9000, the.gui(0x10, "111111".getBytes(), -1));
        assertEquals(0x9000, the.gui(0x11, ("111111" + "135790").getBytes(), -1));
        // Du lieu cu (ma bang K cu) van doc duoc: K duoc lay lai, khong phai K moi
        assertEquals(0x9000, the.gui(0x20, null, 0x80));
        assertArrayEquals(HoSoTest.hoSoMau(), the.duLieu());
    }

    @Test
    void banDuPhongChiServerMoDuocVaChuaDungK() throws Exception {
        TheGia the = theCoHoSo();
        assertEquals(0x9000, the.gui(0x50, null, 0x90));
        byte[] kServer = serverLam(the.duLieu(), layModulusThe(the), DuLieuMau.MA_THE)[2];
        // so voi K that tren the: mo hopPin bang PBKDF2(PIN) chuan
        Object app = the.applet();
        byte[] salt = (byte[]) TheGia.truong(app, "quanLyPin.saltPin");
        byte[] hop = (byte[]) TheGia.truong(app, "quanLyPin.hopPin");
        Cipher ecb = Cipher.getInstance("AES/ECB/NoPadding");
        ecb.init(Cipher.DECRYPT_MODE, new javax.crypto.spec.SecretKeySpec(KdfTest.pbkdf2(DuLieuMau.PIN_MOI, salt), "AES"));
        assertArrayEquals(ecb.doFinal(hop), kServer);
    }

    @Test
    void moiLanLayDuPhongNonceKhac() {
        TheGia the = theCoHoSo();
        the.gui(0x50, null, 0x90);
        byte[] n1 = Arrays.copyOf(the.duLieu(), 16);
        the.gui(0x50, null, 0x90);
        assertFalse(Arrays.equals(n1, Arrays.copyOf(the.duLieu(), 16)));
    }

    @Test
    void chuKyGiaThiTuChoiVaKhongDoiGi() throws Exception {
        TheGia the = theCoHoSo();
        byte[] modThe = layModulusThe(the);
        khoaPin(the);
        the.gui(0x50, null, 0x90);
        byte[][] sv = serverLam(the.duLieu(), modThe, DuLieuMau.MA_THE);
        byte[] gia = sv[1].clone();
        gia[5] ^= 1;
        the.gui(0x80, 0x51, 0x0100, sv[0], -1);
        assertEquals(0x6982, the.gui(0x80, 0x51, 0x0200, gia, -1));
        assertEquals(0x6983, the.gui(0x10, "111111".getBytes(), -1), "PIN van khoa");
        // thu lai chu ky dung voi nonce cu: nonce da huy -> 6985
        assertEquals(0x6985, the.gui(0x80, 0x51, 0x0100, sv[0], -1));
    }

    @Test
    void keGianTuKyBangKhoaKhacThiTuChoi() throws Exception {
        TheGia the = theCoHoSo();
        byte[] modThe = layModulusThe(the);
        the.gui(0x50, null, 0x90);
        byte[] nonce = Arrays.copyOf(the.duLieu(), 16);
        // ke gian tu chon K va tu ky (khong co khoa rieng server)
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(1024);
        KeyPair giaMao = g.generateKeyPair();
        Cipher c = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        c.init(Cipher.ENCRYPT_MODE, KeyFactory.getInstance("RSA")
            .generatePublic(new RSAPublicKeySpec(new BigInteger(1, modThe), BigInteger.valueOf(65537))));
        byte[] khoaMoi = c.doFinal(new byte[16]);
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(giaMao.getPrivate());
        s.update("EVR1".getBytes()); s.update(DuLieuMau.MA_THE.getBytes()); s.update(nonce); s.update(khoaMoi);
        the.gui(0x80, 0x51, 0x0100, khoaMoi, -1);
        assertEquals(0x6982, the.gui(0x80, 0x51, 0x0200, s.sign(), -1));
    }

    @Test
    void phatLaiChuKyCuChoNonceMoiThiTuChoi() throws Exception {
        TheGia the = theCoHoSo();
        byte[] modThe = layModulusThe(the);
        the.gui(0x50, null, 0x90);
        byte[][] cu = serverLam(the.duLieu(), modThe, DuLieuMau.MA_THE);
        the.gui(0x50, null, 0x90); // nonce moi
        the.gui(0x80, 0x51, 0x0100, cu[0], -1);
        assertEquals(0x6982, the.gui(0x80, 0x51, 0x0200, cu[1], -1));
    }

    @Test
    void chuKyChoTheKhacThiTuChoi() throws Exception {
        TheGia the = theCoHoSo();
        byte[] modThe = layModulusThe(the);
        the.gui(0x50, null, 0x90);
        byte[][] sv = serverLam(the.duLieu(), modThe, "EV999999"); // server ky nham ma the
        the.gui(0x80, 0x51, 0x0100, sv[0], -1);
        assertEquals(0x6982, the.gui(0x80, 0x51, 0x0200, sv[1], -1));
    }

    @Test
    void saiThuTuHoacSaiThamSo() {
        TheGia the = theCoHoSo();
        byte[] x = new byte[128];
        assertEquals(0x6985, the.gui(0x80, 0x51, 0x0100, x, -1), "chua GET_RECOVERY");
        the.gui(0x50, null, 0x90);
        assertEquals(0x6985, the.gui(0x80, 0x51, 0x0200, x, -1), "chua gui goi 1");
        assertEquals(0x6A86, the.gui(0x80, 0x51, 0x0300, x, -1));
        assertEquals(0x6700, the.gui(0x80, 0x51, 0x0100, new byte[127], -1));
        assertEquals(0x6985, new TheGia().gui(0x50, null, 0x90), "the trang");
    }

    @Test
    void rutTheGiuaChungThiPhaiLamLai() throws Exception {
        TheGia the = theCoHoSo();
        byte[] modThe = layModulusThe(the);
        the.gui(0x50, null, 0x90);
        byte[][] sv = serverLam(the.duLieu(), modThe, DuLieuMau.MA_THE);
        the.gui(0x80, 0x51, 0x0100, sv[0], -1);
        the.chon(); // chon lai applet = rut the: nonce trong RAM bi xoa
        assertEquals(0x6985, the.gui(0x80, 0x51, 0x0200, sv[1], -1));
    }
}
