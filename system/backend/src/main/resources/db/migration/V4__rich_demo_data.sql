-- V4: Rich demo data for all modules

-- ========== 额外产品 ==========
INSERT IGNORE INTO products (id, name, code, category, specification, unit, toxicity_level, moisture_threshold, safety_stock, min_stock, max_stock, default_price, tax_rate, is_active) VALUES
(11, '有机肥 45%', 'FERT-ORG-001', 'FERTILIZER', '40kg/袋', '袋', 'NONE', 15.00, 150, 60, 1500, 95.00, 0.09, TRUE),
(12, '硫酸钾 50%', 'FERT-SOP-001', 'FERTILIZER', '50kg/袋', '袋', 'NONE', 8.00, 120, 50, 1200, 280.00, 0.09, TRUE),
(13, '草甘膦 41%', 'PEST-GLY-001', 'PESTICIDE', '1L/瓶', '瓶', 'HIGH', NULL, 60, 20, 600, 55.00, 0.09, TRUE),
(14, '高效氯氟氰菊酯 2.5%', 'PEST-CYH-001', 'PESTICIDE', '500ml/瓶', '瓶', 'MODERATE', NULL, 80, 30, 800, 42.00, 0.09, TRUE),
(15, '小麦种子 济麦22', 'SEED-WHT-001', 'SEED', '10kg/袋', '袋', 'NONE', NULL, 120, 50, 1200, 65.00, 0.09, TRUE);

-- ========== 额外客户 ==========
INSERT IGNORE INTO customers (id, name, contact_person, phone, address, region_id, customer_type, id_number) VALUES
(11, '豫东种粮大户赵德', '赵德', '13811110001', '商丘市睢阳区农牧路15号', 5, 'INDIVIDUAL', '411402199008080011'),
(12, '河南绿源植保公司', '周丽', '13811110002', '郑州市高新区科学大道66号', 2, 'COMPANY', NULL),
(13, '驻马店天中农资经营部', '马千里', '13811110003', '驻马店市驿城区中华路100号', 6, 'COMPANY', NULL),
(14, '洛阳惠农合作社', '杨树林', '13811110004', '洛阳市伊川县城关镇', 4, 'COOPERATIVE', '410304199105100014'),
(15, '新乡大丰收家庭农场', '陈建国', '13811110005', '新乡市原阳县太平镇', 2, 'INDIVIDUAL', '410702198706200015');

INSERT IGNORE INTO customer_credit_profiles (id, customer_id, credit_limit, available_credit, used_credit, credit_days, status, warning_threshold) VALUES
(11, 11, 60000.00, 40000.00, 20000.00, 60, 'NORMAL', 80),
(12, 12, 250000.00, 180000.00, 70000.00, 60, 'NORMAL', 80),
(13, 13, 120000.00, 100000.00, 20000.00, 60, 'NORMAL', 80),
(14, 14, 180000.00, 150000.00, 30000.00, 60, 'NORMAL', 80),
(15, 15, 45000.00, 45000.00, 0.00, 60, 'NORMAL', 80);

-- ========== 额外库存批次（不同效期） ==========
INSERT IGNORE INTO inventory_batches (id, product_id, warehouse_id, location_id, batch_no, production_date, expiry_date, quantity, available_quantity, locked_quantity, moisture_content, toxicity_level, supplier_id, unit_price, inspection_status, status) VALUES
(11, 11, 1, 1, 'O2026-001', '2026-05-01', '2027-05-01', 300, 300, 0, 12.0, 'NONE', 1, 90.00, 'PASSED', 'NORMAL'),
(12, 12, 1, 2, 'SOP2026-001', '2026-04-15', '2027-04-15', 200, 200, 0, 7.0, 'NONE', 2, 270.00, 'PASSED', 'NORMAL'),
(13, 13, 1, 4, 'G2026-001', '2026-02-01', '2026-08-01', 80, 80, 0, NULL, 'HIGH', 3, 52.00, 'PASSED', 'NORMAL'),
(14, 14, 1, 3, 'CYH2026-001', '2026-03-10', '2026-12-10', 120, 120, 0, NULL, 'MODERATE', 3, 40.00, 'PASSED', 'NORMAL'),
(15, 15, 2, 6, 'W2026-001', '2026-04-01', '2027-04-01', 250, 250, 0, NULL, 'NONE', 4, 62.00, 'PASSED', 'NORMAL');

