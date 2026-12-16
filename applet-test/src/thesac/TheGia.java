package thesac;

import com.licel.jcardsim.base.Simulator;
import com.licel.jcardsim.base.SimulatorRuntime;
import com.licel.jcardsim.utils.AIDUtil;
import javacard.framework.AID;
import java.util.Arrays;

/** "The gia" cho test: mot the jCardSim da cai TheSacApplet. */
public class TheGia {
    public static final String AID_APPLET = "F045564341524401";

    private final SimulatorRuntime runtime = new SimulatorRuntime();
    private final Simulator sim = new Simulator(runtime);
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

    /** Doi tuong applet dang chay (chi de test doc truong rieng bang reflection). */
    public Object applet() { return runtime.lookupApplet(aid).getApplet(); }

    /** Doc truong rieng 'ten' (co the long nhau: "hoSo.maHoSo"). */
    public static Object truong(Object o, String ten) {
        try {
            for (String t : ten.split("\\.")) {
                java.lang.reflect.Field f = o.getClass().getDeclaredField(t);
                f.setAccessible(true);
                o = f.get(o);
            }
            return o;
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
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

    /** Dat thang truong trangThai cua applet (thu trang thai KHOA khi chua co lenh LOCK). */
    public void datTrangThai(byte tt) {
        try {
            java.lang.reflect.Field f = applet().getClass().getDeclaredField("trangThai");
            f.setAccessible(true);
            f.setByte(applet(), tt);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    /** So 4 byte big-endian. */
    public static byte[] so4(long v) {
        return new byte[] { (byte) (v >> 24), (byte) (v >> 16), (byte) (v >> 8), (byte) v };
    }

    /** So 8 byte big-endian. */
    public static byte[] so8(long v) {
        byte[] r = new byte[8];
        for (int i = 0; i < 8; i++) r[i] = (byte) (v >> (56 - 8 * i));
        return r;
    }

    /** Doc so 4 byte khong dau. */
    public static long docSo4(byte[] b, int vt) {
        return ((b[vt] & 0xFFL) << 24) | ((b[vt + 1] & 0xFFL) << 16) | ((b[vt + 2] & 0xFFL) << 8) | (b[vt + 3] & 0xFFL);
    }

    /** Doc so 8 byte. */
    public static long docSo8(byte[] b, int vt) {
        long r = 0;
        for (int i = 0; i < 8; i++) r = (r << 8) | (b[vt + i] & 0xFFL);
        return r;
    }

    /** Noi nhieu mang. */
    public static byte[] noi(byte[]... ds) {
        int n = 0;
        for (byte[] d : ds) n += d.length;
        byte[] r = new byte[n];
        int i = 0;
        for (byte[] d : ds) { System.arraycopy(d, 0, r, i, d.length); i += d.length; }
        return r;
    }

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
