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
    private final SoKhoaThe soKhoa;

    DichVuThe(KetNoiThe the, byte[] modulusServer) { this(the, modulusServer, new SoKhoaThe()); }

    DichVuThe(KetNoiThe the, byte[] modulusServer, SoKhoaThe soKhoa) {
        if (modulusServer.length != 128) throw new IllegalArgumentException("Modulus server phai 128 byte");
        this.the = the;
        this.modulusServer = modulusServer.clone();
        this.soKhoa = soKhoa;
    }

    SoKhoaThe soKhoa() { return soKhoa; }

    synchronized Map<String, Object> trangThai() {
        byte[] r = gui(0x01, null, 0x19, "", false);
        int tt = r[0] & 0xFF;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("trangThai", tt);
        m.put("tenTrangThai", tt < TEN_TRANG_THAI.length ? TEN_TRANG_THAI[tt] : "?");
        m.put("lanPin", (int) r[1]);
        m.put("lanPuk", (int) r[2]);
        m.put("maThe", tt == 0 ? null : new String(r, 4, 8, StandardCharsets.US_ASCII));
        // Moc 3 buoc 1
        m.put("hang", (int) r[3]);
        m.put("coPhien", r[12] != 0);
        m.put("counter", BienNhan.so4(r, 13));
        m.put("maLenhCuoi", Long.toUnsignedString(BienNhan.so8(r, 17)));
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
        // Moc 2: ghi nho khoa cong khai cua the de xac thuc the ve sau
        soKhoa.luu(maThe, gui(0x03, null, 0x80, "Thẻ chưa phát hành", false));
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

    /**
     * Xac thuc the (moc 2): gui so ngau nhien R, the ky "EVA1" | ma the | R bang khoa rieng,
     * backend kiem bang khoa cong khai da luu luc phat hanh. Khong can PIN.
     */
    synchronized Map<String, Object> xacThucThe() {
        byte[] tt = gui(0x01, null, 0x19, "", false);
        if (tt[0] == 0) throw new LoiThe(409, "Thẻ chưa phát hành, không xác thực được", "6985", null);
        String maThe = new String(tt, 4, 8, StandardCharsets.US_ASCII);
        byte[] r = new byte[16];
        ngauNhien.nextBytes(r);
        byte[] chuKy = gui(0x04, r, 0x80, "Thẻ chưa phát hành, không xác thực được", false);

        Map<String, Object> m = new LinkedHashMap<>();
        byte[] mod = soKhoa.lay(maThe);
        m.put("thatThe", mod != null && kiemChuKy(mod, thongDiepXacThuc(maThe, r), chuKy));
        m.put("maThe", maThe);
        if (mod == null) m.put("lyDo", "Thẻ chưa đăng ký với hệ thống");
        else if (!(Boolean) m.get("thatThe")) m.put("lyDo", "Chữ ký sai — thẻ giả");
        return m;
    }

    /** Thong diep the ky khi xac thuc: "EVA1" | ma the 8 | R 16. */
    static byte[] thongDiepXacThuc(String maThe, byte[] r) {
        byte[] m = new byte[28];
        chep("EVA1", m, 0);
        chep(maThe, m, 4);
        System.arraycopy(r, 0, m, 12, 16);
        return m;
    }

    /** Kiem chu ky SHA256withRSA (PKCS#1 v1.5), khoa cong khai = modulus 128 byte, so mu 65537. */
    static boolean kiemChuKy(byte[] modulus, byte[] thongDiep, byte[] chuKy) {
        try {
            java.security.PublicKey k = java.security.KeyFactory.getInstance("RSA").generatePublic(
                new java.security.spec.RSAPublicKeySpec(new java.math.BigInteger(1, modulus),
                    java.math.BigInteger.valueOf(65537)));
            java.security.Signature s = java.security.Signature.getInstance("SHA256withRSA");
            s.initVerify(k);
            s.update(thongDiep);
            return s.verify(chuKy);
        } catch (java.security.GeneralSecurityException e) {
            return false; // khoa hoac chu ky hong = khong xac thuc duoc
        }
    }

    /** So nguyen duong -> dung 128 byte khong dau. */
    static byte[] khongDau128(java.math.BigInteger n) {
        byte[] b = n.toByteArray();
        byte[] r = new byte[128];
        int bo = Math.max(0, b.length - 128);
        System.arraycopy(b, bo, r, 128 - (b.length - bo), b.length - bo);
        return r;
    }

    // ---------- Moc 3 buoc 1: vi va phien sac ----------

    static final long SO_DU_TOI_DA = 50_000_000L;
    private static final String SAI_TRANG_THAI_VI =
        "Thẻ không ở trạng thái cho phép, hoặc đang/không có phiên sạc";
    private static final String DA_THUC_HIEN = "Lệnh này đã thực hiện trước đó; xem biên nhận trên server";

    /** GET_BALANCE: so du, tong chi, hang. Can PIN. */
    synchronized Map<String, Object> vi() {
        byte[] r = gui(0x30, null, 9, SAI_TRANG_THAI_VI, false);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("soDu", BienNhan.so4(r, 0));
        m.put("tongChi", BienNhan.so4(r, 4));
        m.put("hang", (int) r[8]);
        return m;
    }

    /** TOPUP (buoc 1 chua chu ky). Bridge dien thoi diem. Tra bien nhan. */
    synchronized Map<String, Object> nap(long soTien, String maLenh) {
        kiemTien(soTien, 1);
        long ma = kiemMa(maLenh, "Mã lệnh nạp");
        byte[] d = new byte[16];
        BienNhan.ghi4(soTien, d, 0);
        BienNhan.ghi8(ma, d, 4);
        BienNhan.ghi4(bayGio(), d, 12);
        byte[] r = guiVi(0x32, d, 0xAE, Map.of(
            0x6A84, new LoiThe(400, "Số dư sau khi nạp vượt mức tối đa 50.000.000 đ", "6A84", null),
            0x6A80, new LoiThe(400, "Mã lệnh nạp cũ hoặc số tiền bằng 0", "6A80", null)));
        return Map.of("bienNhan", BienNhan.tach(r));
    }

    /** BEGIN_SESSION: ma phien (do server cap), ma tram. */
    synchronized void batDauPhien(String maPhien, long maTram) {
        long ma = kiemMa(maPhien, "Mã phiên");
        if (maTram < 1 || maTram > Integer.MAX_VALUE) throw new LoiThe(400, "Mã trạm không hợp lệ");
        byte[] d = new byte[16];
        BienNhan.ghi8(ma, d, 0);
        BienNhan.ghi4(maTram, d, 8);
        BienNhan.ghi4(bayGio(), d, 12);
        guiVi(0x40, d, -1, Map.of(
            0x6A84, new LoiThe(400, "Số dư bằng 0, không thể bắt đầu sạc", "6A84", null),
            0x6A80, new LoiThe(400, "Mã phiên không khớp", "6A80", null)));
    }

    /** END_SESSION: so tien server da tinh, Wh. The tru min(so tien, so du). Tra bien nhan. */
    synchronized Map<String, Object> ketThucPhien(String maPhien, long soTien, long wh) {
        long ma = kiemMa(maPhien, "Mã phiên");
        kiemTien(soTien, 0);
        if (wh < 0 || wh > 0xFFFFFFFFL) throw new LoiThe(400, "Số Wh không hợp lệ");
        byte[] d = new byte[20];
        BienNhan.ghi8(ma, d, 0);
        BienNhan.ghi4(soTien, d, 8);
        BienNhan.ghi4(wh, d, 12);
        BienNhan.ghi4(bayGio(), d, 16);
        byte[] r = guiVi(0x41, d, 0xAE, Map.of(
            0x6A80, new LoiThe(400, "Mã phiên không khớp", "6A80", null)));
        return Map.of("bienNhan", BienNhan.tach(r));
    }

    /** GET_SESSION: khong can PIN. */
    synchronized Map<String, Object> phien() {
        byte[] r = gui(0x42, null, 17, "Thẻ chưa phát hành", false);
        Map<String, Object> m = new LinkedHashMap<>();
        boolean co = r[0] != 0;
        m.put("coPhien", co);
        m.put("maPhien", co ? Long.toUnsignedString(BienNhan.so8(r, 1)) : null);
        m.put("maTram", co ? BienNhan.so4(r, 9) : null);
        m.put("thoiDiem", co ? BienNhan.so4(r, 13) : null);
        return m;
    }

    /** GET_LAST_RECEIPT: khong can PIN. null neu the chua co bien nhan. */
    synchronized Map<String, Object> bienNhanCuoi() {
        byte[] r = gui(0x43, null, 0xAE, "Thẻ chưa phát hành", false);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("bienNhan", BienNhan.tach(r));
        return m;
    }

    /** Gui lenh vi/phien; doi SW rieng cua lenh nay thanh cau bao dung ngu canh. */
    private byte[] guiVi(int ins, byte[] data, int le, Map<Integer, LoiThe> rieng) {
        try {
            return gui(ins, data, le, SAI_TRANG_THAI_VI, false);
        } catch (LoiThe e) {
            if (e.sw != null) {
                int sw = Integer.parseInt(e.sw, 16);
                if (rieng.containsKey(sw)) throw rieng.get(sw);
                if (sw == 0x6A88) throw new LoiThe(409, DA_THUC_HIEN, "6A88", null);
            }
            throw e;
        }
    }

    private static void kiemTien(long soTien, long nhoNhat) {
        if (soTien < nhoNhat || soTien > SO_DU_TOI_DA)
            throw new LoiThe(400, "Số tiền phải từ " + nhoNhat + " đến 50.000.000 đ");
    }

    /** Ma 8 byte: chuoi so thap phan, so nguyen duong <= 2^63-1. */
    private static long kiemMa(String s, String ten) {
        try {
            long v = Long.parseLong(s == null ? "" : s.trim());
            if (v > 0) return v;
        } catch (NumberFormatException e) { /* bao loi ben duoi */ }
        throw new LoiThe(400, ten + " phải là số nguyên dương");
    }

    private static long bayGio() { return System.currentTimeMillis() / 1000; }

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
