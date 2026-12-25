package thesac.server.bao_mat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

/**
 * Sinh khoa rieng RSA-1024 (so mu 65537) cua server, ghi PEM PKCS#8. Chi dung JDK (chay duoc ngoai Spring):
 * server\tao-khoa-server.ps1 goi "java -cp target/classes thesac.server.bao_mat.TaoKhoaServer <file>".
 */
public final class TaoKhoaServer {
    private TaoKhoaServer() {}

    public static void taoFile(Path p) throws IOException, GeneralSecurityException {
        if (Files.exists(p)) throw new IOException("File da co, khong ghi de: " + p);
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(1024); // so mu mac dinh 65537
        KeyPair kp = g.generateKeyPair();
        String b64 = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
            .encodeToString(kp.getPrivate().getEncoded());
        if (p.getParent() != null) Files.createDirectories(p.getParent());
        Files.writeString(p, "-----BEGIN PRIVATE KEY-----\n" + b64 + "\n-----END PRIVATE KEY-----\n",
            StandardCharsets.US_ASCII);
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("Cach dung: TaoKhoaServer <duong dan file .pem>");
            System.exit(2);
        }
        Path p = Path.of(args[0]);
        taoFile(p);
        System.out.println("Da tao khoa server: " + p.toAbsolutePath());
        System.out.println("KHONG dua file nay vao git, khong gui cho ai.");
    }
}
