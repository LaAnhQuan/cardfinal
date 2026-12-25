package thesac.server.du_lieu;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LenhNapRepository extends JpaRepository<LenhNap, Long> {
    List<LenhNap> findByMaTheAndTrangThai(String maThe, TrangThaiLenh trangThai);

    /** 50 lenh nap moi nhat cua cac the (trang chu the). */
    List<LenhNap> findTop50ByMaTheInOrderByTaoLucDesc(java.util.Collection<String> maThe);
}
