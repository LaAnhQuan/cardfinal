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

/** Bien nhan the gui len (46 byte da tach + ban goc de so trung tung byte). UNIQUE(ma_the, counter). */
@Entity
@Table(name = "bien_nhan")
public class BienNhan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ma_the", length = 12, nullable = false)
    private String maThe;

    @Column(name = "counter", nullable = false)
    private long counter;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "loai", nullable = false)
    private int loai;

    @Column(name = "ma_tham_chieu", nullable = false)
    private long maThamChieu;

    @Column(name = "ma_tram", nullable = false)
    private int maTram;

    @Column(name = "so_tien", nullable = false)
    private long soTien;

    @Column(name = "wh", nullable = false)
    private long wh;

    @Column(name = "so_du_sau", nullable = false)
    private long soDuSau;

    @Column(name = "tong_chi_sau", nullable = false)
    private long tongChiSau;

    @Column(name = "thoi_diem", nullable = false)
    private long thoiDiem;

    @Column(name = "du_lieu_goc", length = 50, nullable = false)
    private byte[] duLieuGoc;

    @Column(name = "chu_ky", length = 128)
    private byte[] chuKy;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "ket_qua", length = 8, nullable = false)
    private KetQuaDoiSoat ketQua;

    @Column(name = "ghi_chu", length = 255)
    private String ghiChu;

    @Column(name = "nhan_luc", nullable = false)
    private LocalDateTime nhanLuc;

    public Long getId() { return id; }
    public String getMaThe() { return maThe; }
    public void setMaThe(String v) { maThe = v; }
    public long getCounter() { return counter; }
    public void setCounter(long v) { counter = v; }
    public int getLoai() { return loai; }
    public void setLoai(int v) { loai = v; }
    public long getMaThamChieu() { return maThamChieu; }
    public void setMaThamChieu(long v) { maThamChieu = v; }
    public int getMaTram() { return maTram; }
    public void setMaTram(int v) { maTram = v; }
    public long getSoTien() { return soTien; }
    public void setSoTien(long v) { soTien = v; }
    public long getWh() { return wh; }
    public void setWh(long v) { wh = v; }
    public long getSoDuSau() { return soDuSau; }
    public void setSoDuSau(long v) { soDuSau = v; }
    public long getTongChiSau() { return tongChiSau; }
    public void setTongChiSau(long v) { tongChiSau = v; }
    public long getThoiDiem() { return thoiDiem; }
    public void setThoiDiem(long v) { thoiDiem = v; }
    public byte[] getDuLieuGoc() { return duLieuGoc; }
    public void setDuLieuGoc(byte[] v) { duLieuGoc = v; }
    public byte[] getChuKy() { return chuKy; }
    public void setChuKy(byte[] v) { chuKy = v; }
    public KetQuaDoiSoat getKetQua() { return ketQua; }
    public void setKetQua(KetQuaDoiSoat v) { ketQua = v; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String v) { ghiChu = v; }
    public LocalDateTime getNhanLuc() { return nhanLuc; }
    public void setNhanLuc(LocalDateTime v) { nhanLuc = v; }
}
