package thesac.server.dich_vu;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thesac.server.LoiNghiepVu;
import thesac.server.du_lieu.BienNhan;
import thesac.server.du_lieu.BienNhanRepository;
import thesac.server.du_lieu.KetQuaDoiSoat;
import thesac.server.du_lieu.TrangThaiThe;
import thesac.server.du_lieu.LenhNap;
import thesac.server.du_lieu.LenhNapRepository;
import thesac.server.du_lieu.PhienSac;
import thesac.server.du_lieu.PhienSacRepository;
import thesac.server.du_lieu.The;
import thesac.server.du_lieu.TrangThaiLenh;
import thesac.server.du_lieu.TrangThaiPhien;

/**
 * Nhan bien nhan the gui len va doi soat (TK buoc 1 muc 8.5), trong mot transaction:
 * 1. tach 50 byte; 2. trung (ma the, counter): dung byte → DA_NHAN, khac → CAN_XEM khong tinh;
 * 3. luu, kiem lenh/phien; 4. counter moi hon thi cap nhat so du, tong chi, hang; 5. lenh DA_NAP / phien KET_THUC.
 * 1b (sau hop 16/12). Kiem chu ky cua THE (SHA256withRSA tren 50 byte) bang khoa cong khai luu luc dang ky the.
 *     Thieu hoac sai chu ky: KHONG ghi nhan (khong luu, khong doi so du), tra CAN_XEM va ghi nhat ky CANH_BAO.
 */
@Service
public class DoiSoat {
    static final int DAI_BIEN_NHAN = 50;
    static final int PHIEN_BAN = 2;   // 2: ma the 12 chu so
    static final int DAI_CHU_KY = 128;
    static final int LOAI_NAP = 1;
    static final int LOAI_SAC = 2;
    private static final int DAI_GHI_CHU = 255;
    private static final String[] TEN_HANG = { "Standard", "Silver", "Gold" };

    /** Cac truong cua bien nhan 50 byte (data-model.md muc 2), so khong dau. */
    record DuLieuBienNhan(int phienBan, int loai, String maThe, long counter, long maThamChieu, long maTram,
                          long soTien, long wh, long soDuSau, long tongChiSau, long thoiDiem) {}

    private final DichVuThe dvThe;
    private final BienNhanRepository bienNhanRepo;
    private final LenhNapRepository lenhRepo;
    private final PhienSacRepository phienRepo;
    private final DichVuNhatKy nhatKy;

    public DoiSoat(DichVuThe dvThe, BienNhanRepository bienNhanRepo, LenhNapRepository lenhRepo,
                   PhienSacRepository phienRepo, DichVuNhatKy nhatKy) {
        this.nhatKy = nhatKy;
        this.phienRepo = phienRepo;
        this.dvThe = dvThe;
        this.bienNhanRepo = bienNhanRepo;
        this.lenhRepo = lenhRepo;
    }

