package thesac.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import thesac.server.du_lieu.PhienSac;
import thesac.server.du_lieu.TrangThaiThe;

/** 8b tram + bang gia, 8c danh sach den, 8d bien nhan ky so (xem DoiSoatNapTest), 8e thong ke, 9 nhat ky. */
class QuanTriTest extends HoTroPhien {
    private static final AtomicInteger SO = new AtomicInteger(500);
    private static final AtomicInteger SO_TK = new AtomicInteger();
    @Autowired JdbcTemplate jdbc;

    @AfterEach
    void boToken() { token = null; }

    private String dangNhap(String vaiTro) throws Exception {
        token = null;
        String ten = "qt" + vaiTro.toLowerCase() + SO_TK.incrementAndGet();
        goiPost("/api/nguoi-dung", Map.of("tenDangNhap", ten, "hoTen", "Người " + ten,
            "matKhau", "matkhau-123", "vaiTro", vaiTro), 200);
        token = "";
        return goiPost("/api/dang-nhap", Map.of("tenDangNhap", ten, "matKhau", "matkhau-123"), 200).get("token").asText();
    }

    private JsonNode timNhatKy(String maThe, String loai) throws Exception {
        return goiGet("/api/nhat-ky?maThe=" + maThe + "&loai=" + loai, 200).get("nhatKy");
    }

    // ---------- 8c danh sach den ----------

    @Test
    void khoaTheChanNapVaSac() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        goiPost("/api/the/" + ma + "/khoa", Map.of("lyDo", " "), 400);
        goiPost("/api/the/" + ma + "/khoa", Map.of("lyDo", "Nghi gian lan"), 200);
        assertEquals(TrangThaiThe.KHOA, theRepo.findById(ma).orElseThrow().getTrangThai());
        goiPost("/api/the/" + ma + "/khoa", Map.of("lyDo", "lan 2"), 409);

        JsonNode loi = goiPost("/api/lenh-nap", Map.of("maThe", ma, "soTien", 100_000, "hinhThuc", "TIEN_MAT"), 409);
        assertTrue(loi.get("loi").asText().contains("danh sách đen"), loi.toString());
        goiPost("/api/phien", Map.of("maThe", ma, "maTram", 1), 409);
        assertEquals("KHOA", goiGet("/api/the/" + ma, 200).get("trangThai").asText());

