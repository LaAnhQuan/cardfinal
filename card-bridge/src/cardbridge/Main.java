package cardbridge;

import java.math.BigInteger;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;

/**
 * card-bridge: cau noi giua giao dien web va the.
 * Tham so: --the sim|pcsc (mac dinh sim), --cong 8090.
 */
public final class Main {
    private Main() {}

    public static void main(String[] args) throws Exception {
        String loaiThe = "sim";
        int cong = 8090;
        for (int i = 0; i + 1 < args.length; i += 2) {
            switch (args[i]) {
                case "--the" -> loaiThe = args[i + 1];
                case "--cong" -> cong = Integer.parseInt(args[i + 1]);
                default -> throw new IllegalArgumentException("Tham so la: " + args[i]);
            }
        }
        KetNoiThe the = switch (loaiThe) {
            case "sim" -> new TheJCardSim();
            case "pcsc" -> new ThePcsc();
            default -> throw new IllegalArgumentException("--the phai la sim hoac pcsc");
        };
        // Moc 1: khoa server tam, sinh moi moi lan chay. Moc 3: lay tu backend.
        MayChu mc = new MayChu(new DichVuThe(the, taoModulusServer()), the.moTa(), cong);
        mc.batDau();
        System.out.println("card-bridge dang chay: http://127.0.0.1:" + cong + "/api/trang-thai  (the: " + loaiThe + ")");
        System.out.println("Nhan Ctrl+C de dung.");
    }

    /** Modulus RSA-1024 khong dau, dung 128 byte. */
    static byte[] taoModulusServer() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(1024);
        BigInteger n = ((RSAPublicKey) g.generateKeyPair().getPublic()).getModulus();
        byte[] b = n.toByteArray();
        byte[] r = new byte[128];
        System.arraycopy(b, b.length - 128, r, 0, 128);
        return r;
    }
}
