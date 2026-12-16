package thesac.server.bao_mat;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import thesac.server.du_lieu.NguoiDung;
import thesac.server.du_lieu.NguoiDungRepository;
import thesac.server.du_lieu.VaiTro;

/**
 * Lan dau chay (bang nguoi_dung rong): tao tai khoan "admin".
 * Mat khau lay tu bien moi truong THESAC_ADMIN_PASSWORD; khong dat thi sinh ngau nhien va in ra log MOT lan.
 * Khong co mat khau nao nam trong file commit.
 */
@Component
class KhoiTaoAdmin implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(KhoiTaoAdmin.class);
    static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder();

    private final NguoiDungRepository repo;
    private final String matKhau;

    KhoiTaoAdmin(NguoiDungRepository repo, @Value("${thesac.admin-password:}") String matKhau) {
        this.repo = repo;
        this.matKhau = matKhau;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repo.count() > 0) return;
        String mk = matKhau;
        boolean ngauNhien = mk == null || mk.length() < 8;
        if (ngauNhien) {
            String kyTu = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
            SecureRandom r = new SecureRandom();
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < 12; i++) s.append(kyTu.charAt(r.nextInt(kyTu.length())));
            mk = s.toString();
        }
        NguoiDung a = new NguoiDung();
        a.setTenDangNhap("admin");
        a.setHoTen("Quản trị viên");
        a.setMatKhauBam(BCRYPT.encode(mk));
        a.setVaiTro(VaiTro.ADMIN);
        a.setTaoLuc(LocalDateTime.now());
        repo.save(a);
        if (ngauNhien)
            LOG.warn("Da tao tai khoan admin, mat khau (chi hien MOT lan, hay doi/ghi lai): {}", mk);
        else
            LOG.info("Da tao tai khoan admin voi mat khau tu THESAC_ADMIN_PASSWORD");
    }
}
