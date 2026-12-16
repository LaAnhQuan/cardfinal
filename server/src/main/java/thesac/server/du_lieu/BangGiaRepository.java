package thesac.server.du_lieu;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BangGiaRepository extends JpaRepository<BangGia, Long> {
    /** Gia hien hanh: dong moi nhat cung loai cong co hieu_luc_tu <= luc. */
    Optional<BangGia> findFirstByLoaiCongAndHieuLucTuLessThanEqualOrderByHieuLucTuDescIdDesc(String loaiCong, LocalDateTime luc);
}
