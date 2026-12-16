package thesac.server.dich_vu;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thesac.server.LoiNghiepVu;
import thesac.server.du_lieu.BangGia;
import thesac.server.du_lieu.BangGiaRepository;
import thesac.server.du_lieu.Tram;
import thesac.server.du_lieu.TramRepository;

/** Thong tin tram va gia dien hien hanh. */
@Service
public class DichVuTram {
    private final TramRepository tramRepo;
    private final BangGiaRepository giaRepo;
    private final long soDuToiThieu;

    public DichVuTram(TramRepository tramRepo, BangGiaRepository giaRepo,
                      @Value("${thesac.so-du-toi-thieu}") long soDuToiThieu) {
        this.tramRepo = tramRepo;
        this.giaRepo = giaRepo;
        this.soDuToiThieu = soDuToiThieu;
    }

    public Tram layTram(int maTram) {
        return tramRepo.findById(maTram).orElseThrow(() -> LoiNghiepVu.khongCo("Không có trạm " + maTram));
    }

    /** Gia (dong/kWh) hien hanh cua loai cong: dong moi nhat co hieu_luc_tu <= bay gio. */
    public long giaHienHanh(String loaiCong) {
        return giaRepo.findFirstByLoaiCongAndHieuLucTuLessThanEqualOrderByHieuLucTuDescIdDesc(loaiCong, LocalDateTime.now())
            .map(BangGia::getGiaKwh)
            .orElseThrow(() -> new LoiNghiepVu(500, "Chưa có bảng giá cho loại cổng " + loaiCong));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> thongTin(int maTram) {
        Tram t = layTram(maTram);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maTram", t.getMaTram());
        m.put("ten", t.getTen());
        m.put("loaiCong", t.getLoaiCong());
        m.put("congSuatToiDaW", t.getCongSuatToiDaW());
        m.put("giaKwh", giaHienHanh(t.getLoaiCong()));
        m.put("soDuToiThieu", soDuToiThieu);
        return m;
    }
}
