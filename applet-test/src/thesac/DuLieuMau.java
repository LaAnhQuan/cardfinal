package thesac;

import java.util.Arrays;

/** Du lieu ISSUE mau dung chung cho cac test. */
final class DuLieuMau {
    static final String MA_THE = "001260000011"; // tinh 001, nam 26, so 000001, Luhn 1
    /** PIN mac dinh the tu dat khi phat hanh (khong co PUK). */
    static final String PIN_TAM = "111111";
    static final String PIN_MOI = "654321";

    /**
     * Modulus khoa cong khai server (RSA-1024 that, sinh mot lan cho ca bo test). The dung no de ma ban
     * du phong K luc ISSUE nen phai la khoa RSA hop le (khoa gia C1C1.. bi thu vien RSA tu choi).
     */
    static final byte[] KHOA_SERVER = taoKhoaServer();

    private static byte[] taoKhoaServer() {
        try {
            java.security.KeyPairGenerator g = java.security.KeyPairGenerator.getInstance("RSA");
            g.initialize(1024);
            byte[] n = ((java.security.interfaces.RSAPublicKey) g.generateKeyPair().getPublic()).getModulus().toByteArray();
            return Arrays.copyOfRange(n, n.length - 128, n.length);
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 140 byte: ma the 12 | modulus server 128. */
    static byte[] issue(String maThe) {
        byte[] d = new byte[140];
        System.arraycopy(maThe.getBytes(), 0, d, 0, Math.min(12, maThe.length()));
        System.arraycopy(KHOA_SERVER, 0, d, 12, 128);
        return d;
    }

    static byte[] issue() { return issue(MA_THE); }

    /** The moi da phat hanh voi du lieu mau. */
    static TheGia theDaPhatHanh() {
        TheGia the = new TheGia();
        if (the.gui(0x02, issue(), -1) != 0x9000) throw new IllegalStateException("ISSUE hong: " + the.sw());
        return the;
    }

    /** The da phat hanh, da VERIFY PIN tam va doi sang PIN_MOI (dang HOAT_DONG, da xac thuc). */
    static TheGia theDaDoiPin() {
        TheGia the = theDaPhatHanh();
        the.gui(0x10, PIN_TAM.getBytes(), -1);
        if (the.gui(0x11, (PIN_TAM + PIN_MOI).getBytes(), -1) != 0x9000)
            throw new IllegalStateException("CHANGE_PIN hong: " + Integer.toHexString(the.sw()));
        return the;
    }

    /** The HOAT_DONG, da VERIFY PIN moi: san sang cho lenh vi/phien. */
    static TheGia phatHanhVaDoiPin() {
        TheGia the = theDaDoiPin();
        if (the.gui(0x10, PIN_MOI.getBytes(), -1) != 0x9000)
            throw new IllegalStateException("VERIFY hong: " + Integer.toHexString(the.sw()));
        return the;
    }

    private DuLieuMau() {}
}
