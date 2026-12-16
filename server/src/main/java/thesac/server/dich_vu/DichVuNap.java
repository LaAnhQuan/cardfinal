package thesac.server.dich_vu;

import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thesac.server.LoiNghiepVu;
import thesac.server.du_lieu.HinhThucNap;
import thesac.server.du_lieu.LenhNap;
import thesac.server.du_lieu.LenhNapRepository;
import thesac.server.du_lieu.The;
import thesac.server.du_lieu.TrangThaiLenh;

/** Lenh nap tien tai quay: tao (ma tang dan), huy. Tien chi thuc su vao the khi the TOPUP. */
@Service
public class DichVuNap {
    private final DichVuThe dvThe;
    private final LenhNapRepository lenhRepo;

    public DichVuNap(DichVuThe dvThe, LenhNapRepository lenhRepo) {
        this.dvThe = dvThe;
        this.lenhRepo = lenhRepo;
    }

    /** Tao lenh moi; cac lenh TAO cu hon cua cung the chuyen HUY. Tra ma lenh. */
    @Transactional
    public long taoLenh(String maThe, Long soTien, String hinhThuc) {
        The t = dvThe.layTheDeSua(maThe);
        if (soTien == null) throw LoiNghiepVu.saiDuLieu("Thiếu soTien");
        if (soTien <= 0) throw LoiNghiepVu.saiDuLieu("Số tiền nạp phải lớn hơn 0");
        HinhThucNap ht = docHinhThuc(hinhThuc);
        if (soTien > DichVuThe.SO_DU_TOI_DA - t.getSoDu())
            throw LoiNghiepVu.saiDuLieu("Số dư sau khi nạp sẽ vượt mức tối đa 50.000.000 đ (số dư hiện tại "
                + t.getSoDu() + " đ)");

        for (LenhNap cu : lenhRepo.findByMaTheAndTrangThai(maThe, TrangThaiLenh.TAO)) cu.setTrangThai(TrangThaiLenh.HUY);

        LenhNap l = new LenhNap();
        l.setMaThe(maThe);
        l.setSoTien(soTien);
        l.setHinhThuc(ht);
        l.setTrangThai(TrangThaiLenh.TAO);
        l.setTaoLuc(LocalDateTime.now());
        return lenhRepo.save(l).getMaLenh();
    }

    /** Huy lenh dang TAO (khach doi y truoc khi cam the). */
    @Transactional
    public void huy(long maLenh) {
        LenhNap l = lenhRepo.findById(maLenh).orElseThrow(() -> LoiNghiepVu.khongCo("Không có lệnh nạp " + maLenh));
        if (l.getTrangThai() != TrangThaiLenh.TAO)
            throw LoiNghiepVu.xungDot("Lệnh nạp " + maLenh + " đang ở trạng thái " + l.getTrangThai() + ", không hủy được");
        l.setTrangThai(TrangThaiLenh.HUY);
    }

    private static HinhThucNap docHinhThuc(String s) {
        if (s == null) throw LoiNghiepVu.saiDuLieu("Thiếu hinhThuc (TIEN_MAT hoặc QR)");
        try {
            return HinhThucNap.valueOf(s.trim());
        } catch (IllegalArgumentException e) {
            throw LoiNghiepVu.saiDuLieu("hinhThuc phải là TIEN_MAT hoặc QR");
        }
    }
}
