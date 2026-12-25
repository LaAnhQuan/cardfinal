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
 * PIN chi di qua day xuong the, khong ghi log, khong luu.
 */
final class DichVuThe {
    static final String[] TEN_TRANG_THAI = {"CHUA_PHAT_HANH", "CHO_DOI_PIN", "HOAT_DONG", "KHOA"};
    /** PIN mac dinh the tu dat khi phat hanh (hop 16/12: khong sinh ngau nhien, khong co PUK). */
    static final String PIN_MAC_DINH = "111111";
    private static final String THE_KHONG_DUNG = "Thẻ chưa phát hành hoặc đã bị khóa";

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
        byte[] r = gui(0x01, null, DAI_STATUS, "");
        int tt = r[0] & 0xFF;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("trangThai", tt);
        m.put("tenTrangThai", tt < TEN_TRANG_THAI.length ? TEN_TRANG_THAI[tt] : "?");
        m.put("lanPin", (int) r[1]);
        m.put("maThe", tt == 0 ? null : new String(r, 4, DAI_MA_THE, StandardCharsets.US_ASCII));
        // Moc 3 buoc 1
        m.put("hang", (int) r[3]);
        m.put("coPhien", r[16] != 0);
        m.put("counter", BienNhan.so4(r, 17));
        m.put("maLenhCuoi", Long.toUnsignedString(BienNhan.so8(r, 21)));
        return m;
    }

    /**
     * Phat hanh the: gui ma the + khoa server; the tu dat PIN mac dinh 111111 va bat doi o lan dung dau.
     * Bridge khong sinh PIN, the khong co PUK.
     */
    synchronized Map<String, Object> phatHanh(String maThe) { return phatHanh(maThe, null); }

    /**
     * Dot 2: modulusServerHex = khoa cong khai THAT cua server (web lay tu server GET /api/khoa-server).
     * The dung no ma ban du phong K de admin khoi phuc khi quen PIN. null: dung khoa tam cua bridge
     * (the phat hanh nhu vay KHONG khoi phuc duoc).
     */
    synchronized Map<String, Object> phatHanh(String maThe, String modulusServerHex) {
        if (!laMaThe(maThe))
            throw new LoiThe(400, "Mã thẻ phải gồm 12 chữ số (tỉnh 3 | năm 2 | số thứ tự 6 | số kiểm tra), do server cấp");
        byte[] mod = modulusServer;
        if (modulusServerHex != null && !modulusServerHex.isBlank()) {
            try {
                mod = Hex.tu(modulusServerHex.trim());
            } catch (IllegalArgumentException e) {
                mod = new byte[0];
            }
            if (mod.length != 128 || (mod[0] & 0x80) == 0)
                throw new LoiThe(400, "Khóa server phải là modulus RSA-1024 (128 byte hex)");
        }
        byte[] d = new byte[DAI_MA_THE + 128];
        chep(maThe, d, 0);
        System.arraycopy(mod, 0, d, DAI_MA_THE, 128);
        gui(0x02, d, -1, "Thẻ này đã được phát hành rồi");
        // Moc 2: ghi nho khoa cong khai cua the de xac thuc the ve sau
        soKhoa.luu(maThe, gui(0x03, null, 0x80, "Thẻ chưa phát hành"));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maThe", maThe);
        m.put("pinMacDinh", PIN_MAC_DINH);
        m.put("coKhoiPhuc", mod != modulusServer); // phat hanh bang khoa server that -> khoi phuc duoc
        return m;
    }

    // ---------- Dot 2: admin khoi phuc khi quen PIN ----------

    /** Lay nonce | ban du phong K tu the (khong can PIN) de gui len server. */
    synchronized Map<String, Object> layDuLieuKhoiPhuc() {
        byte[] tt = gui(0x01, null, DAI_STATUS, "");
        if (tt[0] == 0) throw new LoiThe(409, "Thẻ chưa phát hành", "6985", null);
        byte[] d = gui(0x50, null, 0x90, "Thẻ chưa phát hành");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maThe", new String(tt, 4, DAI_MA_THE, StandardCharsets.US_ASCII));
        m.put("duLieuThe", Hex.sang(d));
        return m;
    }

    /**
     * Nap K do server tra ve: khoaMoi (K ma bang khoa cong khai cua the) va chuKy server, moi cai 128 byte hex.
     * The kiem chu ky, boc lai K bang PIN 111111, mo khoa PIN, chuyen sang CHO_DOI_PIN.
     */
    synchronized void napKhoaKhoiPhuc(String khoaMoiHex, String chuKyHex) {
        byte[] khoaMoi = hex128(khoaMoiHex, "khoaMoi");
        byte[] chuKy = hex128(chuKyHex, "chuKy");
        String lamLai = "Thẻ chưa sẵn sàng khôi phục (đã rút thẻ?): lấy lại dữ liệu khôi phục rồi làm lại";
        gui(0x51, 0x0100, khoaMoi, -1, lamLai);
        try {
            gui(0x51, 0x0200, chuKy, -1, lamLai);
        } catch (LoiThe e) {
            if ("6982".equals(e.sw))
                throw new LoiThe(409, "Thẻ từ chối: chữ ký server không hợp lệ hoặc không phải cho thẻ này. "
                    + "Lấy lại dữ liệu khôi phục rồi làm lại", "6982", null);
            throw e;
        }
    }

    /** 7b thu hoi: the cap nonce 16 byte (dung mot lan). Tra maThe + nonce hex de web xin chu ky server. */
    synchronized Map<String, Object> layNonceThuHoi() {
        byte[] tt = gui(0x01, null, DAI_STATUS, "");
        if (tt[0] == 0) throw new LoiThe(409, "Thẻ trắng, không có gì để thu hồi", "6985", null);
        byte[] n = gui(0x52, null, 16, "Thẻ trắng, không có gì để thu hồi");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maThe", new String(tt, 4, DAI_MA_THE, StandardCharsets.US_ASCII));
        m.put("nonce", Hex.sang(n));
        return m;
    }

    /** 7b thu hoi: gui chu ky server "EVX1" | ma the | nonce. The kiem roi tu xoa sach ve the trang. */
    synchronized void thuHoi(String chuKyHex) {
        byte[] ck = hex128(chuKyHex, "chuKy");
        try {
            gui(0x53, ck, -1, "Thẻ chưa sẵn sàng thu hồi (đã rút thẻ?): lấy nonce mới rồi làm lại");
        } catch (LoiThe e) {
            if ("6982".equals(e.sw))
                throw new LoiThe(409, "Thẻ từ chối: chữ ký thu hồi của server không hợp lệ. Lấy nonce mới rồi làm lại",
                    "6982", null);
            throw e;
        }
    }

    private static byte[] hex128(String s, String ten) {
        byte[] b;
        try {
            b = Hex.tu(s == null ? "" : s.trim());
        } catch (IllegalArgumentException e) {
            b = new byte[0];
        }
        if (b.length != 128) throw new LoiThe(400, ten + " phải là 128 byte dạng hex");
        return b;
    }

    synchronized void xacThucPin(String pin) {
        kiemSo(pin, 6, "PIN");
        gui(0x10, ascii(pin), -1, THE_KHONG_DUNG);
    }

    synchronized void doiPin(String pinCu, String pinMoi) {
        kiemSo(pinCu, 6, "PIN cũ");
        kiemSo(pinMoi, 6, "PIN mới");
        if (pinCu.equals(pinMoi)) throw new LoiThe(400, "PIN mới phải khác PIN cũ");
        if (pinMoi.equals(PIN_MAC_DINH)) throw new LoiThe(400, "PIN mới không được là PIN mặc định 111111");
        gui(0x11, ascii(pinCu + pinMoi), -1, THE_KHONG_DUNG);
    }

    synchronized Map<String, Object> docHoSo() {
        return HoSo.tuByte(gui(0x20, null, 0x80,
            "Chưa đọc được hồ sơ: thẻ chưa phát hành hoặc khách chưa đổi PIN tạm"));
    }

    synchronized void ghiHoSo(Map<String, String> hoSo) {
        gui(0x21, HoSo.sangByte(hoSo), -1, THE_KHONG_DUNG);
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
            gui(0x22, 0, null, -1, THE_KHONG_DUNG);
            return;
        }
        for (int vt = 0; vt < a.length; vt += GOI_ANH)
            gui(0x22, vt, Arrays.copyOfRange(a, vt, Math.min(a.length, vt + GOI_ANH)), -1, THE_KHONG_DUNG);
    }

    /** Doc anh dai dien, tra ve base64 ("" neu chua co). */
    synchronized String docAnh() {
        ByteArrayOutputStream ra = new ByteArrayOutputStream();
        for (int vt = 0; vt <= DAI_ANH; vt += GOI_ANH) {
            byte[] goi = gui(0x23, vt, null, GOI_ANH,
                "Chưa đọc được ảnh: thẻ chưa phát hành hoặc khách chưa đổi PIN tạm");
            ra.write(goi, 0, goi.length);
            if (goi.length < GOI_ANH) break;
        }
        return Base64.getEncoder().encodeToString(ra.toByteArray());
    }

    synchronized Map<String, Object> khoaCongKhai() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("modulus", Hex.sang(gui(0x03, null, 0x80, "Thẻ chưa phát hành")));
        m.put("soMu", "010001");
        return m;
    }

    /**
     * Xac thuc the (moc 2, CU): bridge tu sinh R va tu kiem bang khoa giu trong RAM. Chi de chay khi khong
     * co server; luong chinh tu hop 16/12 la kyThachThuc (server sinh va kiem). Khong can PIN.
     */
    synchronized Map<String, Object> xacThucThe() {
        byte[] tt = gui(0x01, null, DAI_STATUS, "");
        if (tt[0] == 0) throw new LoiThe(409, "Thẻ chưa phát hành, không xác thực được", "6985", null);
        String maThe = new String(tt, 4, DAI_MA_THE, StandardCharsets.US_ASCII);
        byte[] r = new byte[16];
        ngauNhien.nextBytes(r);
        byte[] chuKy = gui(0x04, r, 0x80, "Thẻ chưa phát hành, không xác thực được");

        Map<String, Object> m = new LinkedHashMap<>();
        byte[] mod = soKhoa.lay(maThe);
        m.put("thatThe", mod != null && kiemChuKy(mod, thongDiepXacThuc(maThe, r), chuKy));
        m.put("maThe", maThe);
        if (mod == null) m.put("lyDo", "Thẻ chưa đăng ký với hệ thống");
        else if (!(Boolean) m.get("thatThe")) m.put("lyDo", "Chữ ký sai — thẻ giả");
        return m;
    }

    /**
     * Hop 16/12: the ky challenge R do SERVER sinh (bridge chi chuyen R xuong the va tra chu ky len,
     * khong tu kiem). Server kiem bang khoa cong khai trong MySQL. Khong can PIN.
     */
    synchronized Map<String, Object> kyThachThuc(String thachThucHex) {
        byte[] r;
        try {
            r = Hex.tu(thachThucHex == null ? "" : thachThucHex.trim());
        } catch (IllegalArgumentException e) {
            r = new byte[0];
        }
        if (r.length != 16) throw new LoiThe(400, "thachThuc phải là 16 byte dạng hex", null, null);
        byte[] tt = gui(0x01, null, DAI_STATUS, "");
        if (tt[0] == 0) throw new LoiThe(409, "Thẻ chưa phát hành, không xác thực được", "6985", null);
        byte[] chuKy = gui(0x04, r, 0x80, "Thẻ chưa phát hành, không xác thực được");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maThe", new String(tt, 4, DAI_MA_THE, StandardCharsets.US_ASCII));
        m.put("chuKy", Hex.sang(chuKy));
        return m;
    }

    /** Thong diep the ky khi xac thuc: "EVA1" | ma the 12 | R 16. */
    static byte[] thongDiepXacThuc(String maThe, byte[] r) {
        byte[] m = new byte[4 + DAI_MA_THE + 16];
        chep("EVA1", m, 0);
        chep(maThe, m, 4);
        System.arraycopy(r, 0, m, 4 + DAI_MA_THE, 16);
        return m;
    }

    static final int DAI_MA_THE = 12;
    static final int DAI_STATUS = 29;

    /** Ma the: 12 chu so, chu so cuoi la so kiem tra Luhn (giong the kiem luc ISSUE). */
    static boolean laMaThe(String s) {
        if (s == null || s.length() != 12) return false;
        int tong = 0;
        for (int i = 0; i < 12; i++) {
            char ch = s.charAt(11 - i);
            if (ch < '0' || ch > '9') return false;
            int c = ch - '0';
            if (i % 2 == 1) { c *= 2; if (c > 9) c -= 9; }
            tong += c;
        }
        return tong % 10 == 0;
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
        byte[] r = gui(0x30, null, 9, SAI_TRANG_THAI_VI);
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
        byte[] r = guiVi(0x32, d, BienNhan.DAI_TRA, Map.of(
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
        byte[] r = guiVi(0x41, d, BienNhan.DAI_TRA, Map.of(
            0x6A80, new LoiThe(400, "Mã phiên không khớp", "6A80", null)));
        return Map.of("bienNhan", BienNhan.tach(r));
    }

    /** GET_SESSION: khong can PIN. */
    synchronized Map<String, Object> phien() {
        byte[] r = gui(0x42, null, 17, "Thẻ chưa phát hành");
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
        byte[] r = gui(0x43, null, BienNhan.DAI_TRA, "Thẻ chưa phát hành");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("bienNhan", BienNhan.tach(r));
        return m;
    }

    /** Gui lenh vi/phien; doi SW rieng cua lenh nay thanh cau bao dung ngu canh. */
    private byte[] guiVi(int ins, byte[] data, int le, Map<Integer, LoiThe> rieng) {
        try {
            return gui(ins, data, le, SAI_TRANG_THAI_VI);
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

    String moTa() { return the.moTa(); }

    // Dau doc gia lap nhieu the
    synchronized java.util.List<Map<String, Object>> danhSachTheGia() { return the.danhSachThe(); }

    synchronized void camTheGia(int so) { the.camThe(so); }

    synchronized void rutTheRa() { the.rutRa(); }

    /** Gui APDU tho (de go loi/demo). Tra ve hex phan hoi gom SW. */
    synchronized String guiTho(String hex) {
        byte[] c = Hex.tu(hex);
        if (c.length < 4) throw new LoiThe(400, "APDU phải có ít nhất 4 byte");
        return Hex.sang(the.truyen(c));
    }

    // ---------- noi bo ----------

    /** Gui lenh CLA 80, P1 P2 = 00. le < 0: khong co Le. Tra ve du lieu (bo SW). */
    private byte[] gui(int ins, byte[] data, int le, String khiSaiTrangThai) {
        return gui(ins, 0, data, le, khiSaiTrangThai);
    }

    /** Gui lenh CLA 80 voi P1P2 (16 bit). */
    private byte[] gui(int ins, int p1p2, byte[] data, int le, String khiSaiTrangThai) {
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
        if (sw != 0x9000) throw LoiThe.tuSw(sw, khiSaiTrangThai);
        byte[] kq = new byte[r.length - 2];
        System.arraycopy(r, 0, kq, 0, kq.length);
        return kq;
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
