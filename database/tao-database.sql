-- Tạo database và tài khoản cho server thẻ sạc xe điện (mốc 3 – bước 1).
-- Chạy MỘT lần bằng root. Mật khẩu KHÔNG nằm trong file này: truyền qua biến @matkhau khi chạy.
--
-- PowerShell (không dùng được dấu "<"):
--   Get-Content -Raw -Encoding UTF8 database\tao-database.sql |
--     & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p "--init-command=SET @matkhau='mat-khau-cua-ban'"
--
-- Chạy lại nhiều lần được: database đã có thì giữ nguyên, tài khoản đã có thì chỉ đặt lại mật khẩu.

CREATE DATABASE IF NOT EXISTS the_sac_xe_dien
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS the_sac_xe_dien_test
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Quên đặt @matkhau thì @lenh là NULL, PREPARE báo lỗi và dừng ở đây (chưa tạo tài khoản).
SET @lenh = CONCAT('CREATE USER IF NOT EXISTS ''thesac_app''@''localhost'' IDENTIFIED BY ', QUOTE(@matkhau));
PREPARE lenh FROM @lenh;
EXECUTE lenh;
DEALLOCATE PREPARE lenh;

SET @lenh = CONCAT('ALTER USER ''thesac_app''@''localhost'' IDENTIFIED BY ', QUOTE(@matkhau));
PREPARE lenh FROM @lenh;
EXECUTE lenh;
DEALLOCATE PREPARE lenh;

SET @lenh = NULL;
SET @matkhau = NULL;

-- Toàn quyền trên đúng hai database này (Flyway cần tạo/xóa bảng; test cần "clean").
GRANT ALL PRIVILEGES ON the_sac_xe_dien.*      TO 'thesac_app'@'localhost';
GRANT ALL PRIVILEGES ON the_sac_xe_dien_test.* TO 'thesac_app'@'localhost';
FLUSH PRIVILEGES;

SHOW GRANTS FOR 'thesac_app'@'localhost';
