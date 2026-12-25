package thesac.server;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Dang nhap JWT va bang quyen ADMIN / NHAN_VIEN / TRAM (TK tong muc 10). */
class PhanQuyenTest extends HoTroTest {
    private static final AtomicInteger SO = new AtomicInteger();

    @AfterEach
    void boToken() { token = null; }

    /** Tao tai khoan (bang admin) roi dang nhap, tra token. */
    private String taoVaDangNhap(String vaiTro) throws Exception {
        token = null;
        String ten = vaiTro.toLowerCase() + SO.incrementAndGet();
        goiPost("/api/nguoi-dung", Map.of("tenDangNhap", ten, "hoTen", "Người " + ten,
            "matKhau", "matkhau-123", "vaiTro", vaiTro), 200);
        token = "";
        JsonNode kq = goiPost("/api/dang-nhap", Map.of("tenDangNhap", ten, "matKhau", "matkhau-123"), 200);
        assertEquals(vaiTro, kq.get("vaiTro").asText());
        return kq.get("token").asText();
    }

    @Test
    void khongTokenThi401() throws Exception {
        token = "";
        assertEquals("Chưa đăng nhập hoặc phiên đăng nhập đã hết hạn", goiGet("/api/tram/1", 401).get("loi").asText());
        goiPost("/api/lenh-nap", Map.of("maThe", "096990000018", "soTien", 1000, "hinhThuc", "TIEN_MAT"), 401);
    }

    @Test
    void tokenGiaHoacSuaThi401() throws Exception {
        String t = tokenAdmin();
        token = t.substring(0, t.length() - 2) + (t.endsWith("A") ? "BB" : "AA");
        goiGet("/api/tram/1", 401);
        token = "abc.def.ghi";
        goiGet("/api/tram/1", 401);
    }

    @Test
    void saiMatKhauThi401CungMotCau() throws Exception {
        token = "";
        String a = goiPost("/api/dang-nhap", Map.of("tenDangNhap", "admin", "matKhau", "sai-mat-khau"), 401)
            .get("loi").asText();
        String b = goiPost("/api/dang-nhap", Map.of("tenDangNhap", "khong-co-ai", "matKhau", "x"), 401)
            .get("loi").asText();
        assertEquals(a, b);
    }

    @Test
    void tramChiDungPhienSac() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        token = taoVaDangNhap("TRAM");
        goiGet("/api/tram/1", 200);
        goiGet("/api/the/" + ma, 200);
        assertTrue(goiPost("/api/phien", Map.of("maThe", ma, "maTram", 1), 200).has("maPhien"));
        goiPost("/api/lenh-nap", Map.of("maThe", ma, "soTien", 1000, "hinhThuc", "TIEN_MAT"), 403);
        goiPost("/api/the", Map.of("maThe", maTheMoi(), "khoaCongKhai", khoaMau(), "hoSo", hoSoMau()), 403);
        goiGet("/api/nguoi-dung", 403);
        goiGet("/api/bien-nhan", 403);
    }

    @Test
    void nhanVienQuayKhongSacKhongQuanTri() throws Exception {
        token = taoVaDangNhap("NHAN_VIEN");
        String ma = taoThe();
        assertTrue(goiPost("/api/lenh-nap", Map.of("maThe", ma, "soTien", 1000, "hinhThuc", "TIEN_MAT"), 200)
            .has("maLenh"));
        goiGet("/api/the", 200);
        goiPost("/api/phien", Map.of("maThe", ma, "maTram", 1), 403);
        goiGet("/api/nguoi-dung", 403);
        String loi = goiPost("/api/nguoi-dung", Map.of("tenDangNhap", "hack1", "hoTen", "x", "matKhau", "12345678",
            "vaiTro", "ADMIN"), 403).get("loi").asText();
        assertTrue(loi.contains("không có quyền"));
    }

    @Test
    void adminXemDanhSach() throws Exception {
        taoThe();
        assertTrue(goiGet("/api/nguoi-dung", 200).get("nguoiDung").size() >= 1);
        assertTrue(goiGet("/api/the", 200).get("the").size() >= 1);
        assertTrue(goiGet("/api/bien-nhan?ketQua=CAN_XEM", 200).get("bienNhan").isArray());
    }

    @Test
    void khoaTaiKhoanThiTokenCuHetDung() throws Exception {
        String t = taoVaDangNhap("TRAM");
        token = t;
        long id = goiGet("/api/toi", 200).get("id").asLong();
        token = null;
        goiPost("/api/nguoi-dung/" + id + "/khoa", null, 200);
        token = t;
        assertEquals("Tài khoản đã bị khóa", goiGet("/api/tram/1", 401).get("loi").asText());
        token = null;
        goiPost("/api/nguoi-dung/" + id + "/mo", null, 200);
        token = t;
        goiGet("/api/tram/1", 200);
    }

    @Test
    void kiemDauVaoTaoTaiKhoan() throws Exception {
        goiPost("/api/nguoi-dung", Map.of("tenDangNhap", "ab", "hoTen", "x", "matKhau", "12345678", "vaiTro", "TRAM"), 400);
        goiPost("/api/nguoi-dung", Map.of("tenDangNhap", "abc", "hoTen", "x", "matKhau", "1234567", "vaiTro", "TRAM"), 400);
        goiPost("/api/nguoi-dung", Map.of("tenDangNhap", "abc", "hoTen", "x", "matKhau", "12345678", "vaiTro", "VUA"), 400);
        goiPost("/api/nguoi-dung", Map.of("tenDangNhap", "admin", "hoTen", "x", "matKhau", "12345678", "vaiTro", "TRAM"), 409);
    }

    @Test
    void adminKhongTuKhoaMinh() throws Exception {
        long id = goiGet("/api/toi", 200).get("id").asLong();
        goiPost("/api/nguoi-dung/" + id + "/khoa", null, 409);
    }

    @Test
    void matKhauLuuDangBam() {
        String bam = nguoiDungRepo.findByTenDangNhap("admin").orElseThrow().getMatKhauBam();
        assertTrue(bam.startsWith("$2"), "BCrypt");
    }
}
