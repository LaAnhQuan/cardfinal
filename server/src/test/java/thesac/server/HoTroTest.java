package thesac.server;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import thesac.server.du_lieu.The;
import thesac.server.du_lieu.TheRepository;
import thesac.server.bao_mat.MaJwt;
import thesac.server.du_lieu.NguoiDungRepository;
import thesac.server.du_lieu.VaiTro;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Lop cha cho test API: MockMvc tren database test, ham goi API va tao the mau.
 * Cac lop test dung chung mot database (Flyway chi xoa luc khoi dong), nen moi test tu tao ma the rieng.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class HoTroTest {
    private static final AtomicInteger SO_THE = new AtomicInteger(100000);

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected TheRepository theRepo;
    @Autowired protected MaJwt jwt;
    @Autowired protected NguoiDungRepository nguoiDungRepo;

    /** Token mac dinh cho test nghiep vu: tai khoan admin (KhoiTaoAdmin tao luc khoi dong). */
    protected String tokenAdmin() {
        var a = nguoiDungRepo.findByTenDangNhap("admin").orElseThrow();
        return jwt.tao(a.getId(), a.getTenDangNhap(), VaiTro.ADMIN);
    }

    /** Token dang dung cho goiPost/goiGet; null = khong gui token. */
    protected String token;

    private MockHttpServletRequestBuilder kem(MockHttpServletRequestBuilder b) {
        String t = token != null ? token : tokenAdmin();
        return t.isEmpty() ? b : b.header("Authorization", "Bearer " + t);
    }

    /** Ma the moi chua co tren server: tinh 001, "nam" 99 (khong dung voi ma server cap that), so tang dan, Luhn. */
    protected static String maTheMoi() {
        String dau = "00199" + String.format("%06d", SO_THE.incrementAndGet());
        return dau + thesac.server.dich_vu.DichVuMaThe.soKiemTra(dau);
    }

    /** Khoa cong khai mau (modulus RSA-1024 that, 128 byte, base64): BienNhanMau ky bang khoa rieng tuong ung. */
    protected static String khoaMau() {
        return Base64.getEncoder().encodeToString(BienNhanMau.modulus());
    }

    protected static Map<String, Object> hoSoMau() {
        Map<String, Object> h = new LinkedHashMap<>();
        h.put("hoTen", "Nguyễn Văn An");
        h.put("soDienThoai", "0912345678");
        h.put("bienSo", "30A-12345");
        h.put("loaiXe", "VF8");
        h.put("congSac", "CCS2");
        return h;
    }

    /** Dang ky the moi tren server, tra ma the. */
    protected String taoThe() throws Exception {
        String ma = maTheMoi();
        JsonNode kq = goiPost("/api/the", Map.of("maThe", ma, "khoaCongKhai", khoaMau(), "hoSo", hoSoMau()), 200);
        if (!ma.equals(kq.get("maThe").asText())) throw new AssertionError("Dang ky the sai: " + kq);
        return ma;
    }

    /** Tao the roi dat so du / tong chi tren server (bo qua buoc nap that). */
    protected String taoTheCoSoDu(long soDu, long tongChi, int hang) throws Exception {
        String ma = taoThe();
        The t = theRepo.findById(ma).orElseThrow();
        t.setSoDu(soDu);
        t.setTongChi(tongChi);
        t.setHang(hang);
        theRepo.save(t);
        return ma;
    }

    protected JsonNode goiPost(String url, Object than, int maMongDoi) throws Exception {
        MvcResult r = mvc.perform(kem(post(url)).contentType(MediaType.APPLICATION_JSON)
                .content(than == null ? "{}" : json.writeValueAsString(than)))
            .andExpect(status().is(maMongDoi)).andReturn();
        return docJson(r);
    }

    protected JsonNode goiGet(String url, int maMongDoi) throws Exception {
        MvcResult r = mvc.perform(kem(get(url))).andExpect(status().is(maMongDoi)).andReturn();
        return docJson(r);
    }

    private JsonNode docJson(MvcResult r) throws Exception {
        r.getResponse().setCharacterEncoding("UTF-8");
        return json.readTree(r.getResponse().getContentAsString());
    }
}
