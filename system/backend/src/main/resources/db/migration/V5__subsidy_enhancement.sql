-- V5: CR-AGRI-004 补贴申报辅助台账增强
CREATE TABLE IF NOT EXISTS subsidy_material_checklists (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    subsidy_id BIGINT NOT NULL,
    material_type VARCHAR(100) NOT NULL COMMENT '材料类型: PURCHASE_INVOICE/LAND_CONTRACT/ID_COPY/BANK_CARD/OTHER',
    material_name VARCHAR(255) NOT NULL COMMENT '材料名称',
    status VARCHAR(30) DEFAULT 'NOT_SUBMITTED' COMMENT '提交状态: NOT_SUBMITTED/SUBMITTED/APPROVED/RETURNED',
    submit_date DATE,
    review_date DATE,
    review_comment VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (subsidy_id) REFERENCES subsidy_records(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 演示数据：为已有补贴记录补充材料清单
INSERT IGNORE INTO subsidy_material_checklists (id, subsidy_id, material_type, material_name, status, submit_date, review_date, review_comment) VALUES
(1, 1, 'PURCHASE_INVOICE', '购种发票原件', 'APPROVED', '2026-06-25', '2026-07-01', '审核通过'),
(2, 1, 'LAND_CONTRACT', '土地承包合同复印件', 'APPROVED', '2026-06-25', '2026-07-01', '审核通过'),
(3, 1, 'ID_COPY', '身份证复印件', 'APPROVED', '2026-06-25', '2026-07-01', '审核通过'),
(4, 2, 'PURCHASE_INVOICE', '购肥发票原件', 'SUBMITTED', '2026-07-05', NULL, NULL),
(5, 2, 'LAND_CONTRACT', '土地承包合同复印件', 'NOT_SUBMITTED', NULL, NULL, NULL),
(6, 2, 'BANK_CARD', '银行卡复印件', 'SUBMITTED', '2026-07-05', NULL, NULL);
