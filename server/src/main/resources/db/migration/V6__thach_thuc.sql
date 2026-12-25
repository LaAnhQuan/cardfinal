-- Xac thuc the bang challenge-response (hop 16/12): server sinh so ngau nhien R, the ky bang khoa rieng,
-- server kiem bang the.khoa_cong_khai. Moi challenge co han va chi dung MOT lan (chong phat lai chu ky cu).
CREATE TABLE thach_thuc (
    id       BIGINT      NOT NULL AUTO_INCREMENT,
    ma_the   CHAR(8)     NOT NULL,
    gia_tri  BINARY(16)  NOT NULL,          -- R
    het_han  DATETIME(3) NOT NULL,
    da_dung  BOOLEAN     NOT NULL DEFAULT FALSE,
    ket_qua  VARCHAR(8)  NULL,              -- THAT / SAI / HET_HAN (sau khi kiem)
    tao_luc  DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    INDEX ix_thach_thuc_the (ma_the, tao_luc),
    CONSTRAINT fk_thach_thuc_the FOREIGN KEY (ma_the) REFERENCES the (ma_the)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
