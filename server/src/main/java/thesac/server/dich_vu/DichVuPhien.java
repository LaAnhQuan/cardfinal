package thesac.server.dich_vu;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thesac.server.LoiNghiepVu;
import thesac.server.du_lieu.PhienSac;
import thesac.server.du_lieu.PhienSacRepository;
import thesac.server.du_lieu.The;
import thesac.server.du_lieu.Tram;
import thesac.server.du_lieu.TrangThaiPhien;

/**
 * Phien sac tren server: tao (chot gia + % giam), bat dau, bao tien do, ket thuc (tinh so tien cuoi), huy.
 * Tien chi that su bi tru khi the END_SESSION; server doi soat bang bien nhan (DoiSoat).
 */
@Service
public class DichVuPhien {
    /** Phien chan khong cho tao phien moi cung the. */
    private static final EnumSet<TrangThaiPhien> PHIEN_CHAN =
        EnumSet.of(TrangThaiPhien.DANG_SAC, TrangThaiPhien.CHO_BIEN_NHAN);

    private final SecureRandom ngauNhien = new SecureRandom();
    private final DichVuThe dvThe;
    private final DichVuTram dvTram;
    private final PhienSacRepository phienRepo;
    private final long soDuToiThieu;

    public DichVuPhien(DichVuThe dvThe, DichVuTram dvTram, PhienSacRepository phienRepo,
                       @Value("${thesac.so-du-toi-thieu}") long soDuToiThieu) {
        this.dvThe = dvThe;
        this.dvTram = dvTram;
        this.phienRepo = phienRepo;
        this.soDuToiThieu = soDuToiThieu;
    }

