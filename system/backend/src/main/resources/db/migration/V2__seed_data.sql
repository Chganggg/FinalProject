-- V2: Seed test data (idempotent, safe to re-run)

-- ========== 区域 ==========
INSERT IGNORE INTO regions (id, name, code, parent_id, level) VALUES
(1, '河南省', '410000', NULL, 1),
(2, '郑州市', '410100', 1, 2),
(3, '开封市', '410200', 1, 2),
(4, '洛阳市', '410300', 1, 2),
(5, '周口市', '411600', 1, 2),
(6, '驻马店市', '411700', 1, 2);

-- ========== 产品 ==========
INSERT IGNORE INTO products (id, name, code, category, specification, unit, toxicity_level, moisture_threshold, safety_stock, min_stock, max_stock, default_price, tax_rate, is_active) VALUES
(1, '复合肥 15-15-15', 'FERT-NPK-001', 'FERTILIZER', '50kg/袋', '袋', 'NONE', 12.00, 200, 100, 2000, 220.00, 0.09, TRUE),
(2, '尿素 46%', 'FERT-UREA-001', 'FERTILIZER', '40kg/袋', '袋', 'NONE', 10.00, 300, 150, 3000, 120.00, 0.09, TRUE),
(3, '磷酸二铵', 'FERT-DAP-001', 'FERTILIZER', '50kg/袋', '袋', 'NONE', 10.00, 150, 80, 1500, 260.00, 0.09, TRUE),
(4, '钾肥 60%', 'FERT-KCL-001', 'FERTILIZER', '50kg/袋', '袋', 'NONE', 8.00, 100, 50, 1000, 180.00, 0.09, TRUE),
(5, '吡虫啉 10%', 'PEST-IMI-001', 'PESTICIDE', '500ml/瓶', '瓶', 'LOW', NULL, 80, 30, 800, 35.00, 0.09, TRUE),
(6, '毒死蜱 48%', 'PEST-CHL-001', 'PESTICIDE', '1L/瓶', '瓶', 'HIGH', NULL, 50, 20, 500, 68.00, 0.09, TRUE),
(7, '阿维菌素 1.8%', 'PEST-ABA-001', 'PESTICIDE', '200ml/瓶', '瓶', 'MODERATE', NULL, 60, 25, 600, 28.00, 0.09, TRUE),
(8, '百草枯 20%', 'PEST-PAR-001', 'PESTICIDE', '1L/瓶', '瓶', 'EXTREME', NULL, 30, 10, 300, 45.00, 0.09, TRUE),
(9, '玉米种子 郑单958', 'SEED-CORN-001', 'SEED', '5kg/袋', '袋', 'NONE', NULL, 100, 40, 1000, 85.00, 0.09, TRUE),
(10, '水稻种子 隆两优', 'SEED-RICE-001', 'SEED', '5kg/袋', '袋', 'NONE', NULL, 80, 30, 800, 95.00, 0.09, TRUE);

-- ========== 客户 ==========
INSERT IGNORE INTO customers (id, name, contact_person, phone, address, region_id, customer_type, id_number) VALUES
(1, '张大山', '张大山', '13800001111', '郑州市金水区农业路12号', 2, 'INDIVIDUAL', '410102198506150011'),
(2, '李丰收', '李丰收', '13800002222', '开封市祥符区农资市场B-12', 3, 'INDIVIDUAL', '410203197903220022'),
(3, '绿源农业合作社', '王建国', '13800003333', '洛阳市偃师区槐新路8号', 4, 'COOPERATIVE', '410304199001010033'),
(4, '周口惠民农资公司', '赵德民', '13800004444', '周口市川汇区八一路56号', 5, 'COMPANY', '411602198812030044'),
(5, '驻马店丰收农机合作社', '陈胜利', '13800005555', '驻马店市驿城区雪松路23号', 6, 'COOPERATIVE', '411702199205200055'),
(6, '刘小麦', '刘小麦', '13800006666', '郑州市中牟县刘集镇', 2, 'INDIVIDUAL', '410102199407080066'),
(7, '孙大民', '孙大民', '13800007777', '开封市杞县金城大道88号', 3, 'INDIVIDUAL', '410203198811110077');

