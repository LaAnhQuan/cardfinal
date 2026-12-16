package thesac.server.du_lieu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Ban sao ho so chu the (chua co anh). */
@Entity
@Table(name = "chu_the")
public class ChuThe {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ho_ten", length = 64, nullable = false)
    private String hoTen;

    @Column(name = "so_dien_thoai", length = 16)
    private String soDienThoai;

    @Column(name = "bien_so", length = 16)
    private String bienSo;

    @Column(name = "loai_xe", length = 16)
    private String loaiXe;

    @Column(name = "cong_sac", length = 16)
    private String congSac;

    public Long getId() { return id; }
    public String getHoTen() { return hoTen; }
    public void setHoTen(String v) { hoTen = v; }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String v) { soDienThoai = v; }
    public String getBienSo() { return bienSo; }
    public void setBienSo(String v) { bienSo = v; }
    public String getLoaiXe() { return loaiXe; }
    public void setLoaiXe(String v) { loaiXe = v; }
    public String getCongSac() { return congSac; }
    public void setCongSac(String v) { congSac = v; }
}
