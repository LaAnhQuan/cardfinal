package thesac;

import java.util.Arrays;

/** Du lieu ISSUE mau dung chung cho cac test. */
final class DuLieuMau {
    static final String MA_THE = "EV000001";
    static final String PIN_TAM = "123456";
    static final String PUK = "123456789012";
    static final String PIN_MOI = "654321";

    /** 154 byte: ma the 8 | modulus server 128 | PIN tam 6 | PUK 12. */
    static byte[] issue(String maThe, String pin, String puk) {
        byte[] d = new byte[154];
        System.arraycopy(maThe.getBytes(), 0, d, 0, 8);
        byte[] mod = new byte[128];
        Arrays.fill(mod, (byte) 0xC1); // khoa server gia, the khong kiem tra
        System.arraycopy(mod, 0, d, 8, 128);
        System.arraycopy(pin.getBytes(), 0, d, 136, 6);
        System.arraycopy(puk.getBytes(), 0, d, 142, 12);
        return d;
    }

    static byte[] issue() { return issue(MA_THE, PIN_TAM, PUK); }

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