-- ========== 入库记录 ==========
INSERT IGNORE INTO inventory_inbounds (id, inbound_no, supplier_id, warehouse_id, status, total_quantity, total_amount, inspector, inspected_at, confirmed_by, confirmed_at, created_at) VALUES
(2, 'IB20260615001', 2, 1, 'CONFIRMED', 500, 135000.00, '刘库管', '2026-06-15 14:00:00', '刘库管', '2026-06-15 16:00:00', '2026-06-15 10:00:00'),
(3, 'IB20260620001', 1, 2, 'CONFIRMED', 300, 72000.00, '马库管', '2026-06-20 11:00:00', '马库管', '2026-06-20 13:00:00', '2026-06-20 09:00:00'),
(4, 'IB20260701001', 3, 1, 'QUALITY_CHECK', 150, 7800.00, NULL, NULL, NULL, NULL, '2026-07-01 08:00:00');

INSERT IGNORE INTO inventory_inbound_items (id, inbound_id, product_id, batch_no, production_date, expiry_date, quantity, unit_price, moisture_content, location_id, toxicity_level) VALUES
(11, 2, 12, 'SOP2026-001', '2026-04-15', '2027-04-15', 200, 270.00, 7.0, 2, 'NONE'),
(12, 2, 11, 'O2026-001', '2026-05-01', '2027-05-01', 300, 90.00, 12.0, 1, 'NONE'),
(13, 3, 15, 'W2026-001', '2026-04-01', '2027-04-01', 250, 62.00, NULL, 6, 'NONE'),
(14, 4, 13, 'G2026-001', '2026-02-01', '2026-08-01', 80, 52.00, NULL, 4, 'HIGH'),
(15, 4, 14, 'CYH2026-001', '2026-03-10', '2026-12-10', 70, 40.00, NULL, 3, 'MODERATE');

-- ========== 出库记录 ==========
INSERT IGNORE INTO inventory_outbounds (id, outbound_no, order_id, warehouse_id, status, total_quantity, operator, created_at) VALUES
(2, 'OB20260701001', 1, 1, 'COMPLETED', 50, '刘库管', '2026-07-01 10:00:00'),
(3, 'OB20260702001', 3, 1, 'COMPLETED', 200, '刘库管', '2026-07-02 15:00:00'),
(4, 'OB20260703001', 5, 1, 'COMPLETED', 100, '刘库管', '2026-07-03 16:00:00');

-- ========== 盘点任务 ==========
INSERT IGNORE INTO inventory_check_tasks (id, task_no, warehouse_id, status, created_by, started_at, completed_at, created_at) VALUES
(1, 'CK20260701001', 1, 'COMPLETED', '刘库管', '2026-07-01 08:00:00', '2026-07-01 12:00:00', '2026-07-01 08:00:00'),
(2, 'CK20260705001', 2, 'IN_PROGRESS', '马库管', '2026-07-05 09:00:00', NULL, '2026-07-05 09:00:00');

INSERT IGNORE INTO inventory_check_results (id, task_id, product_id, batch_id, book_quantity, actual_quantity, difference, difference_reason, status) VALUES
(1, 1, 1, 1, 500, 498, 2, '运输损耗', 'APPROVED'),
(2, 1, 2, 3, 1000, 1000, 0, NULL, 'APPROVED'),
(3, 1, 5, 5, 200, 195, 5, '瓶装破损', 'APPROVED');

-- ========== 效期预警任务 ==========
INSERT IGNORE INTO inventory_expiry_tasks (id, batch_id, product_id, expiry_date, warning_level, action_type, status, created_at) VALUES
(1, 13, 13, '2026-08-01', '90_DAY', 'PROMOTION', 'PENDING', '2026-07-01 08:00:00'),
(2, 8, 8, '2027-01-20', '30_DAY', NULL, 'PENDING', '2026-06-15 08:00:00');

-- ========== 破损记录 ==========
INSERT IGNORE INTO inventory_damage_records (id, record_no, batch_id, product_id, quantity, damage_reason, photo_url, responsible_person, disposal_type, disposal_status, created_at) VALUES
(1, 'DM20260701001', 5, 5, 5, 'TRANSPORT', NULL, '刘库管', 'SCRAP', 'COMPLETED', '2026-07-01 14:00:00'),
(2, 'DM20260703001', 3, 2, 10, 'MOISTURE', NULL, '马库管', 'DISCOUNT_SALE', 'PENDING', '2026-07-03 10:00:00');

