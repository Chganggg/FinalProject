-- Update users for testing
USE agri_manage;

-- Update admin password to 123456
UPDATE users SET password = '$2a$10$RxVH/z/rs3OXd4sNKuqGnucUrxiTYCyqp6Vn7iMZUTpby4xKwRU5W' WHERE username = 'admin';

-- Rename existing users and update passwords
UPDATE users SET username = 'boss', password = '$2a$10$RxVH/z/rs3OXd4sNKuqGnucUrxiTYCyqp6Vn7iMZUTpby4xKwRU5W', real_name = '周老板' WHERE id = 7;
UPDATE users SET username = 'sales01', password = '$2a$10$RxVH/z/rs3OXd4sNKuqGnucUrxiTYCyqp6Vn7iMZUTpby4xKwRU5W', real_name = '王业务' WHERE id = 2;
UPDATE users SET username = 'whmanager', password = '$2a$10$RxVH/z/rs3OXd4sNKuqGnucUrxiTYCyqp6Vn7iMZUTpby4xKwRU5W', real_name = '刘库管' WHERE id = 4;
UPDATE users SET username = 'purchase01', password = '$2a$10$RxVH/z/rs3OXd4sNKuqGnucUrxiTYCyqp6Vn7iMZUTpby4xKwRU5W', real_name = '赵采购' WHERE id = 5;
UPDATE users SET username = 'finance01', password = '$2a$10$RxVH/z/rs3OXd4sNKuqGnucUrxiTYCyqp6Vn7iMZUTpby4xKwRU5W', real_name = '钱财务' WHERE id = 6;

-- Remove duplicate salesman
DELETE FROM user_roles WHERE user_id = 3;
DELETE FROM users WHERE id = 3;

-- Fix roles
DELETE FROM user_roles WHERE user_id IN (2, 4, 5, 6, 7);
INSERT INTO user_roles (user_id, role_id) VALUES (7, 2), (2, 4), (4, 5), (5, 6), (6, 7);

SELECT id, username, real_name FROM users ORDER BY id;
