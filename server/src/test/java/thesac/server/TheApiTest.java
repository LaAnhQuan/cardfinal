package thesac.server;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.Test;
import thesac.server.du_lieu.The;

/** T021: dang ky the, doc the, doc tram. */
class TheApiTest extends HoTroTest {

    @Test
    void dangKyTheLuuTheChuTheVaKhoa() throws Exception {
        String ma = taoThe();
        The t = theRepo.findById(ma).orElseThrow();
        assertArrayEquals(Base64.getDecoder().decode(khoaMau()), t.getKhoaCongKhai());
        assertEquals("HOAT_DONG", t.getTrangThai().name());
        assertEquals(0, t.getSoDu());
        assertEquals(0, t.getCounterCuoi());
        assertEquals("Nguyễn Văn An", theRepo.layChuThe(ma).getHoTen());
        assertEquals("30A-12345", theRepo.layChuThe(ma).getBienSo());
    }

    @Test
    void trungMaThe409() throws Exception {
        String ma = taoThe();
        JsonNode kq = goiPost("/api/the", Map.of("maThe", ma, "khoaCongKhai", khoaMau(), "hoSo", hoSoMau()), 409);
        assertFalse(kq.get("ok").asBoolean());
        assertTrue(kq.get("loi").asText().contains(ma));
    }

    @Test
    void saiDinhDangMaThe400() throws Exception {
        for (String ma : new String[] {"00126000001", "001260000012", "0012600000110", "00126000001A", "EV000001", "999260000016", ""}) {
            JsonNode kq = goiPost("/api/the", Map.of("maThe", ma, "khoaCongKhai", khoaMau(), "hoSo", hoSoMau()), 400);
            assertFalse(kq.get("ok").asBoolean());
        }
    }

    @Test
    void saiKhoa400() throws Exception {
        String khoa127 = Base64.getEncoder().encodeToString(new byte[127]);
        goiPost("/api/the", Map.of("maThe", maTheMoi(), "khoaCongKhai", khoa127, "hoSo", hoSoMau()), 400);
        goiPost("/api/the", Map.of("maThe", maTheMoi(), "khoaCongKhai", "khong-phai-base64!!", "hoSo", hoSoMau()), 400);
        goiPost("/api/the", Map.of("maThe", maTheMoi(), "hoSo", hoSoMau()), 400);
    }

    @Test
    void thieuHoTen400() throws Exception {
        goiPost("/api/the", Map.of("maThe", maTheMoi(), "khoaCongKhai", khoaMau(), "hoSo", Map.of("hoTen", " ")), 400);
        goiPost("/api/the", Map.of("maThe", maTheMoi(), "khoaCongKhai", khoaMau()), 400);
    }

    @Test
    void docTheMoi() throws Exception {
        String ma = taoThe();
        JsonNode kq = goiGet("/api/the/" + ma, 200);
        assertTrue(kq.get("ok").asBoolean());
        assertEquals(ma, kq.get("maThe").asText());
        assertEquals(0, kq.get("soDu").asLong());
        assertEquals(0, kq.get("tongChi").asLong());
        assertEquals(0, kq.get("hang").asInt());
        assertEquals(0, kq.get("counterCuoi").asLong());
        assertTrue(kq.has("phienDangMo"));
        assertTrue(kq.get("phienDangMo").isNull());
    }

    @Test
    void maTheLa404() throws Exception {
        JsonNode kq = goiGet("/api/the/096999999996", 404);
        assertFalse(kq.get("ok").asBoolean());
    }

    @Test
    void docTram1() throws Exception {
        JsonNode kq = goiGet("/api/tram/1", 200);
        assertTrue(kq.get("ok").asBoolean());
        assertEquals(1, kq.get("maTram").asInt());
        assertEquals("CCS2", kq.get("loaiCong").asText());
        assertEquals(60000, kq.get("congSuatToiDaW").asInt());
        assertEquals(3858, kq.get("giaKwh").asLong());
        assertEquals(50000, kq.get("soDuToiThieu").asLong());
        assertFalse(kq.get("ten").asText().isBlank());
    }

    @Test
    void tramLa404() throws Exception {
        goiGet("/api/tram/999", 404);
    }
}
