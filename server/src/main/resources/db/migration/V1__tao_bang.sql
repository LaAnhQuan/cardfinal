-- Mốc 3 – bước 1: 7 bảng (specs/002-vi-phien-sac/data-model.md mục 3).
-- Tiền và Wh: BIGINT. Thời gian server: DATETIME(3); thời điểm trên biên nhận: BIGINT giây Unix.

CREATE TABLE chu_the (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    ho_ten        VARCHAR(64) NOT NULL,
    so_dien_thoai VARCHAR(16),
    bien_so       VARCHAR(16),
    loai_xe       VARCHAR(16),
    cong_sac      VARCHAR(16),
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE the (
    ma_the         CHAR(8)        NOT NULL,
    chu_the_id     BIGINT         NOT NULL,
    khoa_cong_khai VARBINARY(128) NOT NULL,
    trang_thai     VARCHAR(16)    NOT NULL,
    so_du          BIGINT         NOT NULL DEFAULT 0,
    tong_chi       BIGINT         NOT NULL DEFAULT 0,
    hang           TINYINT        NOT NULL DEFAULT 0,
    counter_cuoi   BIGINT         NOT NULL DEFAULT 0,
    tao_luc        DATETIME(3)    NOT NULL,
    PRIMARY KEY (ma_the),
    CONSTRAINT fk_the_chu_the FOREIGN KEY (chu_the_id) REFERENCES chu_the (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE tram (
    ma_tram            INT         NOT NULL,
    ten                VARCHAR(64) NOT NULL,
    loai_cong          VARCHAR(16) NOT NULL,
    cong_suat_toi_da_w INT         NOT NULL,
    PRIMARY KEY (ma_tram)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE bang_gia (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    loai_cong   VARCHAR(16) NOT NULL,
    gia_kwh     BIGINT      NOT NULL,
    hieu_luc_tu DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    INDEX ix_bang_gia_loai_cong (loai_cong, hieu_luc_tu)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE phien_sac (
    ma_phien       BIGINT      NOT NULL,
    ma_the         CHAR(8)     NOT NULL,
    ma_tram        INT         NOT NULL,
    gia_kwh        BIGINT      NOT NULL,
    phan_tram_giam TINYINT     NOT NULL,
    wh_cuoi        BIGINT      NOT NULL DEFAULT 0,
    so_tien        BIGINT      NULL,
    trang_thai     VARCHAR(16) NOT NULL,
    tao_luc        DATETIME(3) NOT NULL,
    ket_thuc_luc   DATETIME(3) NULL,
    PRIMARY KEY (ma_phien),
    CONSTRAINT fk_phien_the  FOREIGN KEY (ma_the)  REFERENCES the (ma_the),
    CONSTRAINT fk_phien_tram FOREIGN KEY (ma_tram) REFERENCES tram (ma_tram)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE lenh_nap (
    ma_lenh    BIGINT      NOT NULL AUTO_INCREMENT,
    ma_the     CHAR(8)     NOT NULL,
    so_tien    BIGINT      NOT NULL,
    hinh_thuc  VARCHAR(8)  NOT NULL,
    trang_thai VARCHAR(8)  NOT NULL,
    tao_luc    DATETIME(3) NOT NULL,
    PRIMARY KEY (ma_lenh),
    CONSTRAINT fk_lenh_nap_the FOREIGN KEY (ma_the) REFERENCES the (ma_the)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE bien_nhan (
    id            BIGINT         NOT NULL AUTO_INCREMENT,
    ma_the        CHAR(8)        NOT NULL,
    counter       BIGINT         NOT NULL,
    loai          TINYINT        NOT NULL,
    ma_tham_chieu BIGINT         NOT NULL,
    ma_tram       INT            NOT NULL,
    so_tien       BIGINT         NOT NULL,
    wh            BIGINT         NOT NULL,
    so_du_sau     BIGINT         NOT NULL,
    tong_chi_sau  BIGINT         NOT NULL,
    thoi_diem     BIGINT         NOT NULL,
    du_lieu_goc   VARBINARY(46)  NOT NULL,
    chu_ky        VARBINARY(128) NULL,
    ket_qua       VARCHAR(8)     NOT NULL,
    ghi_chu       VARCHAR(255)   NULL,
    nhan_luc      DATETIME(3)    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_bien_nhan_the_counter UNIQUE (ma_the, counter),
    CONSTRAINT fk_bien_nhan_the FOREIGN KEY (ma_the) REFERENCES the (ma_the)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
