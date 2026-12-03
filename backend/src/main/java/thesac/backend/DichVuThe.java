package thesac.backend;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cac thao tac tren the, dung APDU cua TheSacApplet (CLA 80).
 * PIN/PUK chi di qua day xuong the, khong ghi log, khong luu.
 */
final class DichVuThe {
    static final String[] TEN_TRANG_THAI = {"CHUA_PHAT_HANH", "CHO_DOI_PIN", "HOAT_DONG", "KHOA", "KHOA_HAN"};
    private static final String THE_KHONG_DUNG = "Thẻ chưa phát hành hoặc đã bị khóa hẳn";

    private final KetNoiThe the;
    private final byte[] modulusServer;
    private final SecureRandom ngauNhien = new SecureRandom();

    DichVuThe(KetNoiThe the, byte[] modulusServer) {
        if (modulusServer.length != 128) throw new IllegalArgumentException("Modulus server phai 128 byte");
        this.the = the;
        this.modulusServer = modulusServer.clone();
    }

    synchronized Map<String, Object> trangThai() {
        byte[] r = gui(0x01, null, 0x19, "", false);
        int tt = r[0] & 0xFF;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("trangThai", tt);
        m.put("tenTrangThai", tt < TEN_TRANG_THAI.length ? TEN_TRANG_THAI[tt] : "?");
        m.put("lanPin", (int) r[1]);
        m.put("lanPuk", (int) r[2]);
        m.put("maThe", tt == 0 ? null : new String(r, 4, 8, StandardCharsets.US_ASCII));
        return m;
    }

    /** Phat hanh the: sinh PIN tam 6 so va PUK 12 so, chi tra ve MOT lan de in cho khach. */
    synchronized Map<String, Object> phatHanh(String maThe) {
        if (maThe == null || !maThe.matches("EV\\d{6}"))
            throw new LoiThe(400, "Mã thẻ phải có dạng EV + 6 chữ số, ví dụ EV000001");
        String pin = soNgauNhien(6);
        String puk = soNgauNhien(12);
        byte[] d = new byte[154];
        chep(maThe, d, 0);
        System.arraycopy(modulusServer, 0, d, 8, 128);
        chep(pin, d, 136);
        chep(puk, d, 142);
        gui(0x02, d, -1, "Thẻ này đã được phát hành rồi", false);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maThe", maThe);
        m.put("pinTam", pin);
        m.put("puk", puk);
        return m;
    }

    synchronized void xacThucPin(String pin) {
        kiemSo(pin, 6, "PIN");
        gui(0x10, ascii(pin), -1, THE_KHONG_DUNG, false);
    }

    synchronized void doiPin(String pinCu, String pinMoi) {
        kiemSo(pinCu, 6, "PIN cũ");
        kiemSo(pinMoi, 6, "PIN mới");
        if (pinCu.equals(pinMoi)) throw new LoiThe(400, "PIN mới phải khác PIN cũ");
        gui(0x11, ascii(pinCu + pinMoi), -1, THE_KHONG_DUNG, false);
    }

    synchronized void moKhoaPin(String puk, String pinMoi) {
        kiemSo(puk, 12, "PUK");
        kiemSo(pinMoi, 6, "PIN mới");
        gui(0x12, ascii(puk + pinMoi), -1, THE_KHONG_DUNG, true);
    }

    synchronized Map<String, Object> docHoSo() {
        return HoSo.tuByte(gui(0x20, null, 0x80,
            "Chưa đọc được hồ sơ: thẻ chưa phát hành hoặc khách chưa đổi PIN tạm", false));
    }

    synchronized void ghiHoSo(Map<String, String> hoSo) {
        gui(0x21, HoSo.sangByte(hoSo), -1, THE_KHONG_DUNG, false);
    }

    static final int DAI_ANH = 8192;
    private static final int GOI_ANH = 240;