-- ========== 额外销售订单 ==========
INSERT IGNORE INTO sales_orders (id, order_no, customer_id, sales_person, order_date, total_amount, discount_amount, final_amount, payment_method, is_credit, status) VALUES
(11, 'SO20260705001', 11, 'sales01', '2026-07-05 08:30:00', 19000.00, 500.00, 18500.00, 'CREDIT', TRUE, 'CONFIRMED'),
(12, 'SO20260705002', 12, 'sales01', '2026-07-05 10:00:00', 42000.00, 0.00, 42000.00, 'BANK_TRANSFER', FALSE, 'CONFIRMED'),
(13, 'SO20260705003', 13, 'sales01', '2026-07-05 11:30:00', 16800.00, 0.00, 16800.00, 'CASH', FALSE, 'COMPLETED'),
(14, 'SO20260706001', 14, 'sales01', '2026-07-06 08:00:00', 33000.00, 1000.00, 32000.00, 'CREDIT', TRUE, 'PENDING'),
(15, 'SO20260706002', 15, 'sales01', '2026-07-06 09:00:00', 9750.00, 0.00, 9750.00, 'CASH', FALSE, 'DRAFT');

INSERT IGNORE INTO sales_order_items (id, order_id, product_id, batch_id, quantity, unit_price, subtotal) VALUES
(21, 11, 11, 11, 100, 95.00, 9500.00),
(22, 11, 12, 12, 50, 190.00, 9500.00),
(23, 12, 14, 14, 100, 42.00, 4200.00),
(24, 12, 13, 13, 50, 60.00, 3000.00),
(25, 12, 1, 1, 150, 232.00, 34800.00),
(26, 13, 15, 15, 100, 85.00, 8500.00),
(27, 13, 11, 11, 100, 83.00, 8300.00),
(28, 14, 12, 12, 100, 280.00, 28000.00),
(29, 14, 5, 5, 100, 50.00, 5000.00),
(30, 15, 15, 15, 150, 65.00, 9750.00);

-- ========== 赊销申请 ==========
INSERT IGNORE INTO sales_credit_applications (id, order_id, customer_id, credit_amount, credit_days, approved_by, approval_level, status, created_at) VALUES
(1, 1, 1, 10500.00, 60, NULL, 1, 'APPROVED', '2026-07-01 09:30:00'),
(2, 3, 3, 50000.00, 60, 'boss', 2, 'APPROVED', '2026-07-02 08:45:00'),
(3, 11, 11, 18500.00, 60, NULL, 1, 'PENDING', '2026-07-05 08:30:00'),
(4, 14, 14, 32000.00, 60, NULL, 2, 'PENDING', '2026-07-06 08:00:00');

-- ========== 退货记录 ==========
INSERT IGNORE INTO sales_returns (id, return_no, order_id, customer_id, return_reason, is_quality_issue, total_quantity, total_amount, warehouse_check_status, finance_settle_status, status, created_at) VALUES
(1, 'RT20260703001', 2, 2, 'QUALITY', TRUE, 20, 2400.00, 'PASSED', 'PENDING', 'PENDING', '2026-07-03 14:00:00'),
(2, 'RT20260704001', 3, 3, 'TRANSPORT_DAMAGE', FALSE, 10, 2600.00, 'PENDING', 'PENDING', 'PENDING', '2026-07-04 10:00:00');

INSERT IGNORE INTO sales_return_items (id, return_id, product_id, batch_id, quantity, unit_price, subtotal) VALUES
(1, 1, 2, 3, 20, 120.00, 2400.00),
(2, 2, 3, 4, 10, 260.00, 2600.00);

-- ========== 价格模拟记录 ==========
INSERT IGNORE INTO price_simulations (id, product_id, customer_id, base_price, customer_discount, quantity_discount, payment_discount, promotion_discount, final_price, created_at) VALUES
(1, 1, 11, 220.00, 0.0500, 0.0300, 0.0200, 0.0000, 198.00, '2026-07-05 08:00:00'),
(2, 12, 12, 280.00, 0.0500, 0.0500, 0.0100, 0.0200, 246.40, '2026-07-05 09:00:00');

