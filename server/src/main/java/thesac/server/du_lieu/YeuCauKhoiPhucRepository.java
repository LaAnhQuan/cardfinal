package thesac.server.du_lieu;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface YeuCauKhoiPhucRepository extends JpaRepository<YeuCauKhoiPhuc, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select y from YeuCauKhoiPhuc y where y.id = ?1")
    Optional<YeuCauKhoiPhuc> timDeSua(Long id);

    boolean existsByMaTheAndTrangThaiIn(String maThe, Collection<String> trangThai);

    List<YeuCauKhoiPhuc> findTop100ByOrderByIdDesc();

    List<YeuCauKhoiPhuc> findTop100ByTrangThaiOrderByIdDesc(String trangThai);
}
