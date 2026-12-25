package thesac.server.dich_vu;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thesac.server.LoiNghiepVu;
import thesac.server.du_lieu.ChuThe;
import thesac.server.du_lieu.ChuTheRepository;
import thesac.server.du_lieu.LenhNapRepository;
import thesac.server.du_lieu.NguoiDungRepository;
import thesac.server.du_lieu.PhienSacRepository;
import thesac.server.du_lieu.The;
import thesac.server.du_lieu.TheRepository;
import thesac.server.du_lieu.Tram;
import thesac.server.du_lieu.TramRepository;

/**
 * Trang cua chu the. chuTheId luon lay tu tai khoan dang dang nhap (token), KHONG tu tham so request,
 * nen chu the chi thay the va lich su cua chinh minh. So du la so server ghi o lan giao dich cuoi; so tren the la chuan.
 */
@Service
public class DichVuCuaToi {
    private final NguoiDungRepository nguoiDungRepo;
    private final ChuTheRepository chuTheRepo;
    private final TheRepository theRepo;
    private final PhienSacRepository phienRepo;
    private final LenhNapRepository lenhRepo;
    private final TramRepository tramRepo;
    private final DichVuThe dvThe;

    public DichVuCuaToi(NguoiDungRepository nguoiDungRepo, ChuTheRepository chuTheRepo, TheRepository theRepo,
        PhienSacRepository phienRepo, LenhNapRepository lenhRepo, TramRepository tramRepo, DichVuThe dvThe) {
        this.nguoiDungRepo = nguoiDungRepo;
        this.chuTheRepo = chuTheRepo;
        this.theRepo = theRepo;
        this.phienRepo = phienRepo;
        this.lenhRepo = lenhRepo;
        this.tramRepo = tramRepo;
        this.dvThe = dvThe;
    }

    /** Ho so chu the gan voi tai khoan; tai khoan chua gan → 403. */
    public long chuTheCua(long nguoiDungId) {
        Long id = nguoiDungRepo.findById(nguoiDungId).map(n -> n.getChuTheId()).orElse(null);
        if (id == null) throw new LoiNghiepVu(403, "Tài khoản chưa gắn với chủ thẻ nào");
        return id;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> hoSoVaThe(long chuTheId) {
        ChuThe c = chuTheRepo.findById(chuTheId).orElseThrow(() -> LoiNghiepVu.khongCo("Không có hồ sơ chủ thẻ"));
        Map<String, Object> hoSo = new LinkedHashMap<>();
        hoSo.put("hoTen", c.getHoTen());
        hoSo.put("soDienThoai", c.getSoDienThoai());
        hoSo.put("bienSo", c.getBienSo());
        hoSo.put("loaiXe", c.getLoaiXe());
        hoSo.put("congSac", c.getCongSac());
        List<Map<String, Object>> the = theRepo.findByChuThe_IdOrderByMaThe(chuTheId).stream().map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("maThe", t.getMaThe());
            m.put("trangThai", t.getTrangThai().name());
            m.put("soDu", t.getSoDu());
            m.put("tongChi", t.getTongChi());
            m.put("hang", t.getHang());
            m.put("phanTramGiam", DichVuThe.phanTramGiam(t.getHang()));
            m.put("taoLuc", t.getTaoLuc().toString());
            return m;
        }).toList();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("hoSo", hoSo);
        m.put("the", the);
        return m;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> phien(long chuTheId) {
        List<String> ma = maThe(chuTheId);
        if (ma.isEmpty()) return List.of();
        Map<Integer, String> tenTram = tramRepo.findAll().stream()
            .collect(Collectors.toMap(Tram::getMaTram, Tram::getTen));
        return phienRepo.findTop50ByMaTheInOrderByTaoLucDesc(ma).stream().map(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("maPhien", String.valueOf(p.getMaPhien()));
            m.put("maThe", p.getMaThe());
            m.put("maTram", p.getMaTram());
            m.put("tenTram", tenTram.get(p.getMaTram()));
            m.put("giaKwh", p.getGiaKwh());
            m.put("phanTramGiam", p.getPhanTramGiam());
            m.put("wh", p.getWhCuoi());
            m.put("soTien", p.getSoTien());
            m.put("trangThai", p.getTrangThai().name());
            m.put("taoLuc", p.getTaoLuc().toString());
            m.put("ketThucLuc", p.getKetThucLuc() == null ? null : p.getKetThucLuc().toString());
            return m;
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> nap(long chuTheId) {
        List<String> ma = maThe(chuTheId);
        if (ma.isEmpty()) return List.of();
        return lenhRepo.findTop50ByMaTheInOrderByTaoLucDesc(ma).stream().map(l -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("maLenh", String.valueOf(l.getMaLenh()));
            m.put("maThe", l.getMaThe());
            m.put("soTien", l.getSoTien());
            m.put("hinhThuc", l.getHinhThuc().name());
            m.put("trangThai", l.getTrangThai().name());
            m.put("taoLuc", l.getTaoLuc().toString());
            return m;
        }).toList();
    }

    public void baoMat(long chuTheId, String maThe) { dvThe.baoMat(maThe, chuTheId); }

    private List<String> maThe(long chuTheId) {
        return theRepo.findByChuThe_IdOrderByMaThe(chuTheId).stream().map(The::getMaThe).toList();
    }

}
