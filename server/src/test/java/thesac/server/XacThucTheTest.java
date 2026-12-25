package thesac.server;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import thesac.server.du_lieu.ThachThucRepository;

/**
 * Challenge-response (hop 16/12 muc 1): server sinh R, "the" ky bang khoa rieng, server kiem bang khoa cong khai
 * luu trong MySQL. O day dung cap khoa RSA-1024 sinh bang Java de dong vai the.
 */
class XacThucTheTest extends HoTroTest {
    @Autowired ThachThucRepository thachThucRepo;

    @AfterEach
    void boToken() { token = null; }

    /** "The" gia lap: ma the + cap khoa; khoa cong khai da dang ky len server. */
    record TheMau(String maThe, KeyPair khoa) {}

    private TheMau dangKyTheCoKhoa() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(1024);
        KeyPair kp = g.generateKeyPair();
        byte[] n = ((RSAPublicKey) kp.getPublic()).getModulus().toByteArray();
        byte[] mod = new byte[128];
        System.arraycopy(n, n.length - 128, mod, 0, 128);
        String ma = maTheMoi();
        goiPost("/api/the", Map.of("maThe", ma, "khoaCongKhai", Base64.getEncoder().encodeToString(mod),
            "hoSo", hoSoMau()), 200);
        return new TheMau(ma, kp);
    }

    /** The ky "EVA1" | ma the | R (giong applet, lenh AUTHENTICATE). */
    private static String ky(TheMau t, String maThe, String rHex) throws Exception {
        byte[] m = new byte[32];
        System.arraycopy("EVA1".getBytes(StandardCharsets.US_ASCII), 0, m, 0, 4);
        System.arraycopy(maThe.getBytes(StandardCharsets.US_ASCII), 0, m, 4, 12);
        System.arraycopy(HexFormat.of().parseHex(rHex), 0, m, 16, 16);
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(t.khoa().getPrivate());
        s.update(m);
        return HexFormat.of().formatHex(s.sign());
    }

    private JsonNode xin(String maThe) throws Exception {
        return goiPost("/api/xac-thuc-the/thach-thuc", Map.of("maThe", maThe), 200);
    }

    private JsonNode kiem(JsonNode tt, String chuKy, int ma) throws Exception {
        return goiPost("/api/xac-thuc-the/kiem", Map.of("maThachThuc", tt.get("maThachThuc").asText(),
            "chuKy", chuKy), ma);
    }

    @Test
    void theThatKyDungThiHopLe() throws Exception {
        TheMau t = dangKyTheCoKhoa();
        JsonNode tt = xin(t.maThe());
        assertEquals(32, tt.get("thachThuc").asText().length(), "R 16 byte");
        JsonNode kq = kiem(tt, ky(t, t.maThe(), tt.get("thachThuc").asText()), 200);
        assertTrue(kq.get("thatThe").asBoolean());
        assertEquals(t.maThe(), kq.get("maThe").asText());
        assertEquals("HOAT_DONG", kq.get("trangThai").asText());
    }

    @Test
    void theGiaKhacKhoaThiSai() throws Exception {
        TheMau that = dangKyTheCoKhoa();
        TheMau gia = dangKyTheCoKhoa(); // the khac: khoa rieng khac
        JsonNode tt = xin(that.maThe());
        // the gia ghi ma the that nhung ky bang khoa cua no
        JsonNode kq = kiem(tt, ky(gia, that.maThe(), tt.get("thachThuc").asText()), 200);
        assertFalse(kq.get("thatThe").asBoolean());
        assertTrue(kq.get("lyDo").asText().contains("thẻ giả"));
    }

    @Test
    void chuKyChoRKhacThiSai() throws Exception {
        TheMau t = dangKyTheCoKhoa();
        JsonNode tt1 = xin(t.maThe());
        JsonNode tt2 = xin(t.maThe());
        // phat lai chu ky cua challenge 1 cho challenge 2
        String chuKyCu = ky(t, t.maThe(), tt1.get("thachThuc").asText());
        assertFalse(kiem(tt2, chuKyCu, 200).get("thatThe").asBoolean());
    }

    @Test
    void moiChallengeChiDungMotLan() throws Exception {
        TheMau t = dangKyTheCoKhoa();
        JsonNode tt = xin(t.maThe());
        String chuKy = ky(t, t.maThe(), tt.get("thachThuc").asText());
        assertTrue(kiem(tt, chuKy, 200).get("thatThe").asBoolean());
        assertTrue(kiem(tt, chuKy, 409).get("loi").asText().contains("đã dùng"));
    }

    @Test
    void challengeHetHanThiTuChoi() throws Exception {
        TheMau t = dangKyTheCoKhoa();
        JsonNode tt = xin(t.maThe());
        var c = thachThucRepo.findById(tt.get("maThachThuc").asLong()).orElseThrow();
        c.setHetHan(LocalDateTime.now().minusSeconds(1));
        thachThucRepo.save(c);
        JsonNode kq = kiem(tt, ky(t, t.maThe(), tt.get("thachThuc").asText()), 200);
        assertFalse(kq.get("thatThe").asBoolean());
        assertTrue(kq.get("lyDo").asText().contains("hết hạn"));
    }

    @Test
    void theChuaDangKyThi404() throws Exception {
        goiPost("/api/xac-thuc-the/thach-thuc", Map.of("maThe", "096999999988"), 404);
        goiPost("/api/xac-thuc-the/thach-thuc", Map.of("maThe", "ABC"), 400);
    }

    @Test
    void chuKySaiDinhDangThi400() throws Exception {
        TheMau t = dangKyTheCoKhoa();
        JsonNode tt = xin(t.maThe());
        kiem(tt, "abcd", 400);
        // loi dinh dang khong lam mat challenge: van kiem duoc
        assertTrue(kiem(tt, ky(t, t.maThe(), tt.get("thachThuc").asText()), 200).get("thatThe").asBoolean());
    }

    @Test
    void chuTheKhongGoiDuoc() throws Exception {
        TheMau t = dangKyTheCoKhoa();
        token = null;
        goiPost("/api/the/" + t.maThe() + "/tai-khoan", Map.of("tenDangNhap", "ct" + t.maThe(),
            "matKhau", "matkhau-chu"), 200);
        token = "";
        token = goiPost("/api/dang-nhap", Map.of("tenDangNhap", "ct" + t.maThe(), "matKhau", "matkhau-chu"), 200)
            .get("token").asText();
        goiPost("/api/xac-thuc-the/thach-thuc", Map.of("maThe", t.maThe()), 403);
    }

}
