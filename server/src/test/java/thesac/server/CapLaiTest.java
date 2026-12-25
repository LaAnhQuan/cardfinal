package thesac.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.RSAPublicKeySpec;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import thesac.server.bao_mat.KhoaServer;
import thesac.server.du_lieu.The;
import thesac.server.du_lieu.TrangThaiThe;

/** 7b: cap lai the + chuyen so du; thu hoi the (server ky lenh xoa). */
class CapLaiTest extends HoTroPhien {
    private static final AtomicInteger SO = new AtomicInteger();
    @Autowired KhoaServer khoaServer;

    @AfterEach
    void boToken() { token = null; }

    private String dangNhap(String vaiTro) throws Exception {
        token = null;
        String ten = "cl" + vaiTro.toLowerCase() + SO.incrementAndGet();
        goiPost("/api/nguoi-dung", Map.of("tenDangNhap", ten, "hoTen", "Người " + ten,
            "matKhau", "matkhau-123", "vaiTro", vaiTro), 200);
        token = "";
        return goiPost("/api/dang-nhap", Map.of("tenDangNhap", ten, "matKhau", "matkhau-123"), 200).get("token").asText();
    }

    /** Nhan vien tao yeu cau, admin (nguoi khac) duyet. Tra id. */
    private String taoVaDuyet(String maCu) throws Exception {
        token = dangNhap("NHAN_VIEN");
        String id = goiPost("/api/cap-lai", Map.of("maTheCu", maCu, "lyDo", "Khách báo mất thẻ"), 200).get("id").asText();
        goiPost("/api/cap-lai/" + id + "/duyet", Map.of(), 403);       // nhan vien khong duyet duoc
        token = null;                                                   // admin
        JsonNode d = goiPost("/api/cap-lai/" + id + "/duyet", Map.of("ghiChu", "Đã kiểm CCCD"), 200);
        assertEquals("DA_DUYET", d.get("trangThai").asText());
        return id;
    }

    @Test
    void capLaiChuyenSoDuVaGiuHang() throws Exception {
        String cu = taoTheCoSoDu(300_000, 2_500_000, 1);
        String id = taoVaDuyet(cu);
        The tCu = theRepo.findById(cu).orElseThrow();
        assertEquals(TrangThaiThe.DA_CAP_LAI, tCu.getTrangThai());
        assertEquals(300_000, goiGet("/api/cap-lai?trangThai=DA_DUYET", 200).findValues("soDuChuyen").stream()
            .filter(v -> v.asLong() == 300_000).count() > 0 ? 300_000 : -1);
        goiPost("/api/lenh-nap", Map.of("maThe", cu, "soTien", 1000, "hinhThuc", "QR"), 409);   // the cu bi chan
        goiPost("/api/phien", Map.of("maThe", cu, "maTram", 1), 409);
        goiPost("/api/the/" + cu + "/mo-khoa", null, 409);

        assertEquals("Nguyễn Văn An", goiGet("/api/cap-lai/" + id + "/ho-so", 200).get("hoTen").asText());
        String moi = goiPost("/api/the/cap-ma", Map.of("maTinh", "001"), 200).get("maThe").asText();
        JsonNode tm = goiPost("/api/cap-lai/" + id + "/the-moi", Map.of("maThe", moi, "khoaCongKhai", khoaMau()), 200);
        assertEquals(300_000, tm.get("soTien").asLong());
        long lenh = Long.parseLong(tm.get("maLenh").asText());
        goiPost("/api/cap-lai/" + id + "/the-moi", Map.of("maThe", moi, "khoaCongKhai", khoaMau()), 409);
        assertEquals(0, theRepo.findById(cu).orElseThrow().getSoDu());
        The tMoi = theRepo.findById(moi).orElseThrow();
        assertEquals(1, tMoi.getHang(), "giu hang Silver");
        assertEquals(cu, tMoi.getCapLaiTu());
        assertEquals(tCu.getChuThe().getId(), tMoi.getChuThe().getId(), "cung chu the");

        goiPost("/api/cap-lai/" + id + "/hoan-tat", null, 409);        // the moi chua nhan tien
        JsonNode kq = guiBienNhan(BienNhanMau.nap(moi, 1, lenh, 300_000, 300_000, 0), 200);
        assertEquals("HOP_LE", kq.get("ketQua").asText());
        assertEquals("DA_XONG", goiPost("/api/cap-lai/" + id + "/hoan-tat", null, 200).get("trangThai").asText());
        assertEquals(300_000, theRepo.findById(moi).orElseThrow().getSoDu());

        // Bien nhan the cu den sau: luu CAN_XEM, khong doi so du
        JsonNode muon = guiBienNhan(BienNhanMau.sac(cu, 1, 999, 1, 5_000, 1_000, 295_000, 2_505_000), 200);
        assertEquals("CAN_XEM", muon.get("ketQua").asText());
        assertTrue(muon.get("ghiChu").asText().contains("cấp lại"), muon.toString());
        assertEquals(0, theRepo.findById(cu).orElseThrow().getSoDu());

        assertEquals(1, goiGet("/api/nhat-ky?maThe=" + moi + "&loai=PHAT_HANH", 200).get("nhatKy").size());
        assertTrue(goiGet("/api/nhat-ky?maThe=" + cu + "&loai=CAP_LAI", 200).get("nhatKy").size() >= 3);
    }

