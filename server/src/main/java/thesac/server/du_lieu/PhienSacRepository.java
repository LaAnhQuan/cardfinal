package thesac.server.du_lieu;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhienSacRepository extends JpaRepository<PhienSac, Long> {
    List<PhienSac> findByMaTheAndTrangThaiInOrderByTaoLucDesc(String maThe, Collection<TrangThaiPhien> trangThai);

    /** 50 phien moi nhat cua cac the (trang chu the). */
    List<PhienSac> findTop50ByMaTheInOrderByTaoLucDesc(Collection<String> maThe);
}
