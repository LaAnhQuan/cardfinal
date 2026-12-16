# Data model: mốc 3 – bước 1

Số nhiều byte trên thẻ và trong biên nhận: **big-endian, không dấu**.

## 1. Trên thẻ (lớp `Vi`, bộ nhớ lâu dài)

| Trường | Kiểu | Giá trị ban đầu (sau ISSUE) | Đổi bởi |
|---|---|---|---|
| `soDu` | byte[4] | 0 | TOPUP (+), END_SESSION (−) |
| `tongChi` | byte[4] | 0 | END_SESSION (+) |
| `hang` | byte | 0 (Standard) | END_SESSION (chỉ tăng) |
| `counter` | byte[4] | 0 | TOPUP, END_SESSION (+1) |
| `maLenhCuoi` | byte[8] | 0 | TOPUP |
| `coPhien` | byte | 0 | BEGIN_SESSION (1), END_SESSION (0) |
| `maPhien` | byte[8] | 0 | BEGIN_SESSION |
| `maTram` | byte[4] | 0 | BEGIN_SESSION |
| `tgBatDau` | byte[4] | 0 | BEGIN_SESSION |
| `maPhienCuoi` | byte[8] | 0 | END_SESSION (= mã phiên vừa đóng) |
| `bienNhan` | byte[46] | 0 | TOPUP, END_SESSION |
| `chuKy` | byte[128] | 0 | bước 2 (bước 1 luôn 0) |

RAM tạm (`CLEAR_ON_DESELECT`, 64 byte): `[0..46)` biên nhận mới, `[46..50)` số dư mới, `[50..54)` tổng chi mới.

**Ngưỡng hạng**: tổng chi ≥ 5.000.000 → 2 (Gold); ≥ 2.000.000 → 1 (Silver); hạng mới = max(hạng cũ, hạng theo
tổng chi).

**Trạng thái phiên trên thẻ**

```
không phiên (coPhien=0) --BEGIN_SESSION--> có phiên (coPhien=1)
có phiên --END_SESSION(mã đúng)--> không phiên, maPhienCuoi = mã đó
```

## 2. Biên nhận (46 byte)

| Vị trí | Byte | Trường | Nạp (`01`) | Sạc (`02`) |
|---|---|---|---|---|
| 0 | 1 | phiên bản | `01` | `01` |
| 1 | 1 | loại | `01` | `02` |
| 2 | 8 | mã thẻ (ASCII) | | |
| 10 | 4 | counter (sau tăng) | | |
| 14 | 8 | mã tham chiếu | mã lệnh nạp | mã phiên |
| 22 | 4 | mã trạm | 0 | mã trạm trên thẻ |
| 26 | 4 | số tiền | số tiền nạp | tiền đã trừ |
| 30 | 4 | Wh | 0 | Wh |
| 34 | 4 | số dư sau | | |
| 38 | 4 | tổng chi tiêu sau | | |
| 42 | 4 | thời điểm (giây Unix) | | |

`GET_LAST_RECEIPT`, `TOPUP`, `END_SESSION` trả 174 byte = 46 byte này + 128 byte chữ ký (bước 1: toàn 0).

## 3. MySQL (`the_sac_xe_dien`, `utf8mb4`)

Tiền và Wh: `BIGINT`. Thời gian: `DATETIME(3)` (server) hoặc `BIGINT` giây Unix (lấy từ biên nhận).

### `chu_the`
| Cột | Kiểu | Ghi chú |
|---|---|---|
| id | BIGINT PK AUTO_INCREMENT | |
| ho_ten | VARCHAR(64) NOT NULL | |
| so_dien_thoai, bien_so, loai_xe, cong_sac | VARCHAR(16) | |

### `the`
| Cột | Kiểu | Ghi chú |
|---|---|---|
| ma_the | CHAR(8) PK | `EV` + 6 số |
| chu_the_id | BIGINT FK → chu_the | |
| khoa_cong_khai | VARBINARY(128) NOT NULL | |
| trang_thai | VARCHAR(16) | `HOAT_DONG` (bước 1 chỉ dùng giá trị này) |
| so_du, tong_chi | BIGINT NOT NULL DEFAULT 0 | theo biên nhận mới nhất |
| hang | TINYINT NOT NULL DEFAULT 0 | server tự tính từ `tong_chi` |
| counter_cuoi | BIGINT NOT NULL DEFAULT 0 | |
| tao_luc | DATETIME(3) | |