    /** Ghi anh dai dien (base64 JPEG, toi da 8192 byte). Chuoi rong = xoa anh. */
    synchronized void ghiAnh(String base64) {
        byte[] a;
        try {
            a = Base64.getDecoder().decode(base64 == null ? "" : base64.trim());
        } catch (IllegalArgumentException e) {
            throw new LoiThe(400, "Ảnh không đúng định dạng base64");
        }
        if (a.length > DAI_ANH)
            throw new LoiThe(400, "Ảnh quá lớn (" + a.length + " byte), tối đa " + DAI_ANH + " byte");
        if (a.length > 0 && (a.length < 2 || (a[0] & 0xFF) != 0xFF || (a[1] & 0xFF) != 0xD8))
            throw new LoiThe(400, "Ảnh phải là JPEG");
        if (a.length == 0) {
            gui(0x22, 0, null, -1, THE_KHONG_DUNG, false);
            return;
        }
        for (int vt = 0; vt < a.length; vt += GOI_ANH)
            gui(0x22, vt, Arrays.copyOfRange(a, vt, Math.min(a.length, vt + GOI_ANH)), -1, THE_KHONG_DUNG, false);
    }

    /** Doc anh dai dien, tra ve base64 ("" neu chua co). */
    synchronized String docAnh() {
        ByteArrayOutputStream ra = new ByteArrayOutputStream();
        for (int vt = 0; vt <= DAI_ANH; vt += GOI_ANH) {
            byte[] goi = gui(0x23, vt, null, GOI_ANH,
                "Chưa đọc được ảnh: thẻ chưa phát hành hoặc khách chưa đổi PIN tạm", false);
            ra.write(goi, 0, goi.length);
            if (goi.length < GOI_ANH) break;
        }
        return Base64.getEncoder().encodeToString(ra.toByteArray());
    }

    synchronized Map<String, Object> khoaCongKhai() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("modulus", Hex.sang(gui(0x03, null, 0x80, "Thẻ chưa phát hành", false)));
        m.put("soMu", "010001");
        return m;
    }

    synchronized void rutThe() { the.rutThe(); }

    synchronized void theMoi() { the.theMoi(); }

    /** Gui APDU tho (de go loi/demo). Tra ve hex phan hoi gom SW. */
    synchronized String guiTho(String hex) {
        byte[] c = Hex.tu(hex);
        if (c.length < 4) throw new LoiThe(400, "APDU phải có ít nhất 4 byte");
        return Hex.sang(the.truyen(c));
    }

    // ---------- noi bo ----------

    /** Gui lenh CLA 80, P1 P2 = 00. le < 0: khong co Le. Tra ve du lieu (bo SW). */
    private byte[] gui(int ins, byte[] data, int le, String khiSaiTrangThai, boolean laPuk) {
        return gui(ins, 0, data, le, khiSaiTrangThai, laPuk);
    }

    /** Gui lenh CLA 80 voi P1P2 (16 bit). */
    private byte[] gui(int ins, int p1p2, byte[] data, int le, String khiSaiTrangThai, boolean laPuk) {
        int n = data == null ? 0 : data.length;
        byte[] c = new byte[4 + (n > 0 ? 1 + n : 0) + (le >= 0 ? 1 : 0)];
        c[0] = (byte) 0x80;
        c[1] = (byte) ins;
        c[2] = (byte) (p1p2 >> 8);
        c[3] = (byte) p1p2;
        int i = 4;
        if (n > 0) {
            c[i++] = (byte) n;
            System.arraycopy(data, 0, c, i, n);
            i += n;
        }
        if (le >= 0) c[i] = (byte) le;
        byte[] r = the.truyen(c);
        if (r.length < 2) throw new LoiThe(500, "Thẻ trả phản hồi rỗng");
        int sw = (r[r.length - 2] & 0xFF) << 8 | (r[r.length - 1] & 0xFF);
        if (sw != 0x9000) throw LoiThe.tuSw(sw, khiSaiTrangThai, laPuk);
        byte[] kq = new byte[r.length - 2];
        System.arraycopy(r, 0, kq, 0, kq.length);
        return kq;
    }

    private String soNgauNhien(int n) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < n; i++) s.append(ngauNhien.nextInt(10));
        return s.toString();
    }

    private static void kiemSo(String s, int n, String ten) {
        if (s == null || !s.matches("\\d{" + n + "}"))
            throw new LoiThe(400, ten + " phải gồm đúng " + n + " chữ số");
    }

    private static byte[] ascii(String s) { return s.getBytes(StandardCharsets.US_ASCII); }

    private static void chep(String s, byte[] d, int vt) {
        byte[] b = ascii(s);
        System.arraycopy(b, 0, d, vt, b.length);
    }
}
