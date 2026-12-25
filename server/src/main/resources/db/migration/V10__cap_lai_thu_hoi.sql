-- 7b: cap lai the (mat/hong) kem chuyen so du, thu hoi the de tai su dung.
-- Trang thai the them DA_CAP_LAI (the cu sau khi cap lai) va THU_HOI (the da xoa sach, ma the khong dung lai).
ALTER TABLE the ADD COLUMN cap_lai_tu   CHAR(12) NULL;   -- the moi: cap lai tu the nao
ALTER TABLE the ADD COLUMN cap_lai_sang CHAR(12) NULL;   -- the cu: da cap lai sang the nao

-- Lenh nap loai CHUYEN_THE: so du the cu nap vao the moi (thay TIEN_MAT / QR)
ALTER TABLE lenh_nap MODIFY hinh_thuc VARCHAR(16) NOT NULL;

CREATE TABLE yeu_cau_cap_lai (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    ma_the_cu      CHAR(12)     NOT NULL,
    ly_do          VARCHAR(200) NOT NULL,
    trang_thai     VARCHAR(10)  NOT NULL,   -- CHO_DUYET, DA_DUYET, TU_CHOI, DA_XONG
    nguoi_tao      VARCHAR(50)  NOT NULL,
    tao_luc        DATETIME(3)  NOT NULL,
    nguoi_duyet    VARCHAR(50)  NULL,
    duyet_luc      DATETIME(3)  NULL,
    ghi_chu_duyet  VARCHAR(200) NULL,
    so_du_chuyen   BIGINT       NULL,       -- chot luc duyet
    ma_the_moi     CHAR(12)     NULL,
    ma_lenh_chuyen BIGINT       NULL,
    xong_luc       DATETIME(3)  NULL,
    PRIMARY KEY (id),
    INDEX ix_cap_lai_the (ma_the_cu),
    CONSTRAINT fk_cap_lai_the FOREIGN KEY (ma_the_cu) REFERENCES the (ma_the)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