-- ========== 客户信用档案 ==========
INSERT IGNORE INTO customer_credit_profiles (id, customer_id, credit_limit, available_credit, used_credit, credit_days, status, warning_threshold) VALUES
(1, 1, 50000.00, 50000.00, 0.00, 60, 'NORMAL', 80),
(2, 2, 80000.00, 30000.00, 50000.00, 60, 'NORMAL', 80),
(3, 3, 200000.00, 150000.00, 50000.00, 60, 'NORMAL', 80),
(4, 4, 300000.00, 280000.00, 20000.00, 60, 'NORMAL', 80),
(5, 5, 150000.00, 120000.00, 30000.00, 60, 'NORMAL', 80),
(6, 6, 30000.00, 30000.00, 0.00, 60, 'NORMAL', 80),
(7, 7, 40000.00, 40000.00, 0.00, 60, 'NORMAL', 80);

-- ========== 供应商 ==========
INSERT IGNORE INTO suppliers (id, name, contact_person, phone, address, supplier_type, bank_account, bank_name, tax_id) VALUES
(1, '中化化肥有限公司', '周经理', '13900001111', '北京市朝阳区化工路1号', 'FERTILIZER', '6222021234567890', '工商银行北京分行', '91110000123456789X'),
(2, '河南农资集团', '吴经理', '13900002222', '郑州市郑东新区商务外环路10号', 'FERTILIZER', '6222020987654321', '农业银行郑州分行', '91410000765432109X'),
(3, '先正达(中国)投资有限公司', '郑经理', '13900003333', '上海市浦东新区张江路88号', 'PESTICIDE', '6222025566778899', '建设银行上海分行', '91310000112233445X'),
(4, '隆平高科种业有限公司', '钱经理', '13900004444', '长沙市芙蓉区隆平科技园', 'SEED', '6222021122334455', '农业银行长沙分行', '91430000998877665X');

-- ========== 供应商资质 ==========
INSERT IGNORE INTO supplier_qualifications (id, supplier_id, qual_type, qual_number, issuing_authority, issue_date, expiry_date, status) VALUES
(1, 1, '生产许可证', 'SC-2024-001', '农业农村部', '2024-01-15', '2029-01-15', 'VALID'),
(2, 1, '肥料登记证', 'FL-2024-001', '农业农村部', '2024-02-01', '2029-02-01', 'VALID'),
(3, 2, '生产许可证', 'SC-2024-008', '河南省农业农村厅', '2024-03-10', '2029-03-10', 'VALID'),
(4, 3, '农药生产许可证', 'NY-2024-003', '农业农村部', '2024-01-20', '2029-01-20', 'VALID'),
(5, 3, '农药登记证', 'PD-2024-003', '农业农村部', '2024-02-15', '2029-02-15', 'VALID'),
(6, 4, '种子经营许可证', 'ZZ-2024-002', '农业农村部', '2024-04-01', '2029-04-01', 'VALID');

-- ========== 仓库 ==========
INSERT IGNORE INTO warehouses (id, name, code, address, manager, phone) VALUES
(1, '郑州主仓库', 'WH-ZZ-001', '郑州市经开区航海东路100号', '刘库管', '13700001111'),
(2, '开封分仓库', 'WH-KF-001', '开封市顺河区仓储路30号', '马库管', '13700002222');

-- ========== 库位 ==========
INSERT IGNORE INTO warehouse_locations (id, warehouse_id, location_code, location_type, allowed_toxicity_level, capacity, current_occupancy) VALUES
(1, 1, 'A-01-01', 'NORMAL', 'NONE', 5000, 0),
(2, 1, 'A-01-02', 'NORMAL', 'LOW', 3000, 0),
(3, 1, 'A-02-01', 'NORMAL', 'MODERATE', 2000, 0),
(4, 1, 'A-03-01', 'ISOLATED', 'HIGH', 1000, 0),
(5, 1, 'A-03-02', 'DUAL_LOCK', 'EXTREME', 500, 0),
(6, 2, 'B-01-01', 'NORMAL', 'NONE', 3000, 0),
(7, 2, 'B-01-02', 'NORMAL', 'LOW', 2000, 0),
(8, 2, 'B-02-01', 'ISOLATED', 'HIGH', 800, 0);

