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
        String pin = doc(goi("POST", "/api/phat-hanh", "{\"maThe\":\"EV000001\"}")).get("pinTam").asText();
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
    void phatHanhTraPinTamVaPuk() throws Exception {
        JsonNode j = doc(goi("POST", "/api/phat-hanh", "{\"maThe\":\"EV000001\"}"));
        assertTrue(j.get("pinTam").asText().matches("\\d{6}"));
        assertTrue(j.get("puk").asText().matches("\\d{12}"));
    }

    @Test
    void saiPinTra401() throws Exception {
        goi("POST", "/api/phat-hanh", "{\"maThe\":\"EV000001\"}");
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
        goi("POST", "/api/phat-hanh", "{\"maThe\":\"EV000001\"}");
        JsonNode j = doc(goi("GET", "/api/khoa-cong-khai", null));
        assertEquals(256, j.get("modulus").asText().length());
        assertEquals("010001", j.get("soMu").asText());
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
}
