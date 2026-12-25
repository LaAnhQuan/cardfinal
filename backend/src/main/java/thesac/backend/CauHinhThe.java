package thesac.backend;

import java.math.BigInteger;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import org.apache.catalina.connector.Connector;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Tao cac dau doc theo the.che-do (sim | pcsc) va the.so-dau-doc.
 * So dau doc N > 1 (chi sim): bridge nghe them cong server.port+1 ... server.port+N-1, moi cong mot dau doc,
 * tat ca dung chung mot KhoTheGia (chuyen the giua quay va tram duoc).
 */
@Configuration
class CauHinhThe {

    @Bean
    CacDauDoc cacDauDoc(@Value("${the.che-do:sim}") String cheDo, @Value("${server.port:8090}") int cong,
        @Value("${the.so-dau-doc:1}") int soDauDoc) throws NoSuchAlgorithmException {
        if (soDauDoc < 1 || soDauDoc > 10) throw new IllegalArgumentException("the.so-dau-doc phai tu 1 den 10");
        if (!cheDo.equals("sim") && !cheDo.equals("pcsc"))
            throw new IllegalArgumentException("the.che-do phai la sim hoac pcsc, khong phai: " + cheDo);
        if (cheDo.equals("pcsc") && soDauDoc > 1)
            throw new IllegalArgumentException("Che do pcsc chi co mot dau doc (the.so-dau-doc=1)");

        // Moc 1: khoa server tam, sinh moi moi lan chay. Dung chung cho moi dau doc.
        byte[] modulus = taoModulusServer();
        SoKhoaThe soKhoa = new SoKhoaThe();
        KhoTheGia kho = new KhoTheGia();
        CacDauDoc ds = new CacDauDoc();
        for (int i = 0; i < soDauDoc; i++) {
            KetNoiThe k;
            if (cheDo.equals("pcsc")) k = new ThePcsc();
            else {
                k = new TheJCardSim(kho, cong + i);
                k.theMoi(); // moi dau doc bat dau voi mot the trang
            }
            ds.them(cong + i, new DichVuThe(k, modulus, soKhoa));
        }
        return ds;
    }

    /** Mo them cong cho dau doc thu 2, 3, ... (cung dia chi 127.0.0.1 voi cong chinh). */
    @Bean
    WebServerFactoryCustomizer<TomcatServletWebServerFactory> congThem(
        @Value("${server.port:8090}") int cong, @Value("${the.so-dau-doc:1}") int soDauDoc) {
        return f -> {
            for (int i = 1; i < soDauDoc && cong != 0; i++) {
                Connector c = new Connector(TomcatServletWebServerFactory.DEFAULT_PROTOCOL);
                c.setPort(cong + i);
                c.setProperty("address", "127.0.0.1");
                f.addAdditionalTomcatConnectors(c);
            }
        };
    }

    /** Modulus RSA-1024 khong dau, dung 128 byte. */
    static byte[] taoModulusServer() throws NoSuchAlgorithmException {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(1024);
        BigInteger n = ((RSAPublicKey) g.generateKeyPair().getPublic()).getModulus();
        byte[] b = n.toByteArray();
        byte[] r = new byte[128];
        System.arraycopy(b, b.length - 128, r, 0, 128);
        return r;
    }
}
