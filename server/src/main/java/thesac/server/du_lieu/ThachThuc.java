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

/** Mot challenge R gui cho the (xac thuc the). Dung mot lan, co han. */
@Entity
@Table(name = "thach_thuc")
public class ThachThuc {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ma_the", length = 12, nullable = false)
    private String maThe;

    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "gia_tri", length = 16, nullable = false)
    private byte[] giaTri;

    @Column(name = "het_han", nullable = false)
    private LocalDateTime hetHan;

    @Column(name = "da_dung", nullable = false)
    private boolean daDung;

    @Column(name = "ket_qua", length = 8)
    private String ketQua;

    @Column(name = "tao_luc", nullable = false)
    private LocalDateTime taoLuc;

    public Long getId() { return id; }
    public String getMaThe() { return maThe; }
    public void setMaThe(String v) { maThe = v; }
    public byte[] getGiaTri() { return giaTri; }
    public void setGiaTri(byte[] v) { giaTri = v; }
    public LocalDateTime getHetHan() { return hetHan; }
    public void setHetHan(LocalDateTime v) { hetHan = v; }
    public boolean isDaDung() { return daDung; }
    public void setDaDung(boolean v) { daDung = v; }
    public String getKetQua() { return ketQua; }
    public void setKetQua(String v) { ketQua = v; }
    public LocalDateTime getTaoLuc() { return taoLuc; }
    public void setTaoLuc(LocalDateTime v) { taoLuc = v; }
}