    /** Tra ketQua (HOP_LE / DA_NHAN / CAN_XEM), ghiChu, soDuServer. */
    @Transactional
    public Map<String, Object> nhan(String hex) {
        // 1. Tach
        byte[] du = docHex(hex);
        byte[] goc = Arrays.copyOf(du, DAI_BIEN_NHAN);
        DuLieuBienNhan b = tach(goc);
        if (b.phienBan() != PHIEN_BAN) throw LoiNghiepVu.saiDuLieu("Phiên bản biên nhận phải là " + PHIEN_BAN);
        if (b.loai() != LOAI_NAP && b.loai() != LOAI_SAC) throw LoiNghiepVu.saiDuLieu("Loại biên nhận lạ: " + b.loai());
        if (b.counter() == 0) throw LoiNghiepVu.saiDuLieu("Counter trên biên nhận phải lớn hơn 0");
        if (b.maTram() > Integer.MAX_VALUE) throw LoiNghiepVu.saiDuLieu("Mã trạm trên biên nhận không hợp lệ");
        The the = dvThe.layTheDeSua(b.maThe());

        // 1b. Chu ky cua the: bien nhan gia / bi sua thi khong ghi nhan
        byte[] ck = chuKy(du);
        if (ck == null || !DichVuXacThucThe.kiemChuKy(the.getKhoaCongKhai(), goc, ck)) {
            String ly = ck == null ? "Biên nhận không có chữ ký của thẻ" : "Chữ ký biên nhận sai (biên nhận giả hoặc bị sửa)";
            nhatKy.ghi(DichVuNhatKy.CANH_BAO, b.maThe(), ly + ", counter " + b.counter() + ", số tiền " + b.soTien()
                + ": không ghi nhận");
            return traLoi(KetQuaDoiSoat.CAN_XEM, ly + ": không ghi nhận", the);
        }

        // 2. Trung (ma the, counter)
        Optional<BienNhan> daCo = bienNhanRepo.findByMaTheAndCounter(b.maThe(), b.counter());
        if (daCo.isPresent()) {
            BienNhan cu = daCo.get();
            if (Arrays.equals(cu.getDuLieuGoc(), goc))
                return traLoi(KetQuaDoiSoat.DA_NHAN, "Biên nhận counter " + b.counter() + " đã nhận trước đó", the);
            String ghi = "Có biên nhận khác cùng counter " + b.counter() + " gửi tới lúc " + LocalDateTime.now()
                + " (không tính): " + HexFormat.of().withUpperCase().formatHex(goc);
            cu.setGhiChu(cat(cu.getGhiChu() == null ? ghi : cu.getGhiChu() + "; " + ghi));
            cu.setKetQua(KetQuaDoiSoat.CAN_XEM);
            return traLoi(KetQuaDoiSoat.CAN_XEM,
                "Counter " + b.counter() + " đã có biên nhận khác nội dung, không tính biên nhận này", the);
        }

        // 3. Kiem lenh nap / phien sac (5. chuyen trang thai lam luon o day)
        List<String> loi = new ArrayList<>();
        if (b.loai() == LOAI_NAP) kiemNap(b, loi);
        else kiemSac(b, loi);
        boolean canXem = !loi.isEmpty();
        List<String> ghiChu = new ArrayList<>(loi);

        // 4. Counter. The cu da cap lai / thu hoi: luu de doi chieu nhung KHONG doi so du (so du da chuyen di).
        boolean daChuyen = the.getTrangThai() == TrangThaiThe.DA_CAP_LAI || the.getTrangThai() == TrangThaiThe.THU_HOI;
        if (daChuyen) {
            canXem = true;
            ghiChu.add("Đến sau khi thẻ đã " + (the.getTrangThai() == TrangThaiThe.THU_HOI ? "thu hồi" : "cấp lại sang "
                + the.getCapLaiSang()) + ": không đổi số dư");
        } else if (b.counter() > the.getCounterCuoi()) {
            long tu = the.getCounterCuoi() + 1;
            long den = b.counter() - 1;
            if (den >= tu) ghiChu.add(tu == den ? "Thiếu counter " + tu : "Thiếu counter " + tu + "–" + den);
            the.setSoDu(b.soDuSau());
            the.setTongChi(b.tongChiSau());
            the.setCounterCuoi(b.counter());
            int hangCu = the.getHang();
            the.setHang(Math.max(the.getHang(), DichVuThe.hangTheoTongChi(b.tongChiSau())));
            if (the.getHang() > hangCu)
                nhatKy.ghi(DichVuNhatKy.NANG_HANG, b.maThe(), "Nâng hạng " + TEN_HANG[hangCu] + " → "
                    + TEN_HANG[the.getHang()] + " (tổng chi " + b.tongChiSau() + " đ)");
        } else {
            ghiChu.add("Đến muộn (counter " + b.counter() + " nhỏ hơn " + the.getCounterCuoi()
                + " đã nhận), không ghi đè số dư");
        }

        KetQuaDoiSoat kq = canXem ? KetQuaDoiSoat.CAN_XEM : KetQuaDoiSoat.HOP_LE;
        String ghi = ghiChu.isEmpty() ? null : cat(String.join("; ", ghiChu));
        BienNhan d = new BienNhan();
        d.setMaThe(b.maThe());
        d.setCounter(b.counter());
        d.setLoai(b.loai());
        d.setMaThamChieu(b.maThamChieu());
        d.setMaTram((int) b.maTram());
        d.setSoTien(b.soTien());
        d.setWh(b.wh());
        d.setSoDuSau(b.soDuSau());
        d.setTongChiSau(b.tongChiSau());
        d.setThoiDiem(b.thoiDiem());
        d.setDuLieuGoc(goc);
        d.setChuKy(chuKy(du));
        d.setKetQua(kq);
        d.setGhiChu(ghi);
        d.setNhanLuc(LocalDateTime.now());
        bienNhanRepo.save(d);
        nhatKy.ghi(b.loai() == LOAI_NAP ? DichVuNhatKy.NAP : DichVuNhatKy.SAC, b.maThe(),
            (b.loai() == LOAI_NAP ? "Nạp " + b.soTien() + " đ (lệnh #" : "Sạc " + b.wh() + " Wh, trừ " + b.soTien()
                + " đ (phiên #") + b.maThamChieu() + "), số dư sau " + b.soDuSau() + " đ, counter " + b.counter()
                + ", chữ ký thẻ hợp lệ" + (canXem ? ", CẦN XEM: " + ghi : ""));
        return traLoi(kq, ghi, the);
    }

    /** Bien nhan nap: lenh ton tai, dung the, dung so tien; lenh HUY → van tinh nhung CAN_XEM. */
    private void kiemNap(DuLieuBienNhan b, List<String> loi) {
        if (b.maTram() != 0 || b.wh() != 0) loi.add("Biên nhận nạp phải có mã trạm 0 và Wh 0");
        Optional<LenhNap> tim = lenhRepo.findById(b.maThamChieu());
        if (tim.isEmpty() || !tim.get().getMaThe().equals(b.maThe())) {
            loi.add("Không có lệnh nạp " + b.maThamChieu() + " của thẻ " + b.maThe());
            return;
        }
        LenhNap l = tim.get();
        if (l.getSoTien() != b.soTien())
            loi.add("Số tiền nạp " + b.soTien() + " khác lệnh (" + l.getSoTien() + ")");
        switch (l.getTrangThai()) {
            case HUY -> loi.add("Lệnh nạp " + l.getMaLenh() + " đến sau khi đã hủy: thẻ đã được cộng tiền, "
                + "nhân viên cần thu tiền hoặc xử lý");
            case DA_NAP -> loi.add("Lệnh nạp " + l.getMaLenh() + " đã có biên nhận khác trước đó");
            default -> { }
        }
        l.setTrangThai(TrangThaiLenh.DA_NAP);
    }