-- ========== 额外用户 (密码都是 123456) ==========
INSERT IGNORE INTO users (id, username, password, real_name, phone, email, department, region) VALUES
(2, 'boss', '$2a$10$RxVH/z/rs3OXd4sNKuqGnucUrxiTYCyqp6Vn7iMZUTpby4xKwRU5W', '周老板', '13810000006', 'boss@test.com', '管理部', '郑州'),
(3, 'sales01', '$2a$10$RxVH/z/rs3OXd4sNKuqGnucUrxiTYCyqp6Vn7iMZUTpby4xKwRU5W', 'sales01', '13810000001', 'wangyw@test.com', '销售部', '郑州'),
(4, 'whmanager', '$2a$10$RxVH/z/rs3OXd4sNKuqGnucUrxiTYCyqp6Vn7iMZUTpby4xKwRU5W', '刘库管', '13810000003', 'liukg@test.com', '仓储部', '郑州'),
(5, 'purchase01', '$2a$10$RxVH/z/rs3OXd4sNKuqGnucUrxiTYCyqp6Vn7iMZUTpby4xKwRU5W', '赵采购', '13810000004', 'zhaocg@test.com', '采购部', '郑州'),
(6, 'finance01', '$2a$10$RxVH/z/rs3OXd4sNKuqGnucUrxiTYCyqp6Vn7iMZUTpby4xKwRU5W', '钱财务', '13810000005', 'qiancw@test.com', '财务部', '郑州');

INSERT IGNORE INTO user_roles (user_id, role_id) VALUES
(2, 2), (3, 4), (4, 5), (5, 6), (6, 7);

-- ========== 库存批次 ==========
INSERT IGNORE INTO inventory_batches (id, product_id, warehouse_id, location_id, batch_no, production_date, expiry_date, quantity, available_quantity, locked_quantity, moisture_content, toxicity_level, supplier_id, unit_price, inspection_status, status) VALUES
(1, 1, 1, 1, 'F2026-001', '2026-03-15', '2028-03-15', 500, 500, 0, 8.5, 'NONE', 1, 210.00, 'PASSED', 'NORMAL'),
(2, 1, 1, 1, 'F2026-002', '2026-04-20', '2028-04-20', 300, 300, 0, 9.0, 'NONE', 2, 215.00, 'PASSED', 'NORMAL'),
(3, 2, 1, 1, 'U2026-001', '2026-02-10', '2027-02-10', 1000, 1000, 0, 7.5, 'NONE', 1, 115.00, 'PASSED', 'NORMAL'),
(4, 3, 1, 2, 'D2026-001', '2026-05-01', '2028-05-01', 400, 400, 0, 8.0, 'NONE', 2, 250.00, 'PASSED', 'NORMAL'),
(5, 5, 1, 4, 'P2026-001', '2026-01-15', '2027-01-15', 200, 200, 0, NULL, 'LOW', 3, 33.00, 'PASSED', 'NORMAL'),
(6, 6, 1, 4, 'P2026-002', '2026-03-01', '2027-03-01', 100, 100, 0, NULL, 'HIGH', 3, 65.00, 'PASSED', 'NORMAL'),
(7, 7, 1, 3, 'P2026-003', '2026-04-10', '2027-04-10', 150, 150, 0, NULL, 'MODERATE', 3, 26.00, 'PASSED', 'NORMAL'),
(8, 8, 1, 5, 'P2026-004', '2026-02-20', '2027-01-20', 50, 50, 0, NULL, 'EXTREME', 3, 43.00, 'PASSED', 'NORMAL'),
(9, 9, 2, 6, 'S2026-001', '2026-03-01', '2027-03-01', 200, 200, 0, NULL, 'NONE', 4, 80.00, 'PASSED', 'NORMAL'),
(10, 10, 2, 6, 'S2026-002', '2026-04-01', '2027-04-01', 150, 150, 0, NULL, 'NONE', 4, 90.00, 'PASSED', 'NORMAL');