-- ========== 应收（含逾期） ==========
INSERT IGNORE INTO accounts_receivable (id, customer_id, order_id, total_amount, paid_amount, balance, due_date, aging_days, status, freeze_credit) VALUES
(11, 11, 11, 18500.00, 5000.00, 13500.00, '2026-09-03', 0, 'NORMAL', FALSE),
(12, 14, 14, 32000.00, 0.00, 32000.00, '2026-09-04', 0, 'NORMAL', FALSE),
(13, 1, 1, 10500.00, 0.00, 10500.00, '2026-06-01', 35, 'OVERDUE', TRUE),
(14, 3, 3, 50000.00, 20000.00, 30000.00, '2026-07-15', 0, 'NORMAL', FALSE);

-- ========== 回款记录 ==========
INSERT IGNORE INTO payment_records (id, payment_no, receivable_id, amount, payment_method, payment_date, confirmed_by, confirmed_at, status, created_at) VALUES
(2, 'PAY20260705001', 11, 5000.00, 'BANK_TRANSFER', '2026-07-05 14:00:00', 'finance01', '2026-07-05 15:00:00', 'CONFIRMED', '2026-07-05 14:00:00'),
(3, 'PAY20260705002', 14, 20000.00, 'BANK_TRANSFER', '2026-07-05 16:00:00', 'finance01', '2026-07-05 17:00:00', 'CONFIRMED', '2026-07-05 16:00:00');

-- ========== 发票 ==========
INSERT IGNORE INTO invoice_records (id, invoice_no, order_id, supplier_id, invoice_type, amount, tax_amount, issue_date, certification_date, linked_purchase_id, link_date, created_at) VALUES
(1, 'INV-2026-07001', 1, 1, 'VAT', 11000.00, 990.00, '2026-07-01', '2026-07-02', NULL, NULL, '2026-07-01 10:00:00'),
(2, 'INV-2026-07002', 3, 2, 'VAT', 52000.00, 4680.00, '2026-07-02', NULL, NULL, NULL, '2026-07-02 10:00:00');

-- ========== 三单匹配 ==========
INSERT IGNORE INTO three_way_match_records (id, purchase_order_id, inbound_id, invoice_id, match_status, created_at) VALUES
(1, 1, 2, 1, 'MATCHED', '2026-07-02 14:00:00');

-- ========== 采购计划 ==========
INSERT IGNORE INTO purchase_plans (id, plan_no, title, season_type, plan_year, farming_start_date, plan_start_date, approval_deadline, total_amount, status, created_by) VALUES
(2, 'PP202607002', '2026年秋季农药采购计划', 'AUTUMN', 2026, '2026-10-01', '2026-07-05', '2026-09-01', 48500.00, 'SUBMITTED', 'purchase01');

INSERT IGNORE INTO purchase_plan_items (id, plan_id, product_id, planned_quantity, estimated_unit_price, estimated_total) VALUES
(11, 2, 13, 200, 52.00, 10400.00),
(12, 2, 14, 300, 40.00, 12000.00),
(13, 2, 6, 200, 65.00, 13000.00),
(14, 2, 7, 500, 26.00, 13000.00);

-- ========== 采购订单 ==========
INSERT IGNORE INTO purchase_orders (id, order_no, plan_id, supplier_id, warehouse_id, total_amount, status, created_by, created_at) VALUES
(2, 'PO20260705001', 2, 3, 1, 48500.00, 'SUBMITTED', 'purchase01', '2026-07-05 14:00:00');

INSERT IGNORE INTO purchase_order_items (id, order_id, product_id, quantity, unit_price, subtotal) VALUES
(11, 2, 13, 200, 52.00, 10400.00),
(12, 2, 14, 300, 40.00, 12000.00),
(13, 2, 6, 200, 65.00, 13000.00),
(14, 2, 7, 500, 26.00, 13000.00);

-- ========== 采购质检 ==========
INSERT IGNORE INTO purchase_inspections (id, inspection_no, order_id, batch_id, inspector, inspection_date, result, defect_quantity, defect_description, created_at) VALUES
(1, 'QI20260701001', 1, NULL, '刘库管', '2026-07-01', 'PASS', 0, NULL, '2026-07-01 16:00:00'),
(2, 'QI20260705001', 2, NULL, '刘库管', '2026-07-05', 'PENDING', 0, NULL, '2026-07-05 15:00:00');

-- ========== 报价记录 ==========
INSERT IGNORE INTO purchase_quote_records (id, order_id, supplier_id, product_id, quoted_price, historical_avg_price, price_diff_percent, is_lowest, created_at) VALUES
(1, 2, 3, 13, 52.00, 50.00, 4.00, TRUE, '2026-07-05 13:00:00'),
(2, 2, 1, 13, 55.00, 50.00, 10.00, FALSE, '2026-07-05 13:00:00');

