package thesac.server;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import javax.crypto.Cipher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Quen PIN (hop 16/12 muc 8): nhan vien tao yeu cau, admin khac duyet, server mo ban du phong lay lai K.
 * Test dong vai THE: co cap khoa RSA rieng va K; ban du phong = RSA(khoa cong khai server, K).
 */
class KhoiPhucTest extends HoTroTest {
    private static final AtomicInteger SO = new AtomicInteger();
    private static final HexFormat HEX = HexFormat.of();

    @AfterEach
    void boToken() { token = null; }

    record TheMau(String maThe, KeyPair khoa, byte[] k) {}

    private String taoVaDangNhap(String vaiTro) throws Exception {
        token = null;
        String ten = "kp" + vaiTro.toLowerCase() + SO.incrementAndGet() + System.nanoTime() % 100000;
        goiPost("/api/nguoi-dung", Map.of("tenDangNhap", ten, "hoTen", "Người " + ten,
            "matKhau", "matkhau-123", "vaiTro", vaiTro), 200);
        token = "";
        return goiPost("/api/dang-nhap", Map.of("tenDangNhap", ten, "matKhau", "matkhau-123"), 200)
            .get("token").asText();
    }

    private TheMau dangKyThe() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(1024);
        KeyPair kp = g.generateKeyPair();
        byte[] n = ((RSAPublicKey) kp.getPublic()).getModulus().toByteArray();
        String ma = maTheMoi();
        token = null;
        goiPost("/api/the", Map.of("maThe", ma, "khoaCongKhai",
            Base64.getEncoder().encodeToString(Arrays.copyOfRange(n, n.length - 128, n.length)), "hoSo", hoSoMau()), 200);
        byte[] k = new byte[16];
        new SecureRandom().nextBytes(k);
        return new TheMau(ma, kp, k);
    }

    private static PublicKey khoaCong(byte[] modulus) throws Exception {
        return KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(new BigInteger(1, modulus),
            BigInteger.valueOf(65537)));
    }

    /** The: nonce 16 | ban du phong (K ma bang khoa cong khai server lay tu /api/khoa-server). */
    private String duLieuThe(TheMau t, byte[] nonce) throws Exception {
        token = null;
        byte[] modServer = HEX.parseHex(goiGet("/api/khoa-server", 200).get("modulus").asText());
        assertEquals(128, modServer.length);
        Cipher c = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        c.init(Cipher.ENCRYPT_MODE, khoaCong(modServer));
        byte[] duPhong = c.doFinal(t.k());
        byte[] d = new byte[144];
        System.arraycopy(nonce, 0, d, 0, 16);
        System.arraycopy(duPhong, 0, d, 16, 128);
        return HEX.formatHex(d);
    }

    private String taoYeuCau(String maThe, String tokenNv) throws Exception {
        token = tokenNv;
        JsonNode y = goiPost("/api/khoi-phuc", Map.of("maThe", maThe, "lyDo", "Quên PIN, đã kiểm CCCD"), 200);
        assertEquals("CHO_DUYET", y.get("trangThai").asText());
        return y.get("id").asText();
    }

    @Test
    void duLuongNhanVienTaoAdminDuyetServerTraKDungChoThe() throws Exception {
        TheMau t = dangKyThe();
        String nv = taoVaDangNhap("NHAN_VIEN");
        String id = taoYeuCau(t.maThe(), nv);

        // chua duyet thi chua thuc hien duoc
        byte[] nonce = new byte[16];
        nonce[0] = 7;
        String dl = duLieuThe(t, nonce);
        token = nv;
        goiPost("/api/khoi-phuc/" + id + "/thuc-hien", Map.of("duLieuThe", dl), 409);

        token = null; // admin
        assertEquals("DA_DUYET", goiPost("/api/khoi-phuc/" + id + "/duyet", Map.of("ghiChu", "ok"), 200)
            .get("trangThai").asText());

        token = nv;
        JsonNode kq = goiPost("/api/khoi-phuc/" + id + "/thuc-hien", Map.of("duLieuThe", dl), 200);
        byte[] khoaMoi = HEX.parseHex(kq.get("khoaMoi").asText());
        byte[] chuKy = HEX.parseHex(kq.get("chuKy").asText());

        // The giai K bang khoa rieng cua no: dung K ban dau
        Cipher c = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        c.init(Cipher.DECRYPT_MODE, t.khoa().getPrivate());
        assertArrayEquals(t.k(), c.doFinal(khoaMoi));
        // The kiem chu ky server tren "EVR1" | ma the | nonce | khoaMoi
        token = null;
        byte[] modServer = HEX.parseHex(goiGet("/api/khoa-server", 200).get("modulus").asText());
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initVerify(khoaCong(modServer));
        s.update("EVR1".getBytes());
        s.update(t.maThe().getBytes());
        s.update(nonce);
        s.update(khoaMoi);
        assertTrue(s.verify(chuKy));

        token = nv;
        JsonNode xong = goiPost("/api/khoi-phuc/" + id + "/hoan-tat", null, 200);
        assertEquals("DA_XONG", xong.get("trangThai").asText());
        assertEquals(1, xong.get("soLanThucHien").asInt());
        goiPost("/api/khoi-phuc/" + id + "/thuc-hien", Map.of("duLieuThe", dl), 409); // da dong
    }

    @Test
    void nguoiDuyetPhaiKhacNguoiTao() throws Exception {
        TheMau t = dangKyThe();
        token = null; // admin tu tao
        String id = goiPost("/api/khoi-phuc", Map.of("maThe", t.maThe(), "lyDo", "Quên PIN"), 200).get("id").asText();
        assertTrue(goiPost("/api/khoi-phuc/" + id + "/duyet", null, 409).get("loi").asText().contains("khác người tạo"));
        // admin thu hai duyet duoc
        token = taoVaDangNhap("ADMIN");
        goiPost("/api/khoi-phuc/" + id + "/duyet", null, 200);
    }

    @Test
    void nhanVienKhongDuyetDuoc() throws Exception {
        TheMau t = dangKyThe();
        String nv = taoVaDangNhap("NHAN_VIEN");
        String nv2 = taoVaDangNhap("NHAN_VIEN");
        String id = taoYeuCau(t.maThe(), nv);
        token = nv2;
        goiPost("/api/khoi-phuc/" + id + "/duyet", null, 403);
        token = taoVaDangNhap("TRAM");
        goiPost("/api/khoi-phuc", Map.of("maThe", t.maThe(), "lyDo", "x"), 403);
    }

    @Test
    void tuChoiThiKhongThucHienDuoc() throws Exception {
        TheMau t = dangKyThe();
        String nv = taoVaDangNhap("NHAN_VIEN");
        String id = taoYeuCau(t.maThe(), nv);
        token = null;
        assertEquals("TU_CHOI", goiPost("/api/khoi-phuc/" + id + "/tu-choi", Map.of("ghiChu", "Giấy tờ không khớp"), 200)
            .get("trangThai").asText());
        token = nv;
        goiPost("/api/khoi-phuc/" + id + "/thuc-hien", Map.of("duLieuThe", duLieuThe(t, new byte[16])), 409);
        // bi tu choi thi tao yeu cau moi duoc
        token = nv;
        goiPost("/api/khoi-phuc", Map.of("maThe", t.maThe(), "lyDo", "Mang giấy tờ đúng"), 200);
    }

    @Test
    void moiTheChiMotYeuCauDangMo() throws Exception {
        TheMau t = dangKyThe();
        String nv = taoVaDangNhap("NHAN_VIEN");
        taoYeuCau(t.maThe(), nv);
        token = nv;
        goiPost("/api/khoi-phuc", Map.of("maThe", t.maThe(), "lyDo", "lần 2"), 409);
        goiPost("/api/khoi-phuc", Map.of("maThe", "096999999970", "lyDo", "x"), 404);
        goiPost("/api/khoi-phuc", Map.of("maThe", t.maThe(), "lyDo", " "), 400);
    }

    @Test
    void banDuPhongSaiThiBaoCapTheMoi() throws Exception {
        TheMau t = dangKyThe();
        String nv = taoVaDangNhap("NHAN_VIEN");
        String id = taoYeuCau(t.maThe(), nv);
        token = null;
        goiPost("/api/khoi-phuc/" + id + "/duyet", null, 200);
        token = nv;
        // the cu (phat hanh truoc khi co khoi phuc): ban du phong toan 0
        JsonNode loi = goiPost("/api/khoi-phuc/" + id + "/thuc-hien", Map.of("duLieuThe", "00".repeat(144)), 409);
        assertTrue(loi.get("loi").asText().contains("cấp thẻ mới"));
        goiPost("/api/khoi-phuc/" + id + "/thuc-hien", Map.of("duLieuThe", "abcd"), 400);
        goiPost("/api/khoi-phuc/" + id + "/hoan-tat", null, 409); // chua thuc hien thanh cong
    }

    @Test
    void danhSachLocTheoTrangThai() throws Exception {
        TheMau t = dangKyThe();
        String nv = taoVaDangNhap("NHAN_VIEN");
        String id = taoYeuCau(t.maThe(), nv);
        token = nv;
        JsonNode ds = goiGet("/api/khoi-phuc?trangThai=CHO_DUYET", 200).get("yeuCau");
        boolean co = false;
        for (JsonNode y : ds) co |= y.get("id").asText().equals(id);
        assertTrue(co);
        goiGet("/api/khoi-phuc?trangThai=LUNG_TUNG", 400);
    }
}
