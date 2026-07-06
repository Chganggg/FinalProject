-- V7: remove duplicate user-role links so JWT roles and UI role labels stay clean.

CREATE TEMPORARY TABLE user_role_keep AS
SELECT MIN(id) AS id
FROM user_roles
GROUP BY user_id, role_id;

DELETE FROM user_roles
WHERE id NOT IN (SELECT id FROM user_role_keep);

DROP TABLE user_role_keep;

INSERT IGNORE INTO audit_logs (id, username, action, business_type, business_id, detail, ip_address, created_at)
VALUES
(302, 'system', 'MIGRATE', 'ROLE_SEED', 'V7', '清理演示账号重复角色关联，保持登录角色与前端展示一致', '127.0.0.1', '2026-07-06 17:20:00');