-- ========== 返利 ==========
INSERT IGNORE INTO rebate_rules (id, supplier_id, product_id, rebate_type, rebate_rate, threshold_amount, effective_from, effective_to, is_active) VALUES
(1, 1, 1, 'ANNUAL', 0.0300, 100000.00, '2026-01-01', '2026-12-31', TRUE),
(2, 2, 2, 'ANNUAL', 0.0200, 50000.00, '2026-01-01', '2026-12-31', TRUE);

INSERT IGNORE INTO rebate_settlements (id, settlement_no, supplier_id, rule_id, calculated_amount, offset_ar_amount, net_amount, status, settled_at, created_at) VALUES
(1, 'RS20260701001', 1, 1, 3150.00, 0.00, 3150.00, 'PENDING', NULL, '2026-07-01 10:00:00');

-- ========== 补贴 ==========
INSERT IGNORE INTO subsidy_records (id, record_no, batch_no, invoice_no, order_no, policy_no, amount, customer_id, status, first_sign_by, second_sign_by, created_at) VALUES
(1, 'SUB20260701001', 'F2026-001', 'INV-2026-07001', 'SO20260701001', 'POLICY-2026-NY001', 1500.00, 1, 'COMPLETED', 'finance01', 'boss', '2026-07-01 10:00:00'),
(2, 'SUB20260705001', 'SOP2026-001', 'INV-2026-07002', 'SO20260702001', 'POLICY-2026-NY002', 3000.00, 3, 'PENDING_SECOND_SIGN', 'finance01', NULL, '2026-07-05 10:00:00');

-- ========== 成本调整 ==========
INSERT IGNORE INTO cost_adjustments (id, adjustment_no, batch_id, product_id, original_cost, adjusted_cost, difference, difference_percent, reason, approved_by, status, created_at) VALUES
(1, 'CA20260701001', 1, 1, 210.00, 215.00, 5.00, 2.38, '原材料涨价', 'boss', 'APPROVED', '2026-07-01 10:00:00'),
(2, 'CA20260705001', 12, 12, 270.00, 275.00, 5.00, 1.85, '运输成本增加', NULL, 'PENDING', '2026-07-05 10:00:00');

-- ========== 利润快照 ==========
INSERT IGNORE INTO profit_snapshots (id, snapshot_date, total_revenue, total_cost, gross_profit, with_subsidy_profit, without_subsidy_profit, created_at) VALUES
(1, '2026-06-30', 350000.00, 280000.00, 70000.00, 71500.00, 70000.00, '2026-07-01 00:00:00'),
(2, '2026-07-05', 163900.00, 128000.00, 35900.00, 37400.00, 35900.00, '2026-07-05 08:00:00');

-- ========== 看板快照 ==========
INSERT IGNORE INTO dashboard_snapshots (id, snapshot_time, daily_sales, daily_payments, daily_new_credit, inventory_capital, credit_ratio, created_at) VALUES
(1, '2026-07-05 08:00:00', 163900.00, 25000.00, 71001.00, 433150.00, 0.4330, '2026-07-05 08:00:00');

-- ========== 业绩KPI ==========
INSERT IGNORE INTO business_kpi_snapshots (id, snapshot_date, sales_person, sales_amount, payment_amount, credit_amount, region) VALUES
(1, '2026-07-05', 'sales01', 163900.00, 25000.00, 71001.00, '郑州'),
(2, '2026-06-30', 'sales01', 142000.00, 18000.00, 62000.00, '郑州'),
(3, '2026-06-23', 'sales01', 155000.00, 20000.00, 68000.00, '郑州');

-- ========== 风险预警 ==========
INSERT IGNORE INTO risk_warning_records (id, warning_type, business_id, warning_level, warning_message, is_resolved, created_at) VALUES
(1, 'CREDIT_RATIO', '2', 'WARNING', '客户 李丰收 赊销额度使用已达62.5%，接近预警线', FALSE, '2026-07-05 08:00:00'),
(2, 'INVENTORY_CAPITAL', '1', 'WARNING', '库存资金占用433,150元，占流动资金38%', FALSE, '2026-07-05 08:00:00'),
(3, 'BAD_DEBT', '1', 'DANGER', '客户 张大山 应收逾期35天，金额10,500元', FALSE, '2026-07-05 08:00:00');

