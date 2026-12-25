-- Quen PIN (hop 16/12 muc 8): nhan vien tao yeu cau, admin KHAC duyet, nhan vien thuc hien voi the tai quay.
-- Server mo ban du phong K (nam TREN THE) bang khoa rieng server, ma lai K cho the, ky. Server khong nhan PIN.
CREATE TABLE yeu_cau_khoi_phuc (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    ma_the           CHAR(8)      NOT NULL,
    ly_do            VARCHAR(200) NOT NULL,
    trang_thai       VARCHAR(12)  NOT NULL,   -- CHO_DUYET / DA_DUYET / TU_CHOI / DA_XONG
    nguoi_tao        VARCHAR(50)  NOT NULL,
    tao_luc          DATETIME(3)  NOT NULL,
    nguoi_duyet      VARCHAR(50)  NULL,
    duyet_luc        DATETIME(3)  NULL,
    ghi_chu_duyet    VARCHAR(200) NULL,
    nguoi_thuc_hien  VARCHAR(50)  NULL,
    thuc_hien_luc    DATETIME(3)  NULL,       -- lan cuoi server mo ban du phong
    so_lan_thuc_hien INT          NOT NULL DEFAULT 0,
    xong_luc         DATETIME(3)  NULL,
    PRIMARY KEY (id),
    INDEX ix_khoi_phuc_the (ma_the, trang_thai),
    CONSTRAINT fk_khoi_phuc_the FOREIGN KEY (ma_the) REFERENCES the (ma_the)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
