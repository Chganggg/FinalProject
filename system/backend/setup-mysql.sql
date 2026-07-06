-- ============================================
-- AgriManage MySQL 初始化脚本
-- 用法：
--   mysql -u root -p < setup-mysql.sql
-- ============================================

CREATE DATABASE IF NOT EXISTS agri_manage
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- 创建应用用户，生产环境请改成更强的密码。
CREATE USER IF NOT EXISTS 'agri'@'localhost' IDENTIFIED BY 'agri123456';
CREATE USER IF NOT EXISTS 'agri'@'%' IDENTIFIED BY 'agri123456';

GRANT ALL PRIVILEGES ON agri_manage.* TO 'agri'@'localhost';
GRANT ALL PRIVILEGES ON agri_manage.* TO 'agri'@'%';
FLUSH PRIVILEGES;

SELECT 'agri_manage 数据库创建成功' AS result;