### `tram`
| Cột | Kiểu |
|---|---|
| ma_tram | INT PK |
| ten | VARCHAR(64) |
| loai_cong | VARCHAR(16) |
| cong_suat_toi_da_w | INT |

### `bang_gia`
| Cột | Kiểu | Ghi chú |
|---|---|---|
| id | BIGINT PK AUTO_INCREMENT | |
| loai_cong | VARCHAR(16) | |
| gia_kwh | BIGINT | đ/kWh |
| hieu_luc_tu | DATETIME(3) | dòng mới nhất ≤ lúc tạo phiên |

### `phien_sac`
| Cột | Kiểu | Ghi chú |
|---|---|---|
| ma_phien | BIGINT PK | ngẫu nhiên 63 bit |
| ma_the | CHAR(8) FK | |
| ma_tram | INT FK | |
| gia_kwh, phan_tram_giam | BIGINT, TINYINT | chốt lúc tạo |
| wh_cuoi | BIGINT DEFAULT 0 | tiến độ mới nhất |
| so_tien | BIGINT NULL | số tiền cuối server tính |
| trang_thai | VARCHAR(16) | xem dưới |
| tao_luc, ket_thuc_luc | DATETIME(3) | |

```
TAO --/bat-dau--> DANG_SAC --/ket-thuc--> CHO_BIEN_NHAN --biên nhận--> KET_THUC
TAO --/ket-thuc--> CHO_BIEN_NHAN          (phiên dở: thẻ đã bắt đầu nhưng web chưa báo)
TAO --/huy--> HUY
HUY --biên nhận đến sau--> KET_THUC (biên nhận CAN_XEM)
```

### `lenh_nap`
| Cột | Kiểu | Ghi chú |
|---|---|---|
| ma_lenh | BIGINT PK AUTO_INCREMENT | tăng dần ⇒ tăng trên từng thẻ |
| ma_the | CHAR(8) FK | |
| so_tien | BIGINT | > 0 |
| hinh_thuc | VARCHAR(8) | `TIEN_MAT`, `QR` |
| trang_thai | VARCHAR(8) | `TAO` → `DA_NAP` / `HUY`; `HUY` + biên nhận đến sau → `DA_NAP` (CAN_XEM) |
| tao_luc | DATETIME(3) | |

### `bien_nhan`
| Cột | Kiểu | Ghi chú |
|---|---|---|
| id | BIGINT PK AUTO_INCREMENT | |
| ma_the | CHAR(8) FK | |
| counter | BIGINT | UNIQUE(ma_the, counter) |
| loai | TINYINT | 1 nạp, 2 sạc |
| ma_tham_chieu | BIGINT | |
| ma_tram | INT | |
| so_tien, wh, so_du_sau, tong_chi_sau | BIGINT | |
| thoi_diem | BIGINT | giây Unix trên biên nhận |
| du_lieu_goc | VARBINARY(46) | để so trùng từng byte |
| chu_ky | VARBINARY(128) NULL | bước 1 NULL |
| ket_qua | VARCHAR(8) | `HOP_LE`, `CAN_XEM` (`DA_NHAN` chỉ là câu trả lời, không lưu dòng mới) |
| ghi_chu | VARCHAR(255) | lý do CAN_XEM, counter thiếu |
| nhan_luc | DATETIME(3) | |

## 4. Quy tắc kiểm tra (tóm tắt, chi tiết ở contracts)

- Thẻ: số dư ≤ 50.000.000; không âm; mã lệnh tăng dần; mã phiên ≠ 0 và ≠ mã phiên vừa đóng.
- Server: số tiền nạp > 0 và số dư server + số tiền ≤ 50.000.000; tạo phiên khi số dư server ≥ 50.000;
  `wh` tiến độ không giảm; số tiền cuối = min(công thức, số dư server).
