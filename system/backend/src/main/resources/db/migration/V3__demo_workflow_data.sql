-- V3: Demo workflow data for tests (approval center, reports, etc.)

-- ========== 审批演示数据 ==========
INSERT IGNORE INTO approval_flows (id, business_type, business_id, title, description, requestor, status, current_step, total_steps, created_at, updated_at) VALUES
(1, 'CREDIT_APPLICATION', '1001', '大额赊销申请：郑州绿丰合作社', '客户ID 1001 申请赊销额度34800元，超出常规审批范围', 'sales01', 'PENDING', 0, 2, '2026-07-05 09:00:00', '2026-07-05 09:00:00'),
(2, 'PURCHASE_EXCEPTION', '2001', '大额采购审批：春耕尿素备货', '采购尿素500吨，总额56万元，需总经理审批', 'purchase01', 'PENDING', 0, 1, '2026-07-05 10:00:00', '2026-07-05 10:00:00'),
(3, 'CREDIT_APPLICATION', '1002', '赊销审批已通过：豫北种植大户王建国', '客户ID 1002 申请赊销15000元，已通过区域经理审批', 'sales01', 'APPROVED', 2, 2, '2026-07-04 08:00:00', '2026-07-04 14:00:00'),
(4, 'COST_ADJUST', '3001', '成本调整驳回：供应商临时加价', '供应商申请原材料价格上调15%，经审核驳回', 'purchase01', 'REJECTED', 1, 2, '2026-07-03 11:00:00', '2026-07-03 16:00:00');

INSERT IGNORE INTO approval_tasks (id, flow_id, approver, step_order, status, comment, created_at, decided_at) VALUES
(1, 1, 'boss', 1, 'PENDING', NULL, '2026-07-05 09:00:00', NULL),
(2, 1, 'admin', 2, 'WAITING', NULL, '2026-07-05 09:00:00', NULL),
(3, 2, 'boss', 1, 'PENDING', NULL, '2026-07-05 10:00:00', NULL),
(4, 3, 'boss', 1, 'APPROVED', '同意，风险可控', '2026-07-04 08:00:00', '2026-07-04 10:00:00'),
(5, 3, 'admin', 2, 'APPROVED', '通过', '2026-07-04 10:00:00', '2026-07-04 14:00:00'),
(6, 4, 'boss', 1, 'APPROVED', '建议审核', '2026-07-03 11:00:00', '2026-07-03 14:00:00'),
(7, 4, 'admin', 2, 'REJECTED', '加价理由不充分，驳回', '2026-07-03 14:00:00', '2026-07-03 16:00:00');

INSERT IGNORE INTO approval_actions (id, task_id, action, comment, operator, created_at) VALUES
(1, 4, 'APPROVE', '同意，风险可控', 'boss', '2026-07-04 10:00:00'),
(2, 5, 'APPROVE', '通过', 'admin', '2026-07-04 14:00:00'),
(3, 6, 'APPROVE', '建议审核', 'boss', '2026-07-03 14:00:00'),
(4, 7, 'REJECT', '加价理由不充分，驳回', 'admin', '2026-07-03 16:00:00');

-- ========== 审计日志演示数据 ==========
INSERT IGNORE INTO audit_logs (id, username, action, business_type, business_id, detail, ip_address, created_at) VALUES
(1001, 'sales01', 'CREATE', 'CREDIT_APPLICATION', '1001', '提交郑州绿丰合作社赊销审批34800元', '127.0.0.1', '2026-07-05 09:00:00'),
(1002, 'purchase01', 'CREATE', 'PURCHASE_ORDER', '2001', '提交56万元春耕采购审批', '127.0.0.1', '2026-07-05 10:00:00'),
(1003, 'admin', 'UPDATE', 'PRODUCT', '1', '更新产品库存信息', '127.0.0.1', '2026-07-04 15:00:00');

-- ========== 演示销售订单 (ReportDownloadServiceContentTest) ==========
INSERT IGNORE INTO sales_orders (id, order_no, customer_id, sales_person, order_date, total_amount, discount_amount, final_amount, payment_method, is_credit, status) VALUES
(100, 'SO-DEMO-9001', 1, 'sales01', '2026-07-01 08:00:00', 34800.00, 0.00, 34800.00, 'CREDIT', TRUE, 'COMPLETED');

INSERT IGNORE INTO sales_order_items (id, order_id, product_id, batch_id, quantity, unit_price, subtotal) VALUES
(100, 100, 1, 1, 100, 348.00, 34800.00);

-- ========== 演示应收 (逾期应收ID 9002) ==========
INSERT IGNORE INTO accounts_receivable (id, customer_id, order_id, total_amount, paid_amount, balance, due_date, aging_days, status, freeze_credit) VALUES
(9002, 3, 100, 50000.00, 0.00, 50000.00, '2026-06-01', 35, 'OVERDUE', TRUE);

-- ========== 通知演示数据 ==========
INSERT IGNORE INTO notifications (id, user_id, title, content, type, is_read, business_type, business_id, created_at) VALUES
(10, 7, '新审批待处理', '大额赊销申请等待您审批', 'APP', FALSE, 'APPROVAL', '1', '2026-07-05 09:00:00'),
(11, 7, '新审批待处理', '大额采购审批等待您审批', 'APP', FALSE, 'APPROVAL', '2', '2026-07-05 10:00:00'),
(12, 3, '赊销审批结果', '您的赊销申请已通过', 'APP', FALSE, 'CREDIT', '1002', '2026-07-04 14:00:00');
