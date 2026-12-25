package thesac.server.du_lieu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Lenh nap tien tai quay. Ma lenh tang dan toan he thong => tang dan tren tung the. */
@Entity
@Table(name = "lenh_nap")
public class LenhNap {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_lenh")
    private Long maLenh;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ma_the", length = 12, nullable = false)
    private String maThe;

    @Column(name = "so_tien", nullable = false)
    private long soTien;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "hinh_thuc", length = 8, nullable = false)
    private HinhThucNap hinhThuc;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "trang_thai", length = 8, nullable = false)
    private TrangThaiLenh trangThai;

    @Column(name = "tao_luc", nullable = false)
    private LocalDateTime taoLuc;

    public Long getMaLenh() { return maLenh; }
    public String getMaThe() { return maThe; }
    public void setMaThe(String v) { maThe = v; }
    public long getSoTien() { return soTien; }
    public void setSoTien(long v) { soTien = v; }
    public HinhThucNap getHinhThuc() { return hinhThuc; }
    public void setHinhThuc(HinhThucNap v) { hinhThuc = v; }
    public TrangThaiLenh getTrangThai() { return trangThai; }
    public void setTrangThai(TrangThaiLenh v) { trangThai = v; }
    public LocalDateTime getTaoLuc() { return taoLuc; }
    public void setTaoLuc(LocalDateTime v) { taoLuc = v; }
}
