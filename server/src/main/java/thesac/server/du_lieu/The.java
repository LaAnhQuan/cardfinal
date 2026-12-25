package thesac.server.du_lieu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** The da phat hanh. So du, tong chi, hang, counter theo bien nhan moi nhat server da nhan. */
@Entity
@Table(name = "the")
public class The {
    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ma_the", length = 12)
    private String maThe;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chu_the_id", nullable = false)
    private ChuThe chuThe;

    @Column(name = "khoa_cong_khai", length = 128, nullable = false)
    private byte[] khoaCongKhai;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "trang_thai", length = 16, nullable = false)
    private TrangThaiThe trangThai = TrangThaiThe.HOAT_DONG;

    @Column(name = "so_du", nullable = false)
    private long soDu;

    @Column(name = "tong_chi", nullable = false)
    private long tongChi;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "hang", nullable = false)
    private int hang;

    @Column(name = "counter_cuoi", nullable = false)
    private long counterCuoi;

    @Column(name = "tao_luc", nullable = false)
    private LocalDateTime taoLuc;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "cap_lai_tu", length = 12)
    private String capLaiTu;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "cap_lai_sang", length = 12)
    private String capLaiSang;

    /** Ly do admin khoa the (danh sach den); null khi khong bi khoa. */
    @Column(name = "ly_do_khoa", length = 200)
    private String lyDoKhoa;

    public String getMaThe() { return maThe; }
    public void setMaThe(String v) { maThe = v; }
    public ChuThe getChuThe() { return chuThe; }
    public void setChuThe(ChuThe v) { chuThe = v; }
    public byte[] getKhoaCongKhai() { return khoaCongKhai; }
    public void setKhoaCongKhai(byte[] v) { khoaCongKhai = v; }
    public TrangThaiThe getTrangThai() { return trangThai; }
    public void setTrangThai(TrangThaiThe v) { trangThai = v; }
    public long getSoDu() { return soDu; }
    public void setSoDu(long v) { soDu = v; }
    public long getTongChi() { return tongChi; }
    public void setTongChi(long v) { tongChi = v; }
    public int getHang() { return hang; }
    public void setHang(int v) { hang = v; }
    public long getCounterCuoi() { return counterCuoi; }
    public void setCounterCuoi(long v) { counterCuoi = v; }
    public LocalDateTime getTaoLuc() { return taoLuc; }
    public String getLyDoKhoa() { return lyDoKhoa; }
    public String getCapLaiTu() { return capLaiTu; }
    public void setCapLaiTu(String v) { capLaiTu = v; }
    public String getCapLaiSang() { return capLaiSang; }
    public void setCapLaiSang(String v) { capLaiSang = v; }
    public void setLyDoKhoa(String v) { lyDoKhoa = v; }
    public void setTaoLuc(LocalDateTime v) { taoLuc = v; }
}
