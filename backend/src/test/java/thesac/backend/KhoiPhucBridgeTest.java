package thesac.backend;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.util.Arrays;
import java.util.Map;
import javax.crypto.Cipher;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Dot 2: quen PIN -> admin khoi phuc qua bridge (bridge chi chuyen du lieu; o day test dong vai server). */
class KhoiPhucBridgeTest {
    static KeyPair server;
    static String modServerHex;

    @BeforeAll
    static void khoa() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(1024);
        server = g.generateKeyPair();
        byte[] n = ((RSAPublicKey) server.getPublic()).getModulus().toByteArray();
        modServerHex = Hex.sang(Arrays.copyOfRange(n, n.length - 128, n.length));
    }

    /** Viec cua server: mo ban du phong, ma lai K cho the, ky. */
    static String[] serverLam(String duLieuTheHex, byte[] modThe, String maThe) throws Exception {
        byte[] d = Hex.tu(duLieuTheHex);
        Cipher c = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        c.init(Cipher.DECRYPT_MODE, server.getPrivate());
        byte[] k = c.doFinal(Arrays.copyOfRange(d, 16, 144));
        c.init(Cipher.ENCRYPT_MODE, KeyFactory.getInstance("RSA").generatePublic(
            new RSAPublicKeySpec(new BigInteger(1, modThe), BigInteger.valueOf(65537))));
        byte[] khoaMoi = c.doFinal(k);
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(server.getPrivate());
        s.update("EVR1".getBytes());
        s.update(maThe.getBytes());
        s.update(Arrays.copyOf(d, 16));
        s.update(khoaMoi);
        return new String[] { Hex.sang(khoaMoi), Hex.sang(s.sign()) };
    }

    private static DichVuThe theCoHoSoBiKhoaPin() {
        DichVuThe dv = DichVuTheTest.moi();
        Map<String, Object> ph = dv.phatHanh("001260000011", modServerHex);
        assertEquals(true, ph.get("coKhoiPhuc"));
        dv.xacThucPin("111111");
        dv.ghiHoSo(DichVuTheTest.hoSoMau());
        dv.doiPin("111111", "654321");
        for (int i = 0; i < 5; i++) {
            try { dv.xacThucPin("000000"); } catch (LoiThe e) { /* sai PIN */ }
        }
        assertEquals(0, dv.trangThai().get("lanPin"));
        return dv;
    }

    @Test
    void khoiPhucXongThiPin111111VaHoSoCuConNguyen() throws Exception {
        DichVuThe dv = theCoHoSoBiKhoaPin();
        byte[] modThe = Hex.tu((String) dv.khoaCongKhai().get("modulus"));
        Map<String, Object> d = dv.layDuLieuKhoiPhuc();
        assertEquals("001260000011", d.get("maThe"));
        assertEquals(288, ((String) d.get("duLieuThe")).length());
        String[] sv = serverLam((String) d.get("duLieuThe"), modThe, "001260000011");
        dv.napKhoaKhoiPhuc(sv[0], sv[1]);

        assertEquals("CHO_DOI_PIN", dv.trangThai().get("tenTrangThai"));
        assertEquals(5, dv.trangThai().get("lanPin"));
        dv.xacThucPin("111111");
        dv.doiPin("111111", "246810");
        assertEquals("Nguyễn Văn Á", dv.docHoSo().get("hoTen"));
    }

    @Test
    void chuKySaiThiBao409() throws Exception {
        DichVuThe dv = theCoHoSoBiKhoaPin();
        byte[] modThe = Hex.tu((String) dv.khoaCongKhai().get("modulus"));
        String[] sv = serverLam((String) dv.layDuLieuKhoiPhuc().get("duLieuThe"), modThe, "001260000029");
        LoiThe e = DichVuTheTest.loi(() -> dv.napKhoaKhoiPhuc(sv[0], sv[1]));
        assertEquals(409, e.http);
        assertTrue(e.getMessage().contains("chữ ký server"));
        // nonce da huy: phai lay lai
        assertEquals(409, DichVuTheTest.loi(() -> dv.napKhoaKhoiPhuc(sv[0], sv[1])).http);
    }

    @Test
    void saiDinhDang() {
        DichVuThe dv = DichVuTheTest.moi();
        assertEquals(409, DichVuTheTest.loi(dv::layDuLieuKhoiPhuc).http); // the trang
        assertEquals(400, DichVuTheTest.loi(() -> dv.napKhoaKhoiPhuc("ab", "cd")).http);
        assertEquals(400, DichVuTheTest.loi(() -> dv.phatHanh("001260000011", "1234")).http);
        assertEquals(400, DichVuTheTest.loi(() -> dv.phatHanh("001260000011", "00".repeat(128))).http);
    }

    @Test
    void phatHanhKhongKhoaServerThatThiKhongKhoiPhucDuoc() {
        assertEquals(false, DichVuTheTest.moi().phatHanh("001260000011").get("coKhoiPhuc"));
    }
}
