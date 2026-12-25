package thesac.server.du_lieu;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface TheRepository extends JpaRepository<The, String> {
    /** Khoa dong the trong transaction (doi soat, tao lenh, tao phien khong chen nhau). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from The t where t.maThe = ?1")
    Optional<The> timDeSua(String maThe);

    /** Chu the cua the (doc ngoai transaction khong vuong LAZY). */
    @Query("select t.chuThe from The t where t.maThe = ?1")
    ChuThe layChuThe(String maThe);

    /** Cac the cua mot chu the. */
    java.util.List<The> findByChuThe_IdOrderByMaThe(Long chuTheId);
}
