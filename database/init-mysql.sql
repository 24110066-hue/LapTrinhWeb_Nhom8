CREATE DATABASE IF NOT EXISTS pcstore CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'pcstore'@'localhost' IDENTIFIED BY 'pcstore_dev';
GRANT ALL PRIVILEGES ON pcstore.* TO 'pcstore'@'localhost';
