package thesac.server.bao_mat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import thesac.server.du_lieu.VaiTro;

/**
 * JWT HS256 tu viet (chi JDK): header.payload.chuKy, chu ky = HMAC-SHA256(khoa bi mat).
 * Khoa bi mat lay tu bien moi truong THESAC_JWT_SECRET (khong ghi vao file). Khong dat thi sinh ngau nhien
 * moi lan khoi dong: token cu het hieu luc khi server chay lai (chap nhan duoc cho do an).
 */
@Component
public class MaJwt {
    private static final Logger LOG = LoggerFactory.getLogger(MaJwt.class);
    static final long THOI_HAN_GIAY = 8 * 3600; // mot ca lam viec
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder D64 = Base64.getUrlDecoder();
    private static final String HEADER = B64.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final byte[] khoa;
    private final ObjectMapper json = new ObjectMapper();

    public MaJwt(@Value("${thesac.jwt-secret:}") String biMat) {
        if (biMat == null || biMat.length() < 32) {
            khoa = new byte[32];
            new SecureRandom().nextBytes(khoa);
            LOG.warn("Chua dat THESAC_JWT_SECRET (>= 32 ky tu): dung khoa ngau nhien, dang nhap lai sau moi lan chay server");
        } else {
            khoa = biMat.getBytes(StandardCharsets.UTF_8);
        }
    }

    /** Nguoi dang goi API, lay tu token. */
    public record NguoiGoi(long id, String tenDangNhap, VaiTro vaiTro) {}

    public String tao(long id, String tenDangNhap, VaiTro vaiTro) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("sub", tenDangNhap);
        p.put("id", id);
        p.put("vaiTro", vaiTro.name());
        p.put("exp", System.currentTimeMillis() / 1000 + THOI_HAN_GIAY);
        try {
            String than = HEADER + "." + B64.encodeToString(json.writeValueAsBytes(p));
            return than + "." + B64.encodeToString(hmac(than));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Kiem chu ky va han; sai thi tra null. */
    public NguoiGoi kiem(String token) {
        try {
            String[] t = token.split("\\.");
            if (t.length != 3 || !t[0].equals(HEADER)) return null;
            byte[] chuKy = D64.decode(t[2]);
            if (!MessageDigest.isEqual(chuKy, hmac(t[0] + "." + t[1]))) return null; // so sanh thoi gian hang
            Map<?, ?> p = json.readValue(D64.decode(t[1]), Map.class);
            if (((Number) p.get("exp")).longValue() < System.currentTimeMillis() / 1000) return null;
            return new NguoiGoi(((Number) p.get("id")).longValue(), (String) p.get("sub"),
                VaiTro.valueOf((String) p.get("vaiTro")));
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] hmac(String s) throws Exception {
        Mac m = Mac.getInstance("HmacSHA256");
        m.init(new SecretKeySpec(khoa, "HmacSHA256"));
        return m.doFinal(s.getBytes(StandardCharsets.US_ASCII));
    }
}