        JsonNode den = goiGet("/api/danh-sach-den", 200).get("the");
        boolean co = false;
        for (JsonNode t : den) if (t.get("maThe").asText().equals(ma)) {
            co = true;
            assertEquals("Nghi gian lan", t.get("lyDo").asText());
        }
        assertTrue(co);
        assertEquals(1, timNhatKy(ma, "KHOA_THE").size());
    }

    @Test
    void chiAdminKhoaVaMoTheDanhSachDen() throws Exception {
        String ma = taoThe();
        token = dangNhap("NHAN_VIEN");
        goiPost("/api/the/" + ma + "/khoa", Map.of("lyDo", "x"), 403);
        goiGet("/api/danh-sach-den", 403);
        token = null;
        goiPost("/api/the/" + ma + "/khoa", Map.of("lyDo", "The bi danh cap"), 200);
        token = dangNhap("NHAN_VIEN");
        goiPost("/api/the/" + ma + "/mo-khoa", null, 403);          // quay khong mo duoc the danh sach den
        token = null;
        goiPost("/api/the/" + ma + "/mo-khoa", null, 200);
        assertEquals(TrangThaiThe.HOAT_DONG, theRepo.findById(ma).orElseThrow().getTrangThai());
        goiPost("/api/the/" + ma + "/mo-khoa", null, 409);
        assertEquals(1, timNhatKy(ma, "MO_THE").size());
    }

    // ---------- 8b tram + bang gia ----------

    @Test
    void themSuaTramVaTamNgung() throws Exception {
        int m = SO.incrementAndGet();
        Map<String, Object> tram = Map.of("maTram", m, "ten", "Trạm thử " + m, "loaiCong", "ccs2", "congSuatToiDaW", 22000);
        goiPost("/api/tram", tram, 200);
        goiPost("/api/tram", tram, 409);
        goiPost("/api/tram", Map.of("maTram", m + 1000, "ten", "", "loaiCong", "CCS2", "congSuatToiDaW", 22000), 400);
        goiPost("/api/tram", Map.of("maTram", m + 1000, "ten", "A", "loaiCong", "CCS2", "congSuatToiDaW", 10), 400);
        assertEquals("CCS2", goiGet("/api/tram/" + m, 200).get("loaiCong").asText());

        String ma = taoTheCoSoDu(500_000, 0, 0);
        goiPost("/api/tram/" + m, Map.of("ten", "Trạm thử", "loaiCong", "CCS2", "congSuatToiDaW", 30000,
            "hoatDong", false), 200);
        JsonNode loi = taoPhienLoi(ma, m);
        assertTrue(loi.get("loi").asText().contains("tạm ngừng"), loi.toString());
        goiPost("/api/tram/" + m, Map.of("ten", "Trạm thử", "loaiCong", "CCS2", "congSuatToiDaW", 30000,
            "hoatDong", true), 200);
        taoPhien(ma, m);

        boolean co = false;
        for (JsonNode t : goiGet("/api/tram", 200).get("tram")) if (t.get("maTram").asInt() == m) {
            co = true;
            assertEquals(30000, t.get("congSuatToiDaW").asInt());
        }
        assertTrue(co);
        assertTrue(goiGet("/api/nhat-ky?loai=TRAM", 200).get("nhatKy").size() >= 3);
    }

    private JsonNode taoPhienLoi(String ma, int tram) throws Exception {
        return goiPost("/api/phien", Map.of("maThe", ma, "maTram", tram), 409);
    }

    @Test
    void tramVaNhanVienKhongSuaDuocTramGia() throws Exception {
        token = dangNhap("TRAM");
        goiGet("/api/tram/1", 200);
        goiPost("/api/tram/1", Map.of("ten", "x", "loaiCong", "CCS2", "congSuatToiDaW", 22000), 403);
        goiPost("/api/bang-gia", Map.of("loaiCong", "CCS2", "giaKwh", 1), 403);
        token = dangNhap("NHAN_VIEN");
        goiPost("/api/tram", Map.of("maTram", 9999, "ten", "x", "loaiCong", "CCS2", "congSuatToiDaW", 22000), 403);
        goiGet("/api/thong-ke", 403);
        goiGet("/api/nhat-ky", 403);
    }

    @Test
    void giaMoiApDungChoPhienMoi() throws Exception {
        int m = SO.incrementAndGet();
        String cong = "TST" + m;
        goiPost("/api/tram", Map.of("maTram", m, "ten", "Trạm giá " + m, "loaiCong", cong, "congSuatToiDaW", 22000), 200);
        goiPost("/api/bang-gia", Map.of("loaiCong", cong, "giaKwh", 4000, "hieuLucTu", "2026-01-01T00:00"), 200);
        goiPost("/api/bang-gia", Map.of("loaiCong", cong, "giaKwh", 10), 400);
        goiPost("/api/bang-gia", Map.of("loaiCong", cong, "giaKwh", 4000, "hieuLucTu", "hom-nay"), 400);
        // gia tuong lai chua ap dung
        goiPost("/api/bang-gia", Map.of("loaiCong", cong, "giaKwh", 9000, "hieuLucTu", "2099-01-01T00:00"), 200);

        String ma = taoTheCoSoDu(500_000, 0, 0);
        assertEquals(4000, taoPhien(ma, m).get("giaKwh").asLong());

        int dangApDung = 0;
        for (JsonNode g : goiGet("/api/bang-gia", 200).get("gia"))
            if (g.get("loaiCong").asText().equals(cong) && g.get("dangApDung").asBoolean()) {
                dangApDung++;
                assertEquals(4000, g.get("giaKwh").asLong());
            }
        assertEquals(1, dangApDung);
        assertTrue(goiGet("/api/nhat-ky?loai=BANG_GIA", 200).get("nhatKy").size() >= 2);
    }

    // ---------- 8e thong ke + 9 nhat ky (nap, sac, nang hang) ----------

    @Test
    void thongKeVaNhatKyNapSacNangHang() throws Exception {
        JsonNode truoc = goiGet("/api/thong-ke", 200);
        String ma = taoTheCoSoDu(500_000, 1_995_000, 0);
        long p = phienChoBienNhan(ma, 3_500);
        PhienSac ph = phienRepo.findById(p).orElseThrow();
        long tien = ph.getSoTien();
        JsonNode kq = guiBienNhan(BienNhanMau.sac(ma, 1, p, 1, tien, 3_500, 500_000 - tien, 1_995_000 + tien), 200);
        assertEquals("HOP_LE", kq.get("ketQua").asText());
        assertEquals(1, theRepo.findById(ma).orElseThrow().getHang());

        JsonNode sau = goiGet("/api/thong-ke", 200);
        assertEquals(truoc.get("soPhien").asLong() + 1, sau.get("soPhien").asLong());
        assertEquals(truoc.get("doanhThu").asLong() + tien, sau.get("doanhThu").asLong());
        assertEquals(truoc.get("sanLuongWh").asLong() + 3_500, sau.get("sanLuongWh").asLong());
        assertTrue(sau.get("theoNgay").size() >= 1);
        assertTrue(sau.get("theoTram").size() >= 2);
        goiGet("/api/thong-ke?tu=2026-12-31&den=2026-01-01", 400);
        goiGet("/api/thong-ke?tu=abc", 400);

        assertEquals(1, timNhatKy(ma, "SAC").size());
        JsonNode nh = timNhatKy(ma, "NANG_HANG");
        assertEquals(1, nh.size());
        assertTrue(nh.get(0).get("noiDung").asText().contains("Standard → Silver"));
        assertEquals("admin", nh.get(0).get("nguoi").asText());
        assertEquals(1, timNhatKy(ma, "PHAT_HANH").size());
    }

    @Test
    void bienNhanGiaGhiCanhBao() throws Exception {
        String ma = taoThe();
        long lenh = goiPost("/api/lenh-nap", Map.of("maThe", ma, "soTien", 100_000, "hinhThuc", "QR"), 200)
            .get("maLenh").asLong();
        byte[] gia = BienNhanMau.nap(ma, 1, lenh, 100_000, 100_000, 0);
        goiPost("/api/bien-nhan", Map.of("hex", BienNhanMau.hexTho(BienNhanMau.khongKy(gia))), 200);
        assertEquals(1, timNhatKy(ma, "CANH_BAO").size());
        assertEquals(1, timNhatKy(ma, "TAO_LENH_NAP").size());
        assertEquals(0, timNhatKy(ma, "NAP").size());
        goiPost("/api/bien-nhan", Map.of("hex", BienNhanMau.hex(gia)), 200);
        assertEquals(1, timNhatKy(ma, "NAP").size());
    }

    @Test
    void suaThangTrongCsdlThiKiemPhatHien() throws Exception {
        String ma = taoThe();
        assertTrue(goiGet("/api/nhat-ky/kiem", 200).get("hopLe").asBoolean());
        long id = Long.parseLong(timNhatKy(ma, "PHAT_HANH").get(0).get("id").asText());
        String cu = jdbc.queryForObject("SELECT noi_dung FROM nhat_ky WHERE id = ?", String.class, id);
        jdbc.update("UPDATE nhat_ky SET noi_dung = ? WHERE id = ?", cu + " (sửa lén)", id);
        try {
            JsonNode k = goiGet("/api/nhat-ky/kiem", 200);
            assertFalse(k.get("hopLe").asBoolean());
            assertEquals(String.valueOf(id), k.get("dongSai").asText());
        } finally {
            jdbc.update("UPDATE nhat_ky SET noi_dung = ? WHERE id = ?", cu, id);
        }
        assertTrue(goiGet("/api/nhat-ky/kiem", 200).get("hopLe").asBoolean());
    }

    @Test
    void khongCoApiSuaXoaNhatKy() throws Exception {
        goiPost("/api/nhat-ky", Map.of("loai", "NAP", "noiDung", "gia"), 405);
    }
}
