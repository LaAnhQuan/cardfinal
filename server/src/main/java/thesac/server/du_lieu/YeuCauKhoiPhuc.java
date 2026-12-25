package thesac.server.du_lieu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Yeu cau khoi phuc the khi chu the quen PIN. Trang thai: CHO_DUYET, DA_DUYET, TU_CHOI, DA_XONG. */
@Entity
@Table(name = "yeu_cau_khoi_phuc")
public class YeuCauKhoiPhuc {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ma_the", length = 12, nullable = false)
    private String maThe;

    @Column(name = "ly_do", length = 200, nullable = false)
    private String lyDo;

    @Column(name = "trang_thai", length = 12, nullable = false)
    private String trangThai;

    @Column(name = "nguoi_tao", length = 50, nullable = false)
    private String nguoiTao;

    @Column(name = "tao_luc", nullable = false)
    private LocalDateTime taoLuc;

    @Column(name = "nguoi_duyet", length = 50)
    private String nguoiDuyet;

    @Column(name = "duyet_luc")
    private LocalDateTime duyetLuc;

    @Column(name = "ghi_chu_duyet", length = 200)
    private String ghiChuDuyet;

    @Column(name = "nguoi_thuc_hien", length = 50)
    private String nguoiThucHien;

    @Column(name = "thuc_hien_luc")
    private LocalDateTime thucHienLuc;

    @Column(name = "so_lan_thuc_hien", nullable = false)
    private int soLanThucHien;

    @Column(name = "xong_luc")
    private LocalDateTime xongLuc;

    public Long getId() { return id; }
    public String getMaThe() { return maThe; }
    public void setMaThe(String v) { maThe = v; }
    public String getLyDo() { return lyDo; }
    public void setLyDo(String v) { lyDo = v; }
    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String v) { trangThai = v; }
    public String getNguoiTao() { return nguoiTao; }
    public void setNguoiTao(String v) { nguoiTao = v; }
    public LocalDateTime getTaoLuc() { return taoLuc; }
    public void setTaoLuc(LocalDateTime v) { taoLuc = v; }
    public String getNguoiDuyet() { return nguoiDuyet; }
    public void setNguoiDuyet(String v) { nguoiDuyet = v; }
    public LocalDateTime getDuyetLuc() { return duyetLuc; }
    public void setDuyetLuc(LocalDateTime v) { duyetLuc = v; }
    public String getGhiChuDuyet() { return ghiChuDuyet; }
    public void setGhiChuDuyet(String v) { ghiChuDuyet = v; }
    public String getNguoiThucHien() { return nguoiThucHien; }
    public void setNguoiThucHien(String v) { nguoiThucHien = v; }
    public LocalDateTime getThucHienLuc() { return thucHienLuc; }
    public void setThucHienLuc(LocalDateTime v) { thucHienLuc = v; }
    public int getSoLanThucHien() { return soLanThucHien; }
    public void setSoLanThucHien(int v) { soLanThucHien = v; }
    public LocalDateTime getXongLuc() { return xongLuc; }
    public void setXongLuc(LocalDateTime v) { xongLuc = v; }
}
