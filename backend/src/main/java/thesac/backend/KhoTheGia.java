package thesac.backend;

import com.licel.jcardsim.base.Simulator;
import com.licel.jcardsim.base.SimulatorRuntime;
import com.licel.jcardsim.utils.AIDUtil;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javacard.framework.AID;
import thesac.TheSacApplet;

/**
 * "Ngan keo" chua moi the jCardSim, dung chung cho moi dau doc cua bridge.
 * Moi the o nhieu nhat MOT dau doc: cam the vao dau doc B thi the tu roi dau doc A
 * (nhu cam the that tu quay sang tram). Du lieu the (so du, PIN...) giu nguyen; mat khi tat bridge.
 */
final class KhoTheGia {
    static final String AID_APPLET = "F045564341524401";
    private final AID aid = AIDUtil.create(AID_APPLET);

    /** So thu tu the (1, 2, ...) -> the. Moi the mot runtime rieng (khong de len nhau). */
    private final Map<Integer, Simulator> cacThe = new LinkedHashMap<>();
    /** So the -> dau doc dang giu no. */
    private final Map<Integer, Integer> oDauDoc = new HashMap<>();
    private int soKeTiep = 1;

    synchronized int taoThe() {
        Simulator sim = new Simulator(new SimulatorRuntime());
        byte[] a = Hex.tu(AID_APPLET);
        byte[] thamSo = new byte[a.length + 3]; // do dai AID | AID | 0 | 0
        thamSo[0] = (byte) a.length;
        System.arraycopy(a, 0, thamSo, 1, a.length);
        sim.installApplet(aid, TheSacApplet.class, thamSo, (short) 0, (byte) thamSo.length);
        int so = soKeTiep++;
        cacThe.put(so, sim);
        return so;
    }

    /** Cam the 'so' vao dau doc: rut khoi dau doc cu (neu co), dau doc nay nha the dang cam. */
    synchronized void cam(int so, int dauDoc) {
        Simulator sim = cacThe.get(so);
        if (sim == null) throw new LoiThe(404, "Không có thẻ giả lập số " + so);
        oDauDoc.values().removeIf(d -> d == dauDoc);
        oDauDoc.put(so, dauDoc);
        sim.reset(); // cam vao = cap dien lai: RAM xoa, PIN phai nhap lai
        sim.selectApplet(aid);
    }

    synchronized void rut(int dauDoc) { oDauDoc.values().removeIf(d -> d == dauDoc); }

    synchronized Integer theTrong(int dauDoc) {
        for (Map.Entry<Integer, Integer> e : oDauDoc.entrySet()) if (e.getValue() == dauDoc) return e.getKey();
        return null;
    }

    synchronized byte[] truyen(int dauDoc, byte[] apdu) {
        Integer so = theTrong(dauDoc);
        if (so == null) throw new LoiThe(409, "Chưa cắm thẻ vào đầu đọc");
        return cacThe.get(so).transmitCommand(apdu);
    }

    /** Moi the: so, maThe, dangCam (o dau doc nay), oDauDoc (dau doc dang giu, null = dang rut ra). */
    synchronized List<Map<String, Object>> danhSach(int dauDoc) {
        List<Map<String, Object>> ds = new ArrayList<>();
        for (Map.Entry<Integer, Simulator> e : cacThe.entrySet()) {
            Integer o = oDauDoc.get(e.getKey());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("so", e.getKey());
            m.put("maThe", maThe(e.getValue(), o != null));
            m.put("dangCam", o != null && o == dauDoc);
            m.put("oDauDoc", o);
            ds.add(m);
        }
        return ds;
    }

    /**
     * GET_STATUS (khong can PIN, khong doi trang thai). The dang nam o dau doc nao do thi gui thang
     * (khong SELECT lai, de khong lam mat PIN da nhap o dau doc do).
     */
    private String maThe(Simulator sim, boolean dangCam) {
        if (!dangCam) sim.selectApplet(aid);
        byte[] r = sim.transmitCommand(new byte[] { (byte) 0x80, 0x01, 0, 0, 0x1D });
        if (r.length < 27 || r[0] == 0) return null;
        return new String(r, 4, 12, StandardCharsets.US_ASCII);
    }
}
