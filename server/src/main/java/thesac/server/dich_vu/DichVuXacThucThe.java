package thesac.server.dich_vu;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.RSAPublicKeySpec;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thesac.server.LoiNghiepVu;
import thesac.server.du_lieu.The;
import thesac.server.du_lieu.ThachThuc;
import thesac.server.du_lieu.ThachThucRepository;

/**
 * Xac thuc THE bang challenge-response (hop 16/12, muc 1):
 * 1. Server sinh R (16 byte ngau nhien), luu kem han dung.
 * 2. Bridge chuyen R xuong the; the ky M = "EVA1" | ma the 12 | R bang khoa rieng (SHA256withRSA).
 * 3. Server kiem chu ky bang the.khoa_cong_khai (luu trong MySQL luc dang ky the). R chi dung mot lan.
 * Server la noi sinh va cham challenge, nen sua phan mem o may tram cung khong qua mat duoc.
 */
@Service
public class DichVuXacThucThe {
    /** Challenge het han sau 60 giay. */
    static final int HAN_GIAY = 60;
    private static final BigInteger SO_MU = BigInteger.valueOf(65537);

    private final DichVuThe dvThe;
    private final ThachThucRepository repo;
    private final SecureRandom ngauNhien = new SecureRandom();

    public DichVuXacThucThe(DichVuThe dvThe, ThachThucRepository repo) {
        this.dvThe = dvThe;
        this.repo = repo;
    }

    /** Tao challenge cho the (the phai co tren server). Tra maThachThuc va R (hex). */
    @Transactional
    public Map<String, Object> taoThachThuc(String maThe) {
        DichVuThe.kiemMaThe(maThe);
        dvThe.layThe(maThe); // 404 neu the chua dang ky
        byte[] r = new byte[16];
        ngauNhien.nextBytes(r);
        ThachThuc t = new ThachThuc();
        t.setMaThe(maThe);
        t.setGiaTri(r);
        LocalDateTime bayGio = LocalDateTime.now();
        t.setTaoLuc(bayGio);
        t.setHetHan(bayGio.plusSeconds(HAN_GIAY));
        repo.save(t);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maThachThuc", String.valueOf(t.getId()));
        m.put("thachThuc", HexFormat.of().withUpperCase().formatHex(r));
        m.put("hanGiay", HAN_GIAY);
        return m;
    }

    /**
     * Kiem chu ky cua the cho challenge. Moi challenge chi kiem MOT lan (dung/sai deu danh dau da dung).
     * Tra thatThe, maThe, trangThai the (HOAT_DONG / BAO_MAT), lyDo khi sai.
     */
    @Transactional
    public Map<String, Object> kiem(long maThachThuc, String chuKyHex) {
        byte[] chuKy = docHex(chuKyHex);
        ThachThuc t = repo.timDeSua(maThachThuc)
            .orElseThrow(() -> LoiNghiepVu.khongCo("Không có challenge " + maThachThuc));
        if (t.isDaDung()) throw LoiNghiepVu.xungDot("Challenge này đã dùng rồi, hãy xin challenge mới");
        t.setDaDung(true);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maThe", t.getMaThe());
        if (LocalDateTime.now().isAfter(t.getHetHan())) {
            t.setKetQua("HET_HAN");
            m.put("thatThe", false);
            m.put("lyDo", "Challenge đã hết hạn (" + HAN_GIAY + " giây), hãy thử lại");
            return m;
        }
        The the = dvThe.layThe(t.getMaThe());
        boolean dung = kiemChuKy(the.getKhoaCongKhai(), thongDiep(t.getMaThe(), t.getGiaTri()), chuKy);
        t.setKetQua(dung ? "THAT" : "SAI");
        m.put("thatThe", dung);
        m.put("trangThai", the.getTrangThai().name());
        if (!dung) m.put("lyDo", "Chữ ký sai: thẻ giả hoặc không phải thẻ " + t.getMaThe());
        return m;
    }

    /** Thong diep the ky: "EVA1" | ma the 12 | R 16 (32 byte). */
    static byte[] thongDiep(String maThe, byte[] r) {
        byte[] m = new byte[32];
        System.arraycopy("EVA1".getBytes(StandardCharsets.US_ASCII), 0, m, 0, 4);
        System.arraycopy(maThe.getBytes(StandardCharsets.US_ASCII), 0, m, 4, 12);
        System.arraycopy(r, 0, m, 16, 16);
        return m;
    }

    /** SHA256withRSA (PKCS#1 v1.5), khoa cong khai = modulus 128 byte, so mu 65537. */
    static boolean kiemChuKy(byte[] modulus, byte[] thongDiep, byte[] chuKy) {
        try {
            PublicKey k = KeyFactory.getInstance("RSA")
                .generatePublic(new RSAPublicKeySpec(new BigInteger(1, modulus), SO_MU));
            Signature s = Signature.getInstance("SHA256withRSA");
            s.initVerify(k);
            s.update(thongDiep);
            return s.verify(chuKy);
        } catch (GeneralSecurityException e) {
            return false;
        }
    }

    private static byte[] docHex(String s) {
        try {
            byte[] b = HexFormat.of().parseHex(s == null ? "" : s.trim());
            if (b.length == 128) return b;
        } catch (IllegalArgumentException e) {
            // roi xuong loi ben duoi
        }
        throw LoiNghiepVu.saiDuLieu("chuKy phải là 128 byte dạng hex");
    }
}
