-- V6: keep demo data persistent and normalize role access for manual testing.

DELETE FROM user_roles
WHERE user_id = (SELECT id FROM users WHERE username = 'boss')
  AND role_id = (SELECT id FROM roles WHERE name = 'ROLE_ADMIN');

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.name = 'ROLE_ADMIN'
WHERE u.username = 'admin'
  AND NOT EXISTS (
      SELECT 1 FROM user_roles existing
      WHERE existing.user_id = u.id AND existing.role_id = r.id
  );

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.name = 'ROLE_BOSS'
WHERE u.username = 'boss'
  AND NOT EXISTS (
      SELECT 1 FROM user_roles existing
      WHERE existing.user_id = u.id AND existing.role_id = r.id
  );

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.name = 'ROLE_SALESMAN'
WHERE u.username = 'sales01'
  AND NOT EXISTS (
      SELECT 1 FROM user_roles existing
      WHERE existing.user_id = u.id AND existing.role_id = r.id
  );

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.name = 'ROLE_WAREHOUSE'
WHERE u.username = 'whmanager'
  AND NOT EXISTS (
      SELECT 1 FROM user_roles existing
      WHERE existing.user_id = u.id AND existing.role_id = r.id
  );

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.name = 'ROLE_PURCHASE'
WHERE u.username = 'purchase01'
  AND NOT EXISTS (
      SELECT 1 FROM user_roles existing
      WHERE existing.user_id = u.id AND existing.role_id = r.id
  );

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.name = 'ROLE_FINANCE'
WHERE u.username = 'finance01'
  AND NOT EXISTS (
      SELECT 1 FROM user_roles existing
      WHERE existing.user_id = u.id AND existing.role_id = r.id
  );

INSERT IGNORE INTO audit_logs (id, username, action, business_type, business_id, detail, ip_address, created_at)
VALUES
(301, 'system', 'MIGRATE', 'ROLE_SEED', 'V6', '规范化演示账号角色：admin 全功能，boss 老板看板与审批，其他账号按部门展示', '127.0.0.1', '2026-07-06 17:00:00');
