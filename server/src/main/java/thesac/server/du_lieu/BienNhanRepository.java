package thesac.server.du_lieu;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BienNhanRepository extends JpaRepository<BienNhan, Long> {
    Optional<BienNhan> findByMaTheAndCounter(String maThe, long counter);

    long countByMaThe(String maThe);

    List<BienNhan> findByMaTheOrderByCounter(String maThe);
}