    /**
     * Bien nhan sac: phien ton tai, dung the, dung tram, so tien bang so server da tinh o /ket-thuc.
     * Phien HUY → van tinh nhung CAN_XEM "den sau khi da huy". Phien chuyen KET_THUC.
     */
    private void kiemSac(DuLieuBienNhan b, List<String> loi) {
        Optional<PhienSac> tim = phienRepo.findById(b.maThamChieu());
        if (tim.isEmpty() || !tim.get().getMaThe().equals(b.maThe())) {
            loi.add("Không có phiên sạc " + b.maThamChieu() + " của thẻ " + b.maThe());
            return;
        }
        PhienSac p = tim.get();
        if (p.getMaTram() != b.maTram())
            loi.add("Mã trạm " + b.maTram() + " khác trạm của phiên (" + p.getMaTram() + ")");
        switch (p.getTrangThai()) {
            case HUY -> loi.add("Phiên " + p.getMaPhien() + " đến sau khi đã hủy");
            case KET_THUC -> loi.add("Phiên " + p.getMaPhien() + " đã có biên nhận khác trước đó");
            case TAO, DANG_SAC -> loi.add("Server chưa tính số tiền cuối của phiên " + p.getMaPhien());
            case CHO_BIEN_NHAN -> {
                if (p.getSoTien() == null || p.getSoTien() != b.soTien())
                    loi.add("Số tiền trừ " + b.soTien() + " khác số server tính (" + p.getSoTien() + ")");
            }
        }
        p.setTrangThai(TrangThaiPhien.KET_THUC);
        if (p.getKetThucLuc() == null) p.setKetThucLuc(LocalDateTime.now());
    }

    /** Hex 50 hoac 178 byte (bo khoang trang). */
    static byte[] docHex(String hex) {
        if (hex == null || hex.isBlank()) throw LoiNghiepVu.saiDuLieu("Thiếu hex biên nhận");
        String s = hex.replaceAll("\\s", "");
        byte[] du;
        try {
            du = HexFormat.of().parseHex(s);
        } catch (IllegalArgumentException e) {
            throw LoiNghiepVu.saiDuLieu("Biên nhận không phải chuỗi hex hợp lệ");
        }
        if (du.length != DAI_BIEN_NHAN && du.length != DAI_BIEN_NHAN + DAI_CHU_KY)
            throw LoiNghiepVu.saiDuLieu("Biên nhận phải dài " + DAI_BIEN_NHAN + " hoặc " + (DAI_BIEN_NHAN + DAI_CHU_KY) + " byte (nhận " + du.length + " byte)");
        return du;
    }

    /** Tach 50 byte, big-endian khong dau (ma the 12 byte ASCII). */
    static DuLieuBienNhan tach(byte[] b) {
        ByteBuffer r = ByteBuffer.wrap(b);
        int phienBan = r.get() & 0xFF;
        int loai = r.get() & 0xFF;
        byte[] ma = new byte[12];
        r.get(ma);
        String maThe = new String(ma, StandardCharsets.US_ASCII);
        long counter = Integer.toUnsignedLong(r.getInt());
        long thamChieu = r.getLong();
        long maTram = Integer.toUnsignedLong(r.getInt());
        long soTien = Integer.toUnsignedLong(r.getInt());
        long wh = Integer.toUnsignedLong(r.getInt());
        long soDuSau = Integer.toUnsignedLong(r.getInt());
        long tongChiSau = Integer.toUnsignedLong(r.getInt());
        long thoiDiem = Integer.toUnsignedLong(r.getInt());
        return new DuLieuBienNhan(phienBan, loai, maThe, counter, thamChieu, maTram, soTien, wh, soDuSau,
            tongChiSau, thoiDiem);
    }

    /** 128 byte chu ky; toan 0 hoac khong gui -> null (bi tu choi o buoc 1b). */
    private static byte[] chuKy(byte[] du) {
        if (du.length == DAI_BIEN_NHAN) return null;
        byte[] ck = Arrays.copyOfRange(du, DAI_BIEN_NHAN, DAI_BIEN_NHAN + DAI_CHU_KY);
        for (byte x : ck) if (x != 0) return ck;
        return null;
    }

    private static String cat(String s) {
        return s.length() <= DAI_GHI_CHU ? s : s.substring(0, DAI_GHI_CHU);
    }

    private static Map<String, Object> traLoi(KetQuaDoiSoat kq, String ghiChu, The the) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ketQua", kq.name());
        m.put("ghiChu", ghiChu);
        m.put("soDuServer", the.getSoDu());
        return m;
    }
}
