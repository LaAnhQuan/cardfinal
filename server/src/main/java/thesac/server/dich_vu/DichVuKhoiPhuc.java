package thesac.server.dich_vu;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.RSAPublicKeySpec;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.crypto.Cipher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thesac.server.LoiNghiepVu;
import thesac.server.bao_mat.KhoaServer;
import thesac.server.du_lieu.The;
import thesac.server.du_lieu.YeuCauKhoiPhuc;
import thesac.server.du_lieu.YeuCauKhoiPhucRepository;

/**
 * Khoi phuc the khi chu the quen PIN (hop 16/12 muc 8): admin lay lai master key K, giu nguyen du lieu tren the.
 *
 * Luc phat hanh, the ma K bang khoa cong khai server thanh "ban du phong" va cat TREN THE.
 * 1. Nhan vien tao yeu cau (da kiem giay to).   2. Admin KHAC nguoi tao duyet.
 * 3. Nhan vien cam the: the dua nonce | ban du phong -> server mo bang khoa rieng lay K,
 *    ma K bang khoa cong khai cua the (lay trong MySQL), ky "EVR1" | ma the | nonce | K da ma.
 * 4. The kiem chu ky server, giai K, boc lai bang PIN 111111, bat doi PIN.  5. Nhan vien bao hoan tat.
 * Server khong bao gio nhan PIN; K khong di tren mang o dang ro.
 */
@Service
public class DichVuKhoiPhuc {
    static final String CHO_DUYET = "CHO_DUYET";
    static final String DA_DUYET = "DA_DUYET";
    static final String TU_CHOI = "TU_CHOI";
    static final String DA_XONG = "DA_XONG";
    private static final Set<String> DANG_MO = Set.of(CHO_DUYET, DA_DUYET);
    private static final Set<String> TRANG_THAI = Set.of(CHO_DUYET, DA_DUYET, TU_CHOI, DA_XONG);

    private final YeuCauKhoiPhucRepository repo;
    private final DichVuThe dvThe;
    private final KhoaServer khoaServer;
    private final DichVuNhatKy nhatKy;

    public DichVuKhoiPhuc(YeuCauKhoiPhucRepository repo, DichVuThe dvThe, KhoaServer khoaServer,
                          DichVuNhatKy nhatKy) {
        this.nhatKy = nhatKy;
        this.repo = repo;
        this.dvThe = dvThe;
        this.khoaServer = khoaServer;
    }

