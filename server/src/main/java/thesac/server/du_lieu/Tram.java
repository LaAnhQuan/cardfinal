package thesac.server.du_lieu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tram sac (du lieu mau o V2). */
@Entity
@Table(name = "tram")
public class Tram {
    @Id
    @Column(name = "ma_tram")
    private Integer maTram;

    @Column(name = "ten", length = 64, nullable = false)
    private String ten;

    @Column(name = "loai_cong", length = 16, nullable = false)
    private String loaiCong;

    @Column(name = "cong_suat_toi_da_w", nullable = false)
    private int congSuatToiDaW;

    /** Admin tam ngung tram: khong tao phien moi. */
    @Column(name = "hoat_dong", nullable = false)
    private boolean hoatDong = true;

    public Integer getMaTram() { return maTram; }
    public void setMaTram(Integer v) { maTram = v; }
    public String getTen() { return ten; }
    public void setTen(String v) { ten = v; }
    public String getLoaiCong() { return loaiCong; }
    public void setLoaiCong(String v) { loaiCong = v; }
    public int getCongSuatToiDaW() { return congSuatToiDaW; }
    public boolean isHoatDong() { return hoatDong; }
    public void setHoatDong(boolean v) { hoatDong = v; }
    public void setCongSuatToiDaW(int v) { congSuatToiDaW = v; }
}
