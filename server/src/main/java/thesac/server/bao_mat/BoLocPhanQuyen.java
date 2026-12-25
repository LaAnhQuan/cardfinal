package thesac.server.bao_mat;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import thesac.server.du_lieu.NguoiDungRepository;
import thesac.server.du_lieu.VaiTro;

/**
 * Phan quyen (TK tong muc 10; chu the chi vao /api/toi, /api/cua-toi, /api/tram/) — moi request /api deu qua day:
 * 1. Lay token "Authorization: Bearer ...", kiem chu ky + han + tai khoan con hoat dong -> sai: 401.
 * 2. Tra bang QUYEN theo method + duong dan -> vai tro khong co trong danh sach: 403.
 * Rieng POST /api/dang-nhap va OPTIONS (CORS preflight) khong can token.
 */
@Component
@Order(1)
public class BoLocPhanQuyen extends OncePerRequestFilter {
    public static final String THUOC_TINH = "nguoiGoi";

    private static final Set<VaiTro> MOI_VAI_TRO = EnumSet.allOf(VaiTro.class);
    private static final Set<VaiTro> QUAY = EnumSet.of(VaiTro.ADMIN, VaiTro.NHAN_VIEN);
    private static final Set<VaiTro> TRAM = EnumSet.of(VaiTro.ADMIN, VaiTro.TRAM);
    private static final Set<VaiTro> ADMIN = EnumSet.of(VaiTro.ADMIN);
    /** Tai khoan cua he thong (khong gom chu the). */
    private static final Set<VaiTro> NOI_BO = EnumSet.of(VaiTro.ADMIN, VaiTro.NHAN_VIEN, VaiTro.TRAM);
    private static final Set<VaiTro> CHU_THE = EnumSet.of(VaiTro.CHU_THE);

    private final MaJwt jwt;
    private final NguoiDungRepository nguoiDung;

    public BoLocPhanQuyen(MaJwt jwt, NguoiDungRepository nguoiDung) {
        this.jwt = jwt;
        this.nguoiDung = nguoiDung;
    }

    /** Bang quyen: ai duoc goi API nao. */
    static Set<VaiTro> quyen(String method, String duong) {
        boolean get = method.equals("GET");
        if (duong.equals("/api/toi")) return MOI_VAI_TRO;
        if (duong.startsWith("/api/cua-toi")) return CHU_THE;                    // chu the: the, lich su cua minh
        if (duong.startsWith("/api/nguoi-dung")) return ADMIN;
        if (duong.startsWith("/api/tram/")) return get ? MOI_VAI_TRO : ADMIN;      // xem tram; sua tram: admin
        if (duong.startsWith("/api/xac-thuc-the")) return NOI_BO;               // challenge-response the
        if (duong.equals("/api/khoa-server")) return QUAY;                       // phat hanh: khoa cong khai server
        if (duong.startsWith("/api/khoi-phuc/") && (duong.endsWith("/duyet") || duong.endsWith("/tu-choi")))
            return ADMIN;                                                        // quen PIN: admin duyet
        if (duong.startsWith("/api/khoi-phuc")) return QUAY;                     // quen PIN: tao, thuc hien
        if (duong.startsWith("/api/phien")) return TRAM;                         // tao/tien do/ket thuc phien
        if (duong.startsWith("/api/lenh-nap")) return QUAY;                      // nap tien
        if (duong.equals("/api/the")) return QUAY;                               // dang ky the, danh sach
        if (duong.equals("/api/the/tinh")) return NOI_BO;                        // danh sach tinh (ma the)
        if (duong.startsWith("/api/the/") && duong.endsWith("/khoa")) return ADMIN; // danh sach den
        if (duong.startsWith("/api/the/") && duong.endsWith("/thu-hoi")) return ADMIN; // thu hoi: server ky xoa the
        if (duong.startsWith("/api/cap-lai/") && (duong.endsWith("/duyet") || duong.endsWith("/tu-choi")))
            return ADMIN;                                                        // cap lai: admin duyet
        if (duong.startsWith("/api/cap-lai")) return QUAY;                       // cap lai: tao, the moi, hoan tat
        if (duong.startsWith("/api/the/")) return get ? NOI_BO : QUAY;          // xem so du; tao tai khoan, mo khoa
        if (duong.equals("/api/bien-nhan")) return get ? ADMIN : NOI_BO;         // gui: tram+quay; xem: admin
        return ADMIN;                                                            // con lai: chi admin
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        String d = req.getRequestURI();
        return !d.startsWith("/api/") || req.getMethod().equals("OPTIONS")
            || (d.equals("/api/dang-nhap") && req.getMethod().equals("POST"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
        throws ServletException, IOException {
        String h = req.getHeader("Authorization");
        MaJwt.NguoiGoi n = (h != null && h.startsWith("Bearer ")) ? jwt.kiem(h.substring(7)) : null;
        if (n == null) {
            tuChoi(req, res, 401, "Chưa đăng nhập hoặc phiên đăng nhập đã hết hạn");
            return;
        }
        if (!nguoiDung.findById(n.id()).map(u -> u.isHoatDong()).orElse(false)) {
            tuChoi(req, res, 401, "Tài khoản đã bị khóa");
            return;
        }
        if (!quyen(req.getMethod(), req.getRequestURI()).contains(n.vaiTro())) {
            tuChoi(req, res, 403, "Tài khoản " + n.vaiTro() + " không có quyền dùng chức năng này");
            return;
        }
        req.setAttribute(THUOC_TINH, n);
        chain.doFilter(req, res);
    }

    private static void tuChoi(HttpServletRequest req, HttpServletResponse res, int ma, String loi) throws IOException {
        res.setStatus(ma);
        res.setContentType("application/json;charset=UTF-8");
        // Bo loc chay truoc CORS cua Spring MVC: tu them header de trinh duyet doc duoc loi
        if ("http://localhost:4300".equals(req.getHeader("Origin")))
            res.setHeader("Access-Control-Allow-Origin", "http://localhost:4300");
        res.getOutputStream().write(("{\"ok\":false,\"loi\":\"" + loi + "\"}").getBytes(StandardCharsets.UTF_8));
    }
}
