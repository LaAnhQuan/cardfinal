package thesac.server.du_lieu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** Gia dien (dong/kWh) theo loai cong; dung dong moi nhat co hieu_luc_tu <= luc tao phien. */
@Entity
@Table(name = "bang_gia")
public class BangGia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "loai_cong", length = 16, nullable = false)
    private String loaiCong;

    @Column(name = "gia_kwh", nullable = false)
    private long giaKwh;

    @Column(name = "hieu_luc_tu", nullable = false)
    private LocalDateTime hieuLucTu;

    public Long getId() { return id; }
    public String getLoaiCong() { return loaiCong; }
    public void setLoaiCong(String v) { loaiCong = v; }
    public long getGiaKwh() { return giaKwh; }
    public void setGiaKwh(long v) { giaKwh = v; }
    public LocalDateTime getHieuLucTu() { return hieuLucTu; }
    public void setHieuLucTu(LocalDateTime v) { hieuLucTu = v; }
}
