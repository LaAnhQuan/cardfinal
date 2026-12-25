-- Ma the 12 chu so theo tinh (gop y hop 16/12): TTT tinh (ma tinh tren CCCD) | NN nam | SSSSSS so thu tu | K Luhn.
-- Cot ma_the CHAR(8) -> CHAR(12) o moi bang. Tam tat kiem khoa ngoai de doi cung luc ca hai dau.
SET FOREIGN_KEY_CHECKS = 0;
ALTER TABLE the               MODIFY ma_the CHAR(12) NOT NULL;
ALTER TABLE phien_sac         MODIFY ma_the CHAR(12) NOT NULL;
ALTER TABLE lenh_nap          MODIFY ma_the CHAR(12) NOT NULL;
ALTER TABLE bien_nhan         MODIFY ma_the CHAR(12) NOT NULL;
ALTER TABLE bien_nhan         MODIFY du_lieu_goc VARBINARY(50) NOT NULL;   -- bien nhan phien ban 2: 50 byte
ALTER TABLE thach_thuc        MODIFY ma_the CHAR(12) NOT NULL;
ALTER TABLE yeu_cau_khoi_phuc MODIFY ma_the CHAR(12) NOT NULL;
ALTER TABLE nhat_ky           MODIFY ma_the CHAR(12) NULL;
SET FOREIGN_KEY_CHECKS = 1;

-- 34 tinh, thanh sau sap nhap 2025. Ma = ma tinh tren CCCD cua tinh giu ten.
CREATE TABLE tinh (
    ma_tinh CHAR(3)     NOT NULL,
    ten     VARCHAR(40) NOT NULL,
    PRIMARY KEY (ma_tinh)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

INSERT INTO tinh (ma_tinh, ten) VALUES
    ('001', 'Hà Nội'), ('004', 'Cao Bằng'), ('008', 'Tuyên Quang'), ('010', 'Lào Cai'), ('011', 'Điện Biên'),
    ('012', 'Lai Châu'), ('014', 'Sơn La'), ('019', 'Thái Nguyên'), ('020', 'Lạng Sơn'), ('022', 'Quảng Ninh'),
    ('024', 'Bắc Ninh'), ('025', 'Phú Thọ'), ('031', 'Hải Phòng'), ('033', 'Hưng Yên'), ('037', 'Ninh Bình'),
    ('038', 'Thanh Hóa'), ('040', 'Nghệ An'), ('042', 'Hà Tĩnh'), ('044', 'Quảng Trị'), ('046', 'Huế'),
    ('048', 'Đà Nẵng'), ('051', 'Quảng Ngãi'), ('052', 'Gia Lai'), ('056', 'Khánh Hòa'), ('066', 'Đắk Lắk'),
    ('068', 'Lâm Đồng'), ('072', 'Tây Ninh'), ('075', 'Đồng Nai'), ('079', 'TP. Hồ Chí Minh'), ('086', 'Vĩnh Long'),
    ('087', 'Đồng Tháp'), ('089', 'An Giang'), ('092', 'Cần Thơ'), ('096', 'Cà Mau');

-- Bo dem so thu tu theo (tinh, nam): server cap ma, khoa dong khi cap -> khong trung.
CREATE TABLE cap_ma_the (
    ma_tinh CHAR(3) NOT NULL,
    nam     CHAR(2) NOT NULL,
    so_cuoi INT     NOT NULL,
    PRIMARY KEY (ma_tinh, nam),
    CONSTRAINT fk_cap_ma_tinh FOREIGN KEY (ma_tinh) REFERENCES tinh (ma_tinh)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
