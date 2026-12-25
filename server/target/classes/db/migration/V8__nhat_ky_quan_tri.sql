-- Nhat ky thao tac (yeu cau "khong duoc chinh sua"): chi THEM, khong co API sua/xoa.
-- Moi dong luu hash = SHA-256(hash dong truoc | noi dung dong nay): ai sua/xoa thang trong CSDL thi
-- GET /api/nhat-ky/kiem phat hien (chuoi hash dut). nhat_ky_dau giu hash dong cuoi (phat hien xoa duoi bang)
-- va la "khoa" de cac lan ghi dong thoi xep hang (SELECT ... FOR UPDATE).
CREATE TABLE nhat_ky (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    luc        DATETIME(3)  NOT NULL,
    loai       VARCHAR(20)  NOT NULL,
    ma_the     CHAR(8)      NULL,
    nguoi      VARCHAR(50)  NOT NULL,
    noi_dung   VARCHAR(500) NOT NULL,
    hash_truoc CHAR(64)     NOT NULL,
    hash       CHAR(64)     NOT NULL,
    PRIMARY KEY (id),
    INDEX ix_nhat_ky_the (ma_the, id),
    INDEX ix_nhat_ky_loai (loai, id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE nhat_ky_dau (
    id        TINYINT  NOT NULL,
    hash_cuoi CHAR(64) NOT NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
INSERT INTO nhat_ky_dau (id, hash_cuoi) VALUES (1, REPEAT('0', 64));

-- Danh sach den: admin khoa the (trang thai KHOA) kem ly do
ALTER TABLE the ADD COLUMN ly_do_khoa VARCHAR(200) NULL;

-- Admin tam ngung tram
ALTER TABLE tram ADD COLUMN hoat_dong BOOLEAN NOT NULL DEFAULT TRUE;
