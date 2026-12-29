-- Isolation Database-per-Service pour store-service
-- Crée la base store_db et un utilisateur dédié sans droits sur les autres schémas.
CREATE DATABASE IF NOT EXISTS store_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'store_user'@'%' IDENTIFIED BY 'store_password';
GRANT ALL PRIVILEGES ON store_db.* TO 'store_user'@'%';
FLUSH PRIVILEGES;
