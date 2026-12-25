package thesac.server.du_lieu;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ThachThucRepository extends JpaRepository<ThachThuc, Long> {
    /** Khoa dong de hai request kiem cung mot challenge khong cung qua (chi dung mot lan). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from ThachThuc t where t.id = ?1")
    Optional<ThachThuc> timDeSua(Long id);
}
