package cardbridge;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * May chu HTTP cho giao dien Angular. Chi nghe tren 127.0.0.1 (may khac khong goi duoc).
 * Moi phan hoi la JSON: {"ok":true,...} hoac {"ok":false,"loi":"...","sw":"63C4","conLai":4}.
 */
final class MayChu {
    private final HttpServer may;
    private final DichVuThe dv;
    private final String cheDo;

    MayChu(DichVuThe dv, String cheDo, int cong) throws IOException {
        this.dv = dv;
        this.cheDo = cheDo;
        may = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), cong), 0);
        may.createContext("/", this::xuLy);
    }

    void batDau() { may.start(); }

    void dung() { may.stop(0); }

    int cong() { return may.getAddress().getPort(); }

    private void xuLy(HttpExchange x) throws IOException {
        try {
            themCors(x);
            String method = x.getRequestMethod();
            if (method.equals("OPTIONS")) {
                x.sendResponseHeaders(204, -1);
                return;
            }
            String body = new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> vao = body.isBlank() ? Map.of() : Json.doc(body);
            Map<String, Object> tra = new LinkedHashMap<>();
            tra.put("ok", true);
            tra.putAll(dinhTuyen(method, x.getRequestURI().getPath(), vao));
            gui(x, 200, tra);
        } catch (LoiThe e) {
            Map<String, Object> tra = new LinkedHashMap<>();
            tra.put("ok", false);
            tra.put("loi", e.getMessage());
            if (e.sw != null) tra.put("sw", e.sw);
            if (e.conLai != null) tra.put("conLai", e.conLai);
            gui(x, e.http, tra);
        } catch (IllegalArgumentException e) {
            gui(x, 400, loi(e.getMessage()));
        } catch (Exception e) {
            gui(x, 500, loi("Lỗi card-bridge: " + e));
        } finally {
            x.close();
        }
    }

    private Map<String, Object> dinhTuyen(String method, String duong, Map<String, String> v) {
        Map<String, Object> kq = new LinkedHashMap<>();
        switch (method + " " + duong) {
            case "GET /api/trang-thai" -> {
                kq.putAll(dv.trangThai());
                kq.put("cheDo", cheDo);
            }
            case "POST /api/phat-hanh" -> kq.putAll(dv.phatHanh(v.get("maThe")));
            case "POST /api/pin/xac-thuc" -> dv.xacThucPin(v.get("pin"));
            case "POST /api/pin/doi" -> dv.doiPin(v.get("pinCu"), v.get("pinMoi"));
            case "POST /api/pin/mo-khoa" -> dv.moKhoaPin(v.get("puk"), v.get("pinMoi"));
            case "GET /api/ho-so" -> kq.put("hoSo", dv.docHoSo());
            case "PUT /api/ho-so" -> dv.ghiHoSo(v);
            case "GET /api/anh" -> kq.put("anh", dv.docAnh());
            case "PUT /api/anh" -> dv.ghiAnh(v.get("anh"));
            case "GET /api/khoa-cong-khai" -> kq.putAll(dv.khoaCongKhai());
            case "POST /api/rut-the" -> dv.rutThe();
            case "POST /api/the-moi" -> dv.theMoi();
            case "POST /api/apdu" -> kq.put("phanHoi", dv.guiTho(v.get("apdu")));
            default -> throw new LoiThe(404, "Không có đường dẫn " + method + " " + duong);
        }
        return kq;
    }

    /** Chi cho trang chay tren may nay (localhost, moi cong) goi. */
    private static void themCors(HttpExchange x) {
        String origin = x.getRequestHeaders().getFirst("Origin");
        if (origin != null && origin.matches("http://(localhost|127\\.0\\.0\\.1)(:\\d+)?")) {
            x.getResponseHeaders().set("Access-Control-Allow-Origin", origin);
            x.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, OPTIONS");
            x.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            x.getResponseHeaders().set("Vary", "Origin");
        }
    }

    private static Map<String, Object> loi(String loi) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", false);
        m.put("loi", loi);
        return m;
    }

    private static void gui(HttpExchange x, int ma, Map<String, Object> noiDung) throws IOException {
        byte[] b = Json.viet(noiDung).getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        x.sendResponseHeaders(ma, b.length);
        try (OutputStream o = x.getResponseBody()) { o.write(b); }
    }
}
