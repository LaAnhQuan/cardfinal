package thesac.server.du_lieu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Phien sac. Gia va % giam chot luc tao. Ma phien ngau nhien 63 bit (khong tang dan). */
@Entity
@Table(name = "phien_sac")
public class PhienSac {
    @Id
    @Column(name = "ma_phien")
    private Long maPhien;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ma_the", length = 12, nullable = false)
    private String maThe;

    @Column(name = "ma_tram", nullable = false)
    private int maTram;

    @Column(name = "gia_kwh", nullable = false)
    private long giaKwh;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "phan_tram_giam", nullable = false)
    private int phanTramGiam;

    @Column(name = "wh_cuoi", nullable = false)
    private long whCuoi;

    @Column(name = "so_tien")
    private Long soTien;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "trang_thai", length = 16, nullable = false)
    private TrangThaiPhien trangThai;

    @Column(name = "tao_luc", nullable = false)
    private LocalDateTime taoLuc;

    @Column(name = "ket_thuc_luc")
    private LocalDateTime ketThucLuc;

    public Long getMaPhien() { return maPhien; }
    public void setMaPhien(Long v) { maPhien = v; }
    public String getMaThe() { return maThe; }
    public void setMaThe(String v) { maThe = v; }
    public int getMaTram() { return maTram; }
    public void setMaTram(int v) { maTram = v; }
    public long getGiaKwh() { return giaKwh; }
    public void setGiaKwh(long v) { giaKwh = v; }
    public int getPhanTramGiam() { return phanTramGiam; }
    public void setPhanTramGiam(int v) { phanTramGiam = v; }
    public long getWhCuoi() { return whCuoi; }
    public void setWhCuoi(long v) { whCuoi = v; }
    public Long getSoTien() { return soTien; }
    public void setSoTien(Long v) { soTien = v; }
    public TrangThaiPhien getTrangThai() { return trangThai; }
    public void setTrangThai(TrangThaiPhien v) { trangThai = v; }
    public LocalDateTime getTaoLuc() { return taoLuc; }
    public void setTaoLuc(LocalDateTime v) { taoLuc = v; }
    public LocalDateTime getKetThucLuc() { return ketThucLuc; }
    public void setKetThucLuc(LocalDateTime v) { ketThucLuc = v; }
}
