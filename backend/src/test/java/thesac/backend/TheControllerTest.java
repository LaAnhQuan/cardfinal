package thesac.backend;

import static org.junit.jupiter.api.Assertions.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/** Goi HTTP that vao backend (cong ngau nhien, the jCardSim). Moi test bat dau bang the trang moi. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TheControllerTest {
    @LocalServerPort
    int cong;

    final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
    final ObjectMapper json = new ObjectMapper();

    HttpResponse<String> goi(String method, String duong, String body, String origin) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + cong + duong))
            .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body))
            .header("Content-Type", "application/json");
        if (origin != null) b.header("Origin", origin);
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> goi(String method, String duong, String body) throws Exception {
        return goi(method, duong, body, "http://localhost:4300");
    }

    JsonNode doc(HttpResponse<String> r) throws Exception { return json.readTree(r.body()); }

    /** Phat hanh, xac thuc, doi PIN tam sang 654321. */
    void theSanSang() throws Exception {
        String pin = doc(goi("POST", "/api/phat-hanh", "{\"maThe\":\"001260000011\"}")).get("pinMacDinh").asText();
        assertEquals(200, goi("POST", "/api/pin/xac-thuc", "{\"pin\":\"" + pin + "\"}").statusCode());
        assertEquals(200, goi("POST", "/api/pin/doi", "{\"pinCu\":\"" + pin + "\",\"pinMoi\":\"654321\"}").statusCode());
    }

    @BeforeEach
    void theTrang() throws Exception {
        assertEquals(200, goi("POST", "/api/the-moi", null).statusCode());
    }

    @Test
    void trangThai() throws Exception {
        HttpResponse<String> r = goi("GET", "/api/trang-thai", null);
        assertEquals(200, r.statusCode());
        JsonNode j = doc(r);
        assertTrue(j.get("ok").asBoolean());
        assertEquals(0, j.get("trangThai").asInt());
        assertTrue(j.get("maThe").isNull());
        assertTrue(j.get("cheDo").asText().contains("jCardSim"));
        assertTrue(r.headers().firstValue("Content-Type").orElse("").contains("application/json"));
    }

    @Test
    void phatHanhTraPinMacDinh() throws Exception {
        JsonNode j = doc(goi("POST", "/api/phat-hanh", "{\"maThe\":\"001260000011\"}"));
        assertEquals("111111", j.get("pinMacDinh").asText());
        assertNull(j.get("puk"));
    }

    @Test
    void saiPinTra401() throws Exception {
        goi("POST", "/api/phat-hanh", "{\"maThe\":\"001260000011\"}");
        HttpResponse<String> r = goi("POST", "/api/pin/xac-thuc", "{\"pin\":\"000000\"}");
        assertEquals(401, r.statusCode());
        JsonNode j = doc(r);
        assertFalse(j.get("ok").asBoolean());
        assertEquals("63C4", j.get("sw").asText());
        assertEquals(4, j.get("conLai").asInt());
        assertEquals("Sai PIN, còn 4 lần", j.get("loi").asText());
    }

    @Test
    void hoSoTiengVietQuaHttp() throws Exception {
        theSanSang();
        assertEquals(200, goi("PUT", "/api/ho-so",
            "{\"hoTen\":\"Nguyễn Văn Á\",\"bienSo\":\"30A-123.45\"}").statusCode());
        HttpResponse<String> r = goi("GET", "/api/ho-so", null);
        assertEquals(200, r.statusCode());
        assertEquals("Nguyễn Văn Á", doc(r).get("hoSo").get("hoTen").asText());
    }

    @Test
    void anhQuaHttp() throws Exception {
        theSanSang();
        String a = AnhTest.b64(AnhTest.jpeg(2000));
        assertEquals(200, goi("PUT", "/api/anh", "{\"anh\":\"" + a + "\"}").statusCode());
        HttpResponse<String> r = goi("GET", "/api/anh", null);
        assertEquals(200, r.statusCode());
        assertEquals(a, doc(r).get("anh").asText());
    }

    @Test
    void khoaCongKhai() throws Exception {
        goi("POST", "/api/phat-hanh", "{\"maThe\":\"001260000011\"}");
        JsonNode j = doc(goi("GET", "/api/khoa-cong-khai", null));
        assertEquals(256, j.get("modulus").asText().length());
        assertEquals("010001", j.get("soMu").asText());
    }

    @Test
    void xacThucTheQuaHttp() throws Exception {
        assertEquals(409, goi("POST", "/api/xac-thuc-the", null).statusCode()); // the trang
        goi("POST", "/api/phat-hanh", "{\"maThe\":\"001260000011\"}");
        JsonNode j = doc(goi("POST", "/api/xac-thuc-the", null));
        assertTrue(j.get("ok").asBoolean());
        assertTrue(j.get("thatThe").asBoolean());
        assertEquals("001260000011", j.get("maThe").asText());
    }

    @Test
    void rutTheMatXacThuc() throws Exception {
        theSanSang();
        assertEquals(200, goi("POST", "/api/rut-the", null).statusCode());
        HttpResponse<String> r = goi("GET", "/api/ho-so", null);
        assertEquals(403, r.statusCode());
        assertEquals("6982", doc(r).get("sw").asText());
    }

    @Test
    void apduTho() throws Exception {
        JsonNode j = doc(goi("POST", "/api/apdu", "{\"apdu\":\"8001000019\"}"));
        assertTrue(j.get("phanHoi").asText().endsWith("9000"), j.toString());
    }

    @Test
    void corsChoAngular() throws Exception {
        HttpRequest r = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + cong + "/api/ho-so"))
            .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
            .header("Origin", "http://localhost:4300")
            .header("Access-Control-Request-Method", "PUT")
            .build();
        HttpResponse<String> kq = http.send(r, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, kq.statusCode());
        assertEquals("http://localhost:4300", kq.headers().firstValue("Access-Control-Allow-Origin").orElse(""));
    }

    @Test
    void khongChoTrangLa() throws Exception {
        HttpResponse<String> r = goi("GET", "/api/trang-thai", null, "http://trang-la.example");
        assertTrue(r.headers().firstValue("Access-Control-Allow-Origin").isEmpty());
    }

    @Test
    void duongDanKhongCo404() throws Exception {
        HttpResponse<String> r = goi("GET", "/api/khong-co", null);
        assertEquals(404, r.statusCode());
        assertFalse(doc(r).get("ok").asBoolean());
    }

    @Test
    void jsonHong400() throws Exception {
        HttpResponse<String> r = goi("POST", "/api/phat-hanh", "{maThe");
        assertEquals(400, r.statusCode());
        assertFalse(doc(r).get("ok").asBoolean());
    }

    // ---------- Moc 3 buoc 1 ----------

    @Test
    void napVaPhienQuaHttp() throws Exception {
        theSanSang();
        assertEquals(200, goi("POST", "/api/pin/xac-thuc", "{\"pin\":\"654321\"}").statusCode());
        JsonNode t = doc(goi("GET", "/api/trang-thai", null));
        assertEquals(0, t.get("hang").asInt());
        assertFalse(t.get("coPhien").asBoolean());
        assertEquals("0", t.get("maLenhCuoi").asText());
        assertTrue(doc(goi("GET", "/api/bien-nhan", null)).get("bienNhan").isNull());
        assertFalse(doc(goi("GET", "/api/phien", null)).get("coPhien").asBoolean());

        JsonNode nap = doc(goi("POST", "/api/nap", "{\"soTien\":500000,\"maLenh\":\"1\"}"));
        assertTrue(nap.get("ok").asBoolean());
        assertEquals(500000, nap.get("bienNhan").get("soDuSau").asLong());
        assertEquals(500000, doc(goi("GET", "/api/vi", null)).get("soDu").asLong());

        assertEquals(400, goi("POST", "/api/nap", "{\"soTien\":0,\"maLenh\":\"2\"}").statusCode());
        assertEquals(400, goi("POST", "/api/nap", "{\"soTien\":1000,\"maLenh\":\"-1\"}").statusCode());

        assertEquals(200, goi("POST", "/api/phien/bat-dau",
            "{\"maPhien\":\"9007199254740993\",\"maTram\":1}").statusCode());
        JsonNode p = doc(goi("GET", "/api/phien", null));
        assertEquals("9007199254740993", p.get("maPhien").asText()); // > 2^53 van dung vi la chuoi
        JsonNode kt = doc(goi("POST", "/api/phien/ket-thuc",
            "{\"maPhien\":\"9007199254740993\",\"soTien\":12500,\"wh\":3500}"));
        assertEquals(2, kt.get("bienNhan").get("loai").asInt());
        assertEquals(487500, kt.get("bienNhan").get("soDuSau").asLong());
        assertEquals("9007199254740993", kt.get("bienNhan").get("maThamChieu").asText());
    }

    @Test
    void napVuotToiDaQuaHttp() throws Exception {
        theSanSang();
        goi("POST", "/api/pin/xac-thuc", "{\"pin\":\"654321\"}");
        goi("POST", "/api/nap", "{\"soTien\":50000000,\"maLenh\":\"1\"}");
        HttpResponse<String> r = goi("POST", "/api/nap", "{\"soTien\":1,\"maLenh\":\"2\"}");
        assertEquals(400, r.statusCode());
        assertEquals("6A84", doc(r).get("sw").asText());
        assertTrue(doc(r).get("loi").asText().contains("vượt mức tối đa"));
    }

    @Test
    void theGiaQuaHttp() throws Exception {
        JsonNode ds = doc(goi("GET", "/api/the-gia", null));
        assertTrue(ds.get("the").size() >= 1);
        assertEquals(200, goi("POST", "/api/the-gia/rut-ra", null).statusCode());
        assertEquals(409, goi("GET", "/api/trang-thai", null).statusCode());
        int so = ds.get("the").get(0).get("so").asInt();
        assertEquals(200, goi("POST", "/api/the-gia/cam", "{\"so\":" + so + "}").statusCode());
        assertEquals(200, goi("GET", "/api/trang-thai", null).statusCode());
    }
}
