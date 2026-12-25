package thesac.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import thesac.server.dich_vu.DichVuMaThe;

/** Ma the 12 chu so theo tinh: TTT tinh | NN nam | SSSSSS so thu tu | K Luhn; server cap, khong trung. */
class MaTheTest extends HoTroTest {
    @AfterEach
    void boToken() { token = null; }

    @Test
    void luhn() {
        assertTrue(DichVuMaThe.hopLe("001260000011"));
        assertFalse(DichVuMaThe.hopLe("001260000012"));
        assertFalse(DichVuMaThe.hopLe("00126000001"));
        assertFalse(DichVuMaThe.hopLe("00126000001A"));
        assertFalse(DichVuMaThe.hopLe(null));
        assertEquals('1', DichVuMaThe.soKiemTra("00126000001"));
        // doi cho 2 chu so ke nhau -> so kiem tra bat duoc
        assertFalse(DichVuMaThe.hopLe("010260000011"));
    }

    @Test
    void danhSach34Tinh() throws Exception {
        JsonNode t = goiGet("/api/the/tinh", 200).get("tinh");
        assertEquals(34, t.size());
        assertEquals("001", t.get(0).get("maTinh").asText());
        assertEquals("Hà Nội", t.get(0).get("ten").asText());
    }

    @Test
    void capMaTangDanKhongTrung() throws Exception {
        String nam = String.format("%02d", LocalDate.now().getYear() % 100);
        Set<String> da = new HashSet<>();
        String truoc = null;
        for (int i = 0; i < 5; i++) {
            String ma = goiPost("/api/the/cap-ma", Map.of("maTinh", "079"), 200).get("maThe").asText();
            assertTrue(DichVuMaThe.hopLe(ma), ma);
            assertTrue(ma.startsWith("079" + nam), ma);
            assertTrue(da.add(ma));
            if (truoc != null) assertEquals(Integer.parseInt(truoc.substring(5, 11)) + 1, Integer.parseInt(ma.substring(5, 11)));
            truoc = ma;
        }
        String haNoi = goiPost("/api/the/cap-ma", Map.of("maTinh", "001"), 200).get("maThe").asText();
        assertTrue(haNoi.startsWith("001" + nam));
        assertNotEquals(truoc.substring(0, 3), haNoi.substring(0, 3));
        goiPost("/api/the/cap-ma", Map.of("maTinh", "999"), 400);
        goiPost("/api/the/cap-ma", Map.of("maTinh", "1"), 400);
        goiPost("/api/the/cap-ma", Map.of(), 400);
    }

    @Test
    void dangKyMaServerCap() throws Exception {
        String ma = goiPost("/api/the/cap-ma", Map.of("maTinh", "048"), 200).get("maThe").asText();
        goiPost("/api/the", Map.of("maThe", ma, "khoaCongKhai", khoaMau(), "hoSo", hoSoMau()), 200);
        assertEquals(ma, goiGet("/api/the/" + ma, 200).get("maThe").asText());
        // tinh khong co
        goiPost("/api/the", Map.of("maThe", "999260000016", "khoaCongKhai", khoaMau(), "hoSo", hoSoMau()), 400);
    }

    @Test
    void tramKhongXinMaDuoc() throws Exception {
        String ten = "tramma" + System.nanoTime() % 1_000_000;
        goiPost("/api/nguoi-dung", Map.of("tenDangNhap", ten, "hoTen", "Trạm", "matKhau", "matkhau-123", "vaiTro", "TRAM"), 200);
        token = "";
        token = goiPost("/api/dang-nhap", Map.of("tenDangNhap", ten, "matKhau", "matkhau-123"), 200).get("token").asText();
        goiPost("/api/the/cap-ma", Map.of("maTinh", "001"), 403);
        goiGet("/api/the/tinh", 200);
    }
}