-- ========== 销售订单 ==========
INSERT IGNORE INTO sales_orders (id, order_no, customer_id, sales_person, order_date, total_amount, discount_amount, final_amount, payment_method, is_credit, status) VALUES
(1, 'SO20260701001', 1, 'sales01', '2026-07-01 09:30:00', 11000.00, 500.00, 10500.00, 'CREDIT', TRUE, 'COMPLETED'),
(2, 'SO20260701002', 2, 'sales01', '2026-07-01 10:15:00', 24000.00, 0.00, 24000.00, 'BANK_TRANSFER', FALSE, 'COMPLETED'),
(3, 'SO20260702001', 3, 'sales01', '2026-07-02 08:45:00', 52000.00, 2000.00, 50000.00, 'CREDIT', TRUE, 'COMPLETED'),
(4, 'SO20260702002', 4, 'sales01', '2026-07-02 14:20:00', 36000.00, 0.00, 36000.00, 'BANK_TRANSFER', FALSE, 'COMPLETED'),
(5, 'SO20260703001', 1, 'sales01', '2026-07-03 11:00:00', 22000.00, 1000.00, 21000.00, 'CREDIT', TRUE, 'CONFIRMED'),
(6, 'SO20260703002', 5, 'sales01', '2026-07-03 15:30:00', 18000.00, 0.00, 18000.00, 'CASH', FALSE, 'CONFIRMED'),
(7, 'SO20260704001', 6, 'sales01', '2026-07-04 09:00:00', 4400.00, 0.00, 4400.00, 'CASH', FALSE, 'PENDING');

-- ========== 销售订单明细 ==========
INSERT IGNORE INTO sales_order_items (id, order_id, product_id, batch_id, quantity, unit_price, subtotal) VALUES
(1, 1, 1, 1, 50, 220.00, 11000.00),
(2, 2, 2, 3, 200, 120.00, 24000.00),
(3, 3, 3, 4, 100, 260.00, 26000.00),
(4, 3, 1, 1, 100, 260.00, 26000.00),
(5, 4, 4, NULL, 200, 180.00, 36000.00),
(6, 5, 1, 2, 100, 220.00, 22000.00),
(7, 6, 9, 9, 100, 90.00, 9000.00),
(8, 6, 10, 10, 100, 90.00, 9000.00),
(9, 7, 5, 5, 50, 35.00, 1750.00),
(10, 7, 7, 7, 50, 28.00, 1400.00),
(11, 7, 2, 3, 10, 125.00, 1250.00);

-- ========== 应收 ==========
INSERT IGNORE INTO accounts_receivable (id, customer_id, order_id, total_amount, paid_amount, balance, due_date, aging_days, status, freeze_credit) VALUES
(1, 1, 1, 10500.00, 0.00, 10500.00, '2026-08-30', 0, 'NORMAL', FALSE),
(2, 3, 3, 50000.00, 0.00, 50000.00, '2026-08-31', 0, 'NORMAL', FALSE),
(3, 1, 5, 21000.00, 0.00, 21000.00, '2026-09-01', 0, 'NORMAL', FALSE);

-- ========== 采购计划 ==========
INSERT IGNORE INTO purchase_plans (id, plan_no, title, season_type, plan_year, farming_start_date, plan_start_date, approval_deadline, total_amount, status, created_by) VALUES
(1, 'PP202607001', '2026年秋季小麦底肥采购计划', 'AUTUMN', 2026, '2026-10-15', '2026-07-01', '2026-09-15', 150000.00, 'SUBMITTED', 'purchase01');

INSERT IGNORE INTO purchase_plan_items (id, plan_id, product_id, planned_quantity, estimated_unit_price, estimated_total) VALUES
(1, 1, 1, 500, 210.00, 105000.00),
(2, 1, 2, 300, 115.00, 34500.00),
(3, 1, 4, 50, 175.00, 8750.00);

-- ========== 通知 ==========
INSERT IGNORE INTO notifications (id, user_id, title, content, type, is_read, business_type, business_id) VALUES
(1, 1, '系统启动成功', '农资管理系统已成功启动，测试数据已就绪', 'APP', FALSE, 'SYSTEM', '0'),
(2, 1, '效期预警', '农药 百草枯20% 批次 P2026-004 将于60天后到期', 'APP', FALSE, 'EXPIRY', '8'),
(3, 7, '赊销预警', '客户 李丰收 赊销额度使用已达62.5%', 'APP', FALSE, 'CREDIT', '2');
