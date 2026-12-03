package thesac;

import com.licel.jcardsim.base.Simulator;
import com.licel.jcardsim.utils.AIDUtil;
import javacard.framework.AID;
import java.util.Arrays;

/** "The gia" cho test: mot the jCardSim da cai TheSacApplet. */
public class TheGia {
    public static final String AID_APPLET = "F045564341524401";

    private final Simulator sim = new Simulator();
    private final AID aid = AIDUtil.create(AID_APPLET);
    private byte[] duLieu = new byte[0];
    private int sw;

    public TheGia() {
        byte[] aidByte = hex(AID_APPLET);
        byte[] thamSo = new byte[aidByte.length + 3]; // do dai AID | AID | 0 | 0
        thamSo[0] = (byte) aidByte.length;
        System.arraycopy(aidByte, 0, thamSo, 1, aidByte.length);
        sim.installApplet(aid, TheSacApplet.class, thamSo, (short) 0, (byte) thamSo.length);
        chon();
    }

    /** SELECT applet. */
    public boolean chon() { return sim.selectApplet(aid); }

    /** Rut the ra roi cam lai: reset the, SELECT lai. */
    public void camLai() { sim.reset(); chon(); }

    /** Gui APDU: CLA INS P1 P2 [Lc du lieu] [Le]. le < 0 = khong gui Le. Tra ve SW. */
    public int gui(int cla, int ins, byte[] data, int le) { return gui(cla, ins, 0, data, le); }

    /** Gui APDU co P1P2 (16 bit). */
    public int gui(int cla, int ins, int p1p2, byte[] data, int le) {
        int n = data == null ? 0 : data.length;
        byte[] c = new byte[4 + (n > 0 ? 1 + n : 0) + (le >= 0 ? 1 : 0)];
        c[0] = (byte) cla; c[1] = (byte) ins;
        c[2] = (byte) (p1p2 >> 8); c[3] = (byte) p1p2;
        int i = 4;
        if (n > 0) { c[i++] = (byte) n; System.arraycopy(data, 0, c, i, n); i += n; }
        if (le >= 0) c[i] = (byte) le;
        byte[] r = sim.transmitCommand(c);
        sw = (r[r.length - 2] & 0xFF) << 8 | (r[r.length - 1] & 0xFF);
        duLieu = Arrays.copyOf(r, r.length - 2);
        return sw;
    }

    public int gui(int ins, byte[] data, int le) { return gui(0x80, ins, data, le); }

    public byte[] duLieu() { return duLieu; }
    public int sw() { return sw; }

    public static byte[] hex(String s) {
        s = s.replace(" ", "");
        byte[] r = new byte[s.length() / 2];
        for (int i = 0; i < r.length; i++) r[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return r;
    }

    public static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02X", x));
        return s.toString();
    }
}