    @Test
    void soDu0KhongCoLenhChuyen() throws Exception {
        String cu = taoThe();
        String id = taoVaDuyet(cu);
        String moi = goiPost("/api/the/cap-ma", Map.of("maTinh", "079"), 200).get("maThe").asText();
        JsonNode tm = goiPost("/api/cap-lai/" + id + "/the-moi", Map.of("maThe", moi, "khoaCongKhai", khoaMau()), 200);
        assertTrue(tm.get("maLenh").isNull());
        assertEquals("DA_XONG", goiPost("/api/cap-lai/" + id + "/hoan-tat", null, 200).get("trangThai").asText());
    }

    @Test
    void quyTacDuyet() throws Exception {
        String cu = taoThe();
        // admin tu tao tu duyet -> 409
        String id = goiPost("/api/cap-lai", Map.of("maTheCu", cu, "lyDo", "Hỏng"), 200).get("id").asText();
        goiPost("/api/cap-lai", Map.of("maTheCu", cu, "lyDo", "Lần 2"), 409);   // da co yeu cau mo
        goiPost("/api/cap-lai/" + id + "/duyet", Map.of(), 409);
        goiPost("/api/cap-lai", Map.of("maTheCu", cu, "lyDo", " "), 400);
        // phien dang mo chan duyet
        String co = taoTheCoSoDu(500_000, 0, 0);
        taoPhienMa(co);
        token = dangNhap("NHAN_VIEN");
        String id2 = goiPost("/api/cap-lai", Map.of("maTheCu", co, "lyDo", "Mất"), 200).get("id").asText();
        token = null;
        JsonNode loi = goiPost("/api/cap-lai/" + id2 + "/duyet", Map.of(), 409);
        assertTrue(loi.get("loi").asText().contains("phiên sạc"));
        assertEquals("CHO_DUYET", goiGet("/api/cap-lai?trangThai=CHO_DUYET", 200).get("yeuCau").get(0).get("trangThai").asText());
        // CHUYEN_THE khong tao qua API nap thuong
        goiPost("/api/lenh-nap", Map.of("maThe", co, "soTien", 1000, "hinhThuc", "CHUYEN_THE"), 400);
    }

    // ---------- Thu hoi ----------

    private static boolean kiemChuKyServer(byte[] mod, String maThe, byte[] nonce, String ckHex) throws Exception {
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initVerify(KeyFactory.getInstance("RSA").generatePublic(
            new RSAPublicKeySpec(new BigInteger(1, mod), BigInteger.valueOf(65537))));
        s.update("EVX1".getBytes(StandardCharsets.US_ASCII));
        s.update(maThe.getBytes(StandardCharsets.US_ASCII));
        s.update(nonce);
        return s.verify(HexFormat.of().parseHex(ckHex));
    }

    @Test
    void thuHoiTheSoDu0ServerKyLenhXoa() throws Exception {
        String ma = taoThe();
        byte[] nonce = new byte[16];
        nonce[3] = 9;
        JsonNode kq = goiPost("/api/the/" + ma + "/thu-hoi", Map.of("nonce", HexFormat.of().formatHex(nonce)), 200);
        assertTrue(kiemChuKyServer(khoaServer.modulus(), ma, nonce, kq.get("chuKy").asText()));
        assertEquals(TrangThaiThe.THU_HOI, theRepo.findById(ma).orElseThrow().getTrangThai());
        goiPost("/api/lenh-nap", Map.of("maThe", ma, "soTien", 1000, "hinhThuc", "QR"), 409);
        goiPost("/api/the/" + ma + "/mo-khoa", null, 409);
        goiPost("/api/the/" + ma + "/thu-hoi", Map.of("nonce", HexFormat.of().formatHex(new byte[16])), 200); // ky lai
        assertEquals(2, goiGet("/api/nhat-ky?maThe=" + ma + "&loai=THU_HOI", 200).get("nhatKy").size());
    }

    @Test
    void thuHoiConTienPhaiHoanTien() throws Exception {
        String ma = taoTheCoSoDu(120_000, 0, 0);
        String n = "00".repeat(16);
        JsonNode loi = goiPost("/api/the/" + ma + "/thu-hoi", Map.of("nonce", n), 409);
        assertTrue(loi.get("loi").asText().contains("120000"));
        goiPost("/api/the/" + ma + "/thu-hoi", Map.of("nonce", n, "hoanTien", true), 200);
        assertEquals(0, theRepo.findById(ma).orElseThrow().getSoDu());
        assertEquals(1, goiGet("/api/nhat-ky?maThe=" + ma + "&loai=HOAN_TIEN", 200).get("nhatKy").size());
        goiPost("/api/the/" + ma + "/thu-hoi", Map.of("nonce", "12"), 400);
        token = dangNhap("NHAN_VIEN");
        goiPost("/api/the/" + ma + "/thu-hoi", Map.of("nonce", n), 403);
    }

    @Test
    void danhSachDenKhongGomTheCapLai() throws Exception {
        String cu = taoThe();
        taoVaDuyet(cu);
        for (JsonNode t : goiGet("/api/danh-sach-den", 200).get("the")) assertTrue(!t.get("maThe").asText().equals(cu));
        assertNull(theRepo.findById(cu).orElseThrow().getLyDoKhoa());
    }
}