-- ========== 信用解锁记录 ==========
INSERT IGNORE INTO credit_unlock_records (id, customer_id, unlocked_by, unlock_reason, second_auth_code, unlocked_at) VALUES
(1, 1, 'boss', '客户已还款，申请恢复信用', 'BOSS_ADMIN_9527', '2026-07-05 10:00:00');

-- ========== 农药追溯 ==========
INSERT IGNORE INTO pesticide_trace_records (id, batch_no, product_id, sale_date, customer_id, customer_name, id_number, cooperative_code, purchase_purpose, quantity, sales_person, toxicity_level, signature, archived, created_at) VALUES
(1, 'P2026-001', 5, '2026-07-02', 3, '绿源农业合作社', NULL, 'NJ-410304-001', '小麦蚜虫防治', 50, 'sales01', 'LOW', '王建国', TRUE, '2026-07-02 10:00:00'),
(2, 'P2026-002', 6, '2026-07-03', 4, '周口惠民农资公司', '411602198812030044', NULL, '玉米螟防治', 30, 'sales01', 'HIGH', '赵德民', FALSE, '2026-07-03 14:00:00'),
(3, 'G2026-001', 13, '2026-07-05', 12, '河南绿源植保公司', NULL, 'ZZ-GXQ-012', '果园除草', 20, 'sales01', 'HIGH', NULL, FALSE, '2026-07-05 10:00:00');

-- ========== 额外通知 ==========
INSERT IGNORE INTO notifications (id, user_id, title, content, type, is_read, business_type, business_id, created_at) VALUES
(20, 3, '赊销审批通过', '您的赊销申请(¥10,500)已自动通过', 'APP', TRUE, 'CREDIT', '1', '2026-07-01 09:30:00'),
(21, 3, '退货处理通知', '订单 SO20260701002 退货申请已提交', 'APP', FALSE, 'RETURN', '1', '2026-07-03 14:00:00'),
(22, 5, '采购审批提交', '秋季农药采购计划已提交审批', 'APP', FALSE, 'PURCHASE', '2', '2026-07-05 14:00:00'),
(23, 6, '发票认证提醒', '发票 INV-2026-07002 尚未认证', 'APP', FALSE, 'INVOICE', '2', '2026-07-05 08:00:00'),
(24, 7, '成本调整待审批', '批次 SOP2026-001 成本调整待审批', 'APP', FALSE, 'COST_ADJUST', '2', '2026-07-05 10:00:00'),
(25, 1, '系统健康报告', '所有模块运行正常，数据库连接正常', 'APP', TRUE, 'SYSTEM', '0', '2026-07-05 08:00:00');

-- ========== 额外审计日志 ==========
INSERT IGNORE INTO audit_logs (id, username, action, business_type, business_id, detail, ip_address, created_at) VALUES
(200, 'admin', 'LOGIN', 'USER', '1', '管理员登录系统', '127.0.0.1', '2026-07-06 08:00:00'),
(201, 'sales01', 'CREATE', 'SALES_ORDER', '11', '创建销售订单 SO20260705001', '127.0.0.1', '2026-07-05 08:30:00'),
(202, 'sales01', 'CREATE', 'SALES_ORDER', '12', '创建销售订单 SO20260705002', '127.0.0.1', '2026-07-05 10:00:00'),
(203, 'purchase01', 'CREATE', 'PURCHASE_PLAN', '2', '创建秋季农药采购计划', '127.0.0.1', '2026-07-05 13:00:00'),
(204, 'purchase01', 'CREATE', 'PURCHASE_ORDER', '2', '创建采购订单 PO20260705001', '127.0.0.1', '2026-07-05 14:00:00'),
(205, 'warehouse1', 'CONFIRM', 'INBOUND', '2', '确认入库 IB20260615001', '127.0.0.1', '2026-06-15 16:00:00'),
(206, 'boss', 'APPROVE', 'APPROVAL', '3', '审批通过赊销申请', '127.0.0.1', '2026-07-04 10:00:00'),
(207, 'finance01', 'CONFIRM', 'PAYMENT', '2', '确认回款 PAY20260705001', '127.0.0.1', '2026-07-05 15:00:00'),
(208, 'finance01', 'CREATE', 'SUBSIDY', '1', '创建补贴记录 SUB20260701001', '127.0.0.1', '2026-07-01 10:00:00'),
(209, 'admin', 'ASSIGN_ROLE', 'USER', '2', '为boss分配管理员角色', '127.0.0.1', '2026-07-06 14:00:00');
