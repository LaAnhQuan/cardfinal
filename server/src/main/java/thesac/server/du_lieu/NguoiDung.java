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

/** Tai khoan dang nhap server (nhan vien quay, may tram, admin, chu the). Khong lien quan PIN the. */
@Entity
@Table(name = "nguoi_dung")
public class NguoiDung {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ten_dang_nhap", nullable = false, length = 32)
    private String tenDangNhap;

    @Column(name = "ho_ten", nullable = false, length = 64)
    private String hoTen;

    @Column(name = "mat_khau_bam", nullable = false, length = 100)
    private String matKhauBam;

    @Enumerated(EnumType.STRING)
    @Column(name = "vai_tro", nullable = false, length = 16)
    private VaiTro vaiTro;

    @Column(name = "hoat_dong", nullable = false)
    private boolean hoatDong = true;

    @Column(name = "tao_luc", nullable = false)
    private LocalDateTime taoLuc;

    /** Chi tai khoan CHU_THE: ho so chu the gan voi tai khoan. */
    @Column(name = "chu_the_id")
    private Long chuTheId;

    public Long getId() { return id; }
    public String getTenDangNhap() { return tenDangNhap; }
    public void setTenDangNhap(String v) { tenDangNhap = v; }
    public String getHoTen() { return hoTen; }
    public void setHoTen(String v) { hoTen = v; }
    public String getMatKhauBam() { return matKhauBam; }
    public void setMatKhauBam(String v) { matKhauBam = v; }
    public VaiTro getVaiTro() { return vaiTro; }
    public void setVaiTro(VaiTro v) { vaiTro = v; }
    public boolean isHoatDong() { return hoatDong; }
    public void setHoatDong(boolean v) { hoatDong = v; }
    public LocalDateTime getTaoLuc() { return taoLuc; }
    public void setTaoLuc(LocalDateTime v) { taoLuc = v; }
    public Long getChuTheId() { return chuTheId; }
    public void setChuTheId(Long v) { chuTheId = v; }
}
