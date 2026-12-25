-- Vai tro CHU_THE: tai khoan dang nhap cua chu the, gan voi ho so chu_the (moi ho so toi da mot tai khoan).
-- Tai khoan nhan vien / tram / admin de chu_the_id = NULL.
ALTER TABLE nguoi_dung
    ADD COLUMN chu_the_id BIGINT NULL,
    ADD CONSTRAINT uq_nguoi_dung_chu_the UNIQUE (chu_the_id),
    ADD CONSTRAINT fk_nguoi_dung_chu_the FOREIGN KEY (chu_the_id) REFERENCES chu_the (id);
-- the.trang_thai them gia tri BAO_MAT (chu the bao mat the): cot VARCHAR(16) san co, khong doi cau truc.
