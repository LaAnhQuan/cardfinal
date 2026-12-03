package cardbridge;

import static org.junit.jupiter.api.Assertions.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Goi HTTP that vao MayChu (cong ngau nhien). */
class MayChuTest {
    MayChu mc;
    String goc;
    final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    @BeforeEach
    void batDau() throws Exception {
        mc = new MayChu(DichVuTheTest.moi(), "test", 0);
        mc.batDau();
        goc = "http://127.0.0.1:" + mc.cong();
    }

    @AfterEach
    void dung() { mc.dung(); }

    HttpResponse<String> goi(String method, String duong, String body, String origin) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(goc + duong))
            .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body))
            .header("Content-Type", "application/json");
        if (origin != null) b.header("Origin", origin);
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> goi(String method, String duong, String body) throws Exception {
        return goi(method, duong, body, "http://localhost:4300");
    }

    @Test
    void trangThai() throws Exception {
        HttpResponse<String> r = goi("GET", "/api/trang-thai", null);
        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("\"ok\":true"), r.body());
        assertTrue(r.body().contains("\"trangThai\":0"), r.body());
        assertTrue(r.headers().firstValue("Content-Type").orElse("").contains("application/json"));
    }

    @Test
    void saiPinTra401() throws Exception {
        assertEquals(200, goi("POST", "/api/phat-hanh", "{\"maThe\":\"EV000001\"}").statusCode());
        HttpResponse<String> r = goi("POST", "/api/pin/xac-thuc", "{\"pin\":\"000000\"}");
        assertEquals(401, r.statusCode());
        assertTrue(r.body().contains("\"ok\":false"), r.body());
        assertTrue(r.body().contains("\"conLai\":4"), r.body());
    }

    @Test
    void hoSoTiengVietQuaHttp() throws Exception {
        String pin = Json.doc(goi("POST", "/api/phat-hanh", "{\"maThe\":\"EV000001\"}").body()).get("pinTam");
        assertEquals(200, goi("POST", "/api/pin/xac-thuc", "{\"pin\":\"" + pin + "\"}").statusCode());
        assertEquals(200, goi("PUT", "/api/ho-so",
            "{\"hoTen\":\"Nguyễn Văn Á\",\"bienSo\":\"30A-123.45\"}").statusCode());
        assertEquals(200, goi("POST", "/api/pin/doi",
            "{\"pinCu\":\"" + pin + "\",\"pinMoi\":\"654321\"}").statusCode());
        HttpResponse<String> r = goi("GET", "/api/ho-so", null);
        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("Nguyễn Văn Á"), r.body());
    }

    @Test
    void anhQuaHttp() throws Exception {
        String pin = Json.doc(goi("POST", "/api/phat-hanh", "{\"maThe\":\"EV000001\"}").body()).get("pinTam");
        goi("POST", "/api/pin/xac-thuc", "{\"pin\":\"" + pin + "\"}");
        goi("POST", "/api/pin/doi", "{\"pinCu\":\"" + pin + "\",\"pinMoi\":\"654321\"}");
        String a = AnhTest.b64(AnhTest.jpeg(2000));
        assertEquals(200, goi("PUT", "/api/anh", "{\"anh\":\"" + a + "\"}").statusCode());
        HttpResponse<String> r = goi("GET", "/api/anh", null);
        assertEquals(200, r.statusCode());
        assertEquals(a, Json.doc(r.body()).get("anh"));
    }

    @Test
    void corsChoAngular() throws Exception {
        HttpResponse<String> r = goi("OPTIONS", "/api/ho-so", null);
        assertEquals(204, r.statusCode());
        assertEquals("http://localhost:4300", r.headers().firstValue("Access-Control-Allow-Origin").orElse(""));
    }

    @Test
    void khongChoTrangLa() throws Exception {
        HttpResponse<String> r = goi("GET", "/api/trang-thai", null, "http://trang-la.example");
        assertTrue(r.headers().firstValue("Access-Control-Allow-Origin").isEmpty());
    }

    @Test
    void duongDanKhongCo404() throws Exception {
        assertEquals(404, goi("GET", "/api/khong-co", null).statusCode());
    }

    @Test
    void jsonHong400() throws Exception {
        assertEquals(400, goi("POST", "/api/phat-hanh", "{maThe").statusCode());
    }
}