    /** Khoa cong khai server cho buoc phat hanh the. */
    public Map<String, Object> khoaCongKhai() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("modulus", hex(khoaServer.modulus()));
        m.put("soMu", "010001");
        return m;
    }

    @Transactional
    public Map<String, Object> tao(String maThe, String lyDo, String nguoiTao) {
        DichVuThe.kiemMaThe(maThe);
        dvThe.layThe(maThe);
        String ld = lyDo == null ? "" : lyDo.trim();
        if (ld.isEmpty() || ld.length() > 200) throw LoiNghiepVu.saiDuLieu("Lý do phải có, tối đa 200 ký tự");
        if (repo.existsByMaTheAndTrangThaiIn(maThe, DANG_MO))
            throw LoiNghiepVu.xungDot("Thẻ " + maThe + " đã có yêu cầu khôi phục đang chờ");
        YeuCauKhoiPhuc y = new YeuCauKhoiPhuc();
        y.setMaThe(maThe);
        y.setLyDo(ld);
        y.setTrangThai(CHO_DUYET);
        y.setNguoiTao(nguoiTao);
        y.setTaoLuc(LocalDateTime.now());
        repo.save(y);
        nhatKy.ghi(DichVuNhatKy.KHOI_PHUC, maThe, "Tạo yêu cầu khôi phục #" + y.getId() + ": " + ld);
        return sangMap(y);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> danhSach(String trangThai) {
        List<YeuCauKhoiPhuc> ds;
        if (trangThai == null || trangThai.isBlank()) ds = repo.findTop100ByOrderByIdDesc();
        else {
            if (!TRANG_THAI.contains(trangThai)) throw LoiNghiepVu.saiDuLieu("Trạng thái không hợp lệ: " + trangThai);
            ds = repo.findTop100ByTrangThaiOrderByIdDesc(trangThai);
        }
        return ds.stream().map(DichVuKhoiPhuc::sangMap).toList();
    }

    /** Admin duyet. Nguoi duyet phai KHAC nguoi tao (hai nguoi, mot nguoi khong tu lam duoc). */
    @Transactional
    public Map<String, Object> duyet(long id, boolean dongY, String ghiChu, String admin) {
        YeuCauKhoiPhuc y = layDeSua(id);
        if (!CHO_DUYET.equals(y.getTrangThai())) throw LoiNghiepVu.xungDot("Yêu cầu không ở trạng thái chờ duyệt");
        if (admin.equals(y.getNguoiTao()))
            throw LoiNghiepVu.xungDot("Người duyệt phải khác người tạo yêu cầu");
        y.setTrangThai(dongY ? DA_DUYET : TU_CHOI);
        y.setNguoiDuyet(admin);
        y.setDuyetLuc(LocalDateTime.now());
        if (ghiChu != null && !ghiChu.isBlank()) y.setGhiChuDuyet(ghiChu.trim().substring(0, Math.min(200, ghiChu.trim().length())));
        nhatKy.ghi(DichVuNhatKy.KHOI_PHUC, y.getMaThe(), (dongY ? "Duyệt" : "Từ chối") + " yêu cầu khôi phục #" + id
            + (y.getGhiChuDuyet() == null ? "" : ": " + y.getGhiChuDuyet()));
        return sangMap(y);
    }

    /**
     * Thuc hien voi the dang cam tai quay. Vao: nonce 16 | ban du phong 128 (hex, the tra ve).
     * Ra: khoaMoi (K ma bang khoa cong khai cua the) va chuKy server. Lam lai duoc neu buoc the loi
     * (moi lan the sinh nonce moi), cho toi khi bao hoan tat.
     */
    @Transactional
    public Map<String, Object> thucHien(long id, String duLieuTheHex, String nguoi) {
        byte[] vao = docHex(duLieuTheHex, 144, "duLieuThe phải là 144 byte hex (nonce 16 | bản dự phòng 128)");
        YeuCauKhoiPhuc y = layDeSua(id);
        if (!DA_DUYET.equals(y.getTrangThai())) throw LoiNghiepVu.xungDot("Yêu cầu chưa được admin duyệt");
        The the = dvThe.layThe(y.getMaThe());
        byte[] nonce = Arrays.copyOf(vao, 16);
        byte[] duPhong = Arrays.copyOfRange(vao, 16, 144);
        try {
            Cipher c = Cipher.getInstance("RSA/ECB/PKCS1Padding");
            c.init(Cipher.DECRYPT_MODE, khoaServer.khoaRieng());
            byte[] k;
            try {
                k = c.doFinal(duPhong);
            } catch (GeneralSecurityException e) {
                k = null;
            }
            if (k == null || k.length != 16)
                throw LoiNghiepVu.xungDot("Không mở được bản dự phòng: thẻ phát hành trước khi có khôi phục, "
                    + "hoặc bằng khóa server khác. Phải cấp thẻ mới");
            PublicKey khoaThe = KeyFactory.getInstance("RSA").generatePublic(
                new RSAPublicKeySpec(new BigInteger(1, the.getKhoaCongKhai()), BigInteger.valueOf(65537)));
            c.init(Cipher.ENCRYPT_MODE, khoaThe);
            byte[] khoaMoi = c.doFinal(k);
            Arrays.fill(k, (byte) 0);

            Signature s = Signature.getInstance("SHA256withRSA");
            s.initSign(khoaServer.khoaRieng());
            s.update("EVR1".getBytes(StandardCharsets.US_ASCII));
            s.update(y.getMaThe().getBytes(StandardCharsets.US_ASCII));
            s.update(nonce);
            s.update(khoaMoi);

            y.setNguoiThucHien(nguoi);
            y.setThucHienLuc(LocalDateTime.now());
            y.setSoLanThucHien(y.getSoLanThucHien() + 1);
            nhatKy.ghi(DichVuNhatKy.KHOI_PHUC, y.getMaThe(), "Server mở bản dự phòng cho yêu cầu #" + id
                + " (lần " + y.getSoLanThucHien() + ")");
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("maThe", y.getMaThe());
            m.put("khoaMoi", hex(khoaMoi));
            m.put("chuKy", hex(s.sign()));
            return m;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Lỗi mật mã khi khôi phục", e);
        }
    }

    /** Nhan vien bao the da khoi phuc xong (the tra 9000). Dong yeu cau. */
    @Transactional
    public Map<String, Object> hoanTat(long id) {
        YeuCauKhoiPhuc y = layDeSua(id);
        if (!DA_DUYET.equals(y.getTrangThai()) || y.getSoLanThucHien() == 0)
            throw LoiNghiepVu.xungDot("Yêu cầu chưa thực hiện với thẻ");
        y.setTrangThai(DA_XONG);
        y.setXongLuc(LocalDateTime.now());
        nhatKy.ghi(DichVuNhatKy.KHOI_PHUC, y.getMaThe(), "Hoàn tất khôi phục #" + id + ": PIN về mặc định, chờ khách đổi");
        return sangMap(y);
    }

    private YeuCauKhoiPhuc layDeSua(long id) {
        return repo.timDeSua(id).orElseThrow(() -> LoiNghiepVu.khongCo("Không có yêu cầu khôi phục " + id));
    }

    static Map<String, Object> sangMap(YeuCauKhoiPhuc y) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", String.valueOf(y.getId()));
        m.put("maThe", y.getMaThe());
        m.put("lyDo", y.getLyDo());
        m.put("trangThai", y.getTrangThai());
        m.put("nguoiTao", y.getNguoiTao());
        m.put("taoLuc", String.valueOf(y.getTaoLuc()));
        m.put("nguoiDuyet", y.getNguoiDuyet());
        m.put("duyetLuc", y.getDuyetLuc() == null ? null : y.getDuyetLuc().toString());
        m.put("ghiChuDuyet", y.getGhiChuDuyet());
        m.put("nguoiThucHien", y.getNguoiThucHien());
        m.put("soLanThucHien", y.getSoLanThucHien());
        m.put("xongLuc", y.getXongLuc() == null ? null : y.getXongLuc().toString());
        return m;
    }

    private static String hex(byte[] b) { return HexFormat.of().withUpperCase().formatHex(b); }

    private static byte[] docHex(String s, int dai, String loi) {
        try {
            byte[] b = HexFormat.of().parseHex(s == null ? "" : s.trim());
            if (b.length == dai) return b;
        } catch (IllegalArgumentException e) {
            // roi xuong
        }
        throw LoiNghiepVu.saiDuLieu(loi);
    }
}
