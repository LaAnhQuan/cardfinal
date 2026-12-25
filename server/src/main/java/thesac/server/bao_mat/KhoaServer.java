package thesac.server.bao_mat;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import thesac.server.LoiNghiepVu;

/**
 * Cap khoa RSA-1024 cua server (hop 16/12 muc 8, khoi phuc khi quen PIN).
 * - Khoa cong khai: dua xuong the luc phat hanh; the dung no ma ban du phong K.
 * - Khoa rieng: mo ban du phong va ky lenh khoi phuc. Nam trong FILE NGOAI REPO
 *   (mac dinh %USERPROFILE%\.thesac\khoa-server.pem, doi bang bien moi truong THESAC_KHOA_SERVER),
 *   KHONG BAO GIO commit. Tao bang server\tao-khoa-server.ps1.
 * Khong co file: server van chay, chi phat hanh the moi va khoi phuc bao loi 503.
 */
@Component
public class KhoaServer {
    private static final Logger LOG = LoggerFactory.getLogger(KhoaServer.class);
    private static final BigInteger SO_MU = BigInteger.valueOf(65537);

    private final Path duongDan;
    private final RSAPrivateCrtKey khoaRieng;

    public KhoaServer(@Value("${thesac.khoa-server}") String duongDan,
            @Value("${thesac.khoa-server-tu-tao:false}") boolean tuTao) {
        this.duongDan = Path.of(duongDan);
        RSAPrivateCrtKey k = null;
        try {
            if (!Files.exists(this.duongDan) && tuTao) taoFile(this.duongDan); // chi profile test
            if (Files.exists(this.duongDan)) {
                k = doc(this.duongDan);
                LOG.info("Da nap khoa server tu {}", this.duongDan);
            } else {
                LOG.warn("Chua co khoa server ({}): chay server\\tao-khoa-server.ps1. Phat hanh the va khoi phuc PIN "
                    + "se bao loi.", this.duongDan);
            }
        } catch (IOException | GeneralSecurityException | IllegalArgumentException e) {
            LOG.error("Khong doc duoc khoa server {}: {}", this.duongDan, e.getMessage());
        }
        this.khoaRieng = k;
    }

    public boolean coKhoa() { return khoaRieng != null; }

    /** Khoa rieng; chua co -> 503. Chi dung ben trong server. */
    public PrivateKey khoaRieng() {
        kiemCo();
        return khoaRieng;
    }

    /** Modulus 128 byte (so mu luon 65537). */
    public byte[] modulus() {
        kiemCo();
        return modulus128(khoaRieng.getModulus());
    }

    private void kiemCo() {
        if (khoaRieng == null)
            throw new LoiNghiepVu(503, "Server chưa có khóa (" + duongDan + "). Chạy server\\tao-khoa-server.ps1 rồi khởi động lại server");
    }

    static byte[] modulus128(BigInteger n) {
        byte[] b = n.toByteArray();
        return Arrays.copyOfRange(b, b.length - 128, b.length);
    }

    static RSAPrivateCrtKey doc(Path p) throws IOException, GeneralSecurityException {
        String pem = Files.readString(p, StandardCharsets.US_ASCII)
            .replace("-----BEGIN PRIVATE KEY-----", "").replace("-----END PRIVATE KEY-----", "").replaceAll("\\s", "");
        var k = (RSAPrivateCrtKey) KeyFactory.getInstance("RSA")
            .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(pem)));
        if (k.getModulus().bitLength() != 1024 || !SO_MU.equals(k.getPublicExponent()))
            throw new IllegalArgumentException("khoa server phai la RSA-1024, so mu 65537 (the chi ho tro nhu vay)");
        return k;
    }

    /** Sinh cap khoa moi, ghi khoa rieng dang PEM (PKCS#8). Khong ghi de file da co. */
    public static void taoFile(Path p) throws IOException, GeneralSecurityException {
        TaoKhoaServer.taoFile(p);
    }
}
