package thesac.backend;

import com.licel.jcardsim.base.Simulator;
import com.licel.jcardsim.utils.AIDUtil;
import javacard.framework.AID;
import thesac.TheSacApplet;

/** The gia lap trong bo nho: cai TheSacApplet vao jCardSim. Mat khi tat bridge. */
final class TheJCardSim implements KetNoiThe {
    static final String AID_APPLET = "F045564341524401";
    private final AID aid = AIDUtil.create(AID_APPLET);
    private Simulator sim;

    TheJCardSim() { theMoi(); }

    @Override
    public synchronized void theMoi() {
        sim = new Simulator();
        byte[] a = Hex.tu(AID_APPLET);
        byte[] thamSo = new byte[a.length + 3]; // do dai AID | AID | 0 | 0
        thamSo[0] = (byte) a.length;
        System.arraycopy(a, 0, thamSo, 1, a.length);
        sim.installApplet(aid, TheSacApplet.class, thamSo, (short) 0, (byte) thamSo.length);
        sim.selectApplet(aid);
    }

    @Override
    public synchronized byte[] truyen(byte[] apdu) { return sim.transmitCommand(apdu); }

    @Override
    public synchronized void rutThe() {
        sim.reset();
        sim.selectApplet(aid);
    }

    @Override
    public String moTa() { return "jCardSim (thẻ giả lập)"; }
}
