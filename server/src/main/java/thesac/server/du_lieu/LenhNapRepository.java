package thesac.server.du_lieu;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LenhNapRepository extends JpaRepository<LenhNap, Long> {
    List<LenhNap> findByMaTheAndTrangThai(String maThe, TrangThaiLenh trangThai);
}
