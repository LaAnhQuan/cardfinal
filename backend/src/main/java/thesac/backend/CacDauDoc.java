package thesac.backend;

import java.util.Map;
import java.util.TreeMap;

/** Cac dau doc cua bridge: cong -> dich vu the cua dau doc do. Request den cong nao thi dung dau doc ay. */
final class CacDauDoc {
    private final Map<Integer, DichVuThe> theoCong = new TreeMap<>();

    void them(int cong, DichVuThe dv) { theoCong.put(cong, dv); }

    DichVuThe theoCong(int cong) {
        DichVuThe dv = theoCong.get(cong);
        if (dv != null) return dv;
        if (theoCong.size() == 1) return theoCong.values().iterator().next(); // test: cong ngau nhien
        throw new LoiThe(404, "Bridge không có đầu đọc ở cổng " + cong);
    }

    java.util.Set<Integer> cacCong() { return theoCong.keySet(); }
}
