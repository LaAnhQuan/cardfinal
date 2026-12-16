-- Dữ liệu mẫu: trạm 1 và bảng giá (giá mẫu, hiệu lực từ 2026-01-01).

INSERT INTO tram (ma_tram, ten, loai_cong, cong_suat_toi_da_w)
VALUES (1, 'Trạm sạc mẫu số 1', 'CCS2', 60000);

INSERT INTO bang_gia (loai_cong, gia_kwh, hieu_luc_tu) VALUES
    ('CCS2',  3858, '2026-01-01 00:00:00.000'),
    ('TYPE2', 3500, '2026-01-01 00:00:00.000');
