package thesac.backend;

import java.math.BigInteger;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Tao ket noi the theo the.che-do (sim | pcsc) va dich vu the. */
@Configuration
class CauHinhThe {

    @Bean
    KetNoiThe ketNoiThe(@Value("${the.che-do:sim}") String cheDo) {
        return switch (cheDo) {
            case "sim" -> new TheJCardSim();
            case "pcsc" -> new ThePcsc();
            default -> throw new IllegalArgumentException("the.che-do phai la sim hoac pcsc, khong phai: " + cheDo);
        };
    }

    @Bean
    DichVuThe dichVuThe(KetNoiThe the) throws NoSuchAlgorithmException {
        // Moc 1: khoa server tam, sinh moi moi lan chay. Moc 3: lay tu CSDL.
        return new DichVuThe(the, taoModulusServer());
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
