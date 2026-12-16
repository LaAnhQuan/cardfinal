-- Moc 3: tai khoan dang nhap va vai tro (TK tong muc 10).
-- Mat khau bam BCrypt; KHONG co tai khoan mau o day: admin dau tien tao luc khoi dong (KhoiTaoAdmin).
CREATE TABLE nguoi_dung (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    ten_dang_nhap VARCHAR(32)  NOT NULL,
    ho_ten        VARCHAR(64)  NOT NULL,
    mat_khau_bam  VARCHAR(100) NOT NULL,
    vai_tro       VARCHAR(16)  NOT NULL,  -- ADMIN, NHAN_VIEN, TRAM
    hoat_dong     BOOLEAN      NOT NULL DEFAULT TRUE,
    tao_luc       DATETIME(3)  NOT NULL,
    CONSTRAINT uq_nguoi_dung_ten UNIQUE (ten_dang_nhap)
) ENGINE = InnoDB;