    /** Tao phien: tra maPhien, giaKwh, phanTramGiam, soDu. Hang lay tu server, khong nhan tu request. */
    @Transactional
    public Map<String, Object> tao(String maThe, Integer maTram) {
        if (maTram == null) throw LoiNghiepVu.saiDuLieu("Thiếu maTram");
        The the = dvThe.layTheDeSua(maThe);
        DichVuThe.kiemHoatDong(the);
        Tram tram = dvTram.layTram(maTram);
        if (!tram.isHoatDong()) throw LoiNghiepVu.xungDot("Trạm " + maTram + " đang tạm ngừng");
        if (!phienRepo.findByMaTheAndTrangThaiInOrderByTaoLucDesc(maThe, PHIEN_CHAN).isEmpty())
            throw LoiNghiepVu.xungDot("Thẻ đang có phiên sạc chưa xong, hãy kết thúc phiên đó trước");
        if (the.getSoDu() < soDuToiThieu)
            throw LoiNghiepVu.saiDuLieu("Số dư dưới 50.000 đ, vui lòng nạp tiền tại quầy");

        int hang = Math.max(the.getHang(), DichVuThe.hangTheoTongChi(the.getTongChi()));
        PhienSac p = new PhienSac();
        p.setMaPhien(maPhienMoi());
        p.setMaThe(maThe);
        p.setMaTram(tram.getMaTram());
        p.setGiaKwh(dvTram.giaHienHanh(tram.getLoaiCong()));
        p.setPhanTramGiam(DichVuThe.phanTramGiam(hang));
        p.setWhCuoi(0);
        p.setTrangThai(TrangThaiPhien.TAO);
        p.setTaoLuc(LocalDateTime.now());
        phienRepo.save(p);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maPhien", String.valueOf(p.getMaPhien()));
        m.put("giaKwh", p.getGiaKwh());
        m.put("phanTramGiam", p.getPhanTramGiam());
        m.put("soDu", the.getSoDu());
        return m;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> doc(long maPhien) {
        PhienSac p = layPhien(maPhien);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maPhien", String.valueOf(p.getMaPhien()));
        m.put("trangThai", p.getTrangThai().name());
        m.put("maThe", p.getMaThe());
        m.put("maTram", p.getMaTram());
        m.put("giaKwh", p.getGiaKwh());
        m.put("phanTramGiam", p.getPhanTramGiam());
        m.put("whCuoi", p.getWhCuoi());
        m.put("soTien", p.getSoTien());
        return m;
    }

    /** Web bao the da BEGIN_SESSION xong: TAO → DANG_SAC. */
    @Transactional
    public void batDau(long maPhien) {
        PhienSac p = layPhien(maPhien);
        if (p.getTrangThai() != TrangThaiPhien.TAO) throw khongDuoc(p, "bắt đầu");
        p.setTrangThai(TrangThaiPhien.DANG_SAC);
    }

    /** Luu Wh moi nhat, tra so tien theo cong thuc (chua gioi han theo so du). */
    @Transactional
    public long tienDo(long maPhien, Long wh) {
        PhienSac p = layPhien(maPhien);
        if (p.getTrangThai() != TrangThaiPhien.DANG_SAC) throw khongDuoc(p, "báo tiến độ");
        long w = kiemWh(p, wh);
        long tien = TinhTien.soTien(w, p.getGiaKwh(), p.getPhanTramGiam());
        p.setWhCuoi(w);
        return tien;
    }

    /**
     * So tien cuoi = min(cong thuc, so du server). Duoc o TAO (phien do: the da bat dau ma web chua bao) va DANG_SAC;
     * goi lai o CHO_BIEN_NHAN tra dung so cu.
     */
    @Transactional
    public long ketThuc(long maPhien, Long wh) {
        PhienSac p = layPhien(maPhien);
        switch (p.getTrangThai()) {
            case CHO_BIEN_NHAN -> { return p.getSoTien(); }
            case KET_THUC, HUY -> throw khongDuoc(p, "kết thúc");
            default -> { }
        }
        long w = kiemWh(p, wh);
        The the = dvThe.layThe(p.getMaThe());
        long tien = Math.min(TinhTien.soTien(w, p.getGiaKwh(), p.getPhanTramGiam()), the.getSoDu());
        p.setWhCuoi(w);
        p.setSoTien(tien);
        p.setTrangThai(TrangThaiPhien.CHO_BIEN_NHAN);
        p.setKetThucLuc(LocalDateTime.now());
        return tien;
    }

    /** Huy phien TAO (the chua bat dau). */
    @Transactional
    public void huy(long maPhien) {
        PhienSac p = layPhien(maPhien);
        if (p.getTrangThai() != TrangThaiPhien.TAO) throw khongDuoc(p, "hủy");
        p.setTrangThai(TrangThaiPhien.HUY);
    }

    private PhienSac layPhien(long maPhien) {
        return phienRepo.findById(maPhien).orElseThrow(() -> LoiNghiepVu.khongCo("Không có phiên sạc " + maPhien));
    }

    private static long kiemWh(PhienSac p, Long wh) {
        if (wh == null) throw LoiNghiepVu.saiDuLieu("Thiếu wh");
        if (wh < 0) throw LoiNghiepVu.saiDuLieu("wh không được âm");
        if (wh < p.getWhCuoi())
            throw LoiNghiepVu.saiDuLieu("wh (" + wh + ") nhỏ hơn lần báo trước (" + p.getWhCuoi() + ")");
        return wh;
    }

    private static LoiNghiepVu khongDuoc(PhienSac p, String viec) {
        return LoiNghiepVu.xungDot("Phiên " + p.getMaPhien() + " đang ở trạng thái " + p.getTrangThai()
            + ", không " + viec + " được");
    }

    /** Ma phien ngau nhien 63 bit, khac 0, sinh lai neu trung (research muc 5). */
    private long maPhienMoi() {
        while (true) {
            long ma = ngauNhien.nextLong() & Long.MAX_VALUE;
            if (ma != 0 && !phienRepo.existsById(ma)) return ma;
        }
    }
}
