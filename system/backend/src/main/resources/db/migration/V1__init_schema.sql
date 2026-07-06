-- V1: Initial schema for AgriManage

-- Common Tables
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    real_name VARCHAR(100),
    phone VARCHAR(20),
    email VARCHAR(100),
    employee_id VARCHAR(50),
    department VARCHAR(50),
    region VARCHAR(50),
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (role_id) REFERENCES roles(id)
);

CREATE TABLE permissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE role_permissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    FOREIGN KEY (role_id) REFERENCES roles(id),
    FOREIGN KEY (permission_id) REFERENCES permissions(id)
);

CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50),
    action VARCHAR(50) NOT NULL,
    business_type VARCHAR(100),
    business_id VARCHAR(100),
    detail TEXT,
    ip_address VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_audit_username ON audit_logs(username);
CREATE INDEX idx_audit_business ON audit_logs(business_type, business_id);
CREATE INDEX idx_audit_created ON audit_logs(created_at);

CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT,
    type VARCHAR(20) DEFAULT 'APP',
    is_read BOOLEAN DEFAULT FALSE,
    business_type VARCHAR(100),
    business_id VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_notif_user ON notifications(user_id, is_read);

CREATE TABLE approval_flows (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_type VARCHAR(100) NOT NULL,
    business_id VARCHAR(100) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    requestor VARCHAR(50),
    status VARCHAR(20) DEFAULT 'PENDING',
    current_step INT DEFAULT 0,
    total_steps INT DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_approval_status ON approval_flows(status);
CREATE INDEX idx_approval_business ON approval_flows(business_type, business_id);

CREATE TABLE approval_tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    flow_id BIGINT NOT NULL,
    approver VARCHAR(50),
    step_order INT NOT NULL,
    status VARCHAR(20) DEFAULT 'PENDING',
    comment TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    decided_at TIMESTAMP,
    FOREIGN KEY (flow_id) REFERENCES approval_flows(id)
);

CREATE TABLE approval_actions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_id BIGINT NOT NULL,
    action VARCHAR(20) NOT NULL,
    comment TEXT,
    operator VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (task_id) REFERENCES approval_tasks(id)
);

CREATE TABLE system_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rule_key VARCHAR(100) NOT NULL UNIQUE,
    rule_name VARCHAR(255) NOT NULL,
    rule_value TEXT,
    description TEXT,
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE file_attachments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_type VARCHAR(100),
    business_id VARCHAR(100),
    file_name VARCHAR(255),
    file_path VARCHAR(500),
    file_size BIGINT,
    content_type VARCHAR(100),
    uploaded_by VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE operation_locks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_type VARCHAR(100) NOT NULL,
    business_id VARCHAR(100) NOT NULL,
    lock_type VARCHAR(50),
    locked_by VARCHAR(50),
    locked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP,
    released_at TIMESTAMP
);

-- Master Data
CREATE TABLE regions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(50) NOT NULL,
    parent_id BIGINT,
    level INT DEFAULT 1
);

CREATE TABLE customers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    contact_person VARCHAR(100),
    phone VARCHAR(20),
    address VARCHAR(500),
    region_id BIGINT,
    customer_type VARCHAR(50) DEFAULT 'INDIVIDUAL',
    id_number VARCHAR(50),
    business_license VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_customer_name ON customers(name);

CREATE TABLE customer_credit_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL UNIQUE,
    credit_limit DECIMAL(15,2) DEFAULT 0,
    available_credit DECIMAL(15,2) DEFAULT 0,
    used_credit DECIMAL(15,2) DEFAULT 0,
    credit_days INT DEFAULT 60,
    status VARCHAR(20) DEFAULT 'NORMAL',
    warning_threshold INT DEFAULT 80,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (customer_id) REFERENCES customers(id)
);

CREATE TABLE customer_purchase_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    purchase_date DATE,
    quantity DECIMAL(15,2),
    unit_price DECIMAL(15,2),
    total_amount DECIMAL(15,2)
);

CREATE TABLE products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    code VARCHAR(50) NOT NULL UNIQUE,
    category VARCHAR(50) DEFAULT 'FERTILIZER',
    specification VARCHAR(200),
    unit VARCHAR(20) DEFAULT '袋',
    toxicity_level VARCHAR(20) DEFAULT 'NONE',
    moisture_threshold DECIMAL(5,2),
    safety_stock DECIMAL(15,2),
    min_stock DECIMAL(15,2),
    max_stock DECIMAL(15,2),
    default_price DECIMAL(15,2),
    tax_rate DECIMAL(5,4) DEFAULT 0.09,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE product_price_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    rule_name VARCHAR(200),
    rule_type VARCHAR(50),
    rule_config_json TEXT,
    priority INT DEFAULT 0,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE product_tax_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    tax_rate DECIMAL(5,4) NOT NULL,
    tax_code VARCHAR(50),
    effective_from DATE,
    effective_to DATE,
    is_active BOOLEAN DEFAULT TRUE
);

CREATE TABLE suppliers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    contact_person VARCHAR(100),
    phone VARCHAR(20),
    address VARCHAR(500),
    supplier_type VARCHAR(50),
    bank_account VARCHAR(100),
    bank_name VARCHAR(200),
    tax_id VARCHAR(100),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE supplier_qualifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    supplier_id BIGINT NOT NULL,
    qual_type VARCHAR(100),
    qual_number VARCHAR(100),
    issuing_authority VARCHAR(200),
    issue_date DATE,
    expiry_date DATE,
    status VARCHAR(20) DEFAULT 'VALID',
    attachment_id BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (supplier_id) REFERENCES suppliers(id)
);

CREATE TABLE supplier_scores (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    supplier_id BIGINT NOT NULL,
    score INT,
    delivery_score INT,
    quality_score INT,
    price_score INT,
    service_score INT,
    evaluation_period VARCHAR(50),
    comment TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE warehouses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    code VARCHAR(50) NOT NULL UNIQUE,
    address VARCHAR(500),
    manager VARCHAR(100),
    phone VARCHAR(20),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE warehouse_locations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    warehouse_id BIGINT NOT NULL,
    location_code VARCHAR(50) NOT NULL,
    location_type VARCHAR(50) DEFAULT 'NORMAL',
    allowed_toxicity_level VARCHAR(20) DEFAULT 'NONE',
    capacity DECIMAL(15,2),
    current_occupancy DECIMAL(15,2) DEFAULT 0,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (warehouse_id) REFERENCES warehouses(id)
);

CREATE TABLE employees (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    employee_no VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    department VARCHAR(50),
    position VARCHAR(50),
    region VARCHAR(50),
    manager_id BIGINT,
    hire_date DATE,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Inventory
CREATE TABLE inventory_batches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    location_id BIGINT,
    batch_no VARCHAR(100) NOT NULL,
    production_date DATE,
    expiry_date DATE,
    quantity DECIMAL(15,2) DEFAULT 0,
    available_quantity DECIMAL(15,2) DEFAULT 0,
    locked_quantity DECIMAL(15,2) DEFAULT 0,
    moisture_content DECIMAL(5,2),
    toxicity_level VARCHAR(20),
    supplier_id BIGINT,
    unit_price DECIMAL(15,2),
    inspection_status VARCHAR(30),
    status VARCHAR(20) DEFAULT 'NORMAL',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_batch_product ON inventory_batches(product_id);
CREATE INDEX idx_batch_no ON inventory_batches(batch_no);
CREATE INDEX idx_batch_status ON inventory_batches(status);
CREATE INDEX idx_batch_fifo ON inventory_batches(product_id, status, production_date, created_at, batch_no);

CREATE TABLE inventory_movements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    batch_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    movement_type VARCHAR(30) NOT NULL,
    quantity DECIMAL(15,2) NOT NULL,
    reference_type VARCHAR(50),
    reference_id VARCHAR(100),
    operator VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE inventory_locks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    batch_id BIGINT NOT NULL,
    quantity DECIMAL(15,2) NOT NULL,
    lock_reason VARCHAR(255),
    lock_type VARCHAR(30),
    locked_by VARCHAR(50),
    locked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    released_at TIMESTAMP
);

CREATE TABLE inventory_inbounds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    inbound_no VARCHAR(50) NOT NULL UNIQUE,
    supplier_id BIGINT,
    warehouse_id BIGINT,
    status VARCHAR(30) DEFAULT 'DRAFT',
    total_quantity DECIMAL(15,2) DEFAULT 0,
    total_amount DECIMAL(15,2) DEFAULT 0,
    inspector VARCHAR(50),
    inspected_at TIMESTAMP,
    confirmed_by VARCHAR(50),
    confirmed_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE inventory_inbound_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    inbound_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    batch_no VARCHAR(100) NOT NULL,
    production_date DATE,
    expiry_date DATE,
    quantity DECIMAL(15,2),
    unit_price DECIMAL(15,2),
    moisture_content DECIMAL(5,2),
    location_id BIGINT,
    toxicity_level VARCHAR(20),
    FOREIGN KEY (inbound_id) REFERENCES inventory_inbounds(id)
);

CREATE TABLE inventory_outbounds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    outbound_no VARCHAR(50) NOT NULL UNIQUE,
    order_id BIGINT,
    warehouse_id BIGINT,
    status VARCHAR(30) DEFAULT 'DRAFT',
    total_quantity DECIMAL(15,2) DEFAULT 0,
    operator VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE inventory_check_tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_no VARCHAR(50) NOT NULL UNIQUE,
    warehouse_id BIGINT,
    status VARCHAR(30) DEFAULT 'PENDING',
    created_by VARCHAR(50),
    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE inventory_check_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    batch_id BIGINT,
    book_quantity DECIMAL(15,2),
    actual_quantity DECIMAL(15,2),
    difference DECIMAL(15,2),
    difference_reason VARCHAR(500),
    status VARCHAR(30) DEFAULT 'PENDING',
    FOREIGN KEY (task_id) REFERENCES inventory_check_tasks(id)
);

CREATE TABLE inventory_damage_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    record_no VARCHAR(50) NOT NULL UNIQUE,
    batch_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity DECIMAL(15,2) NOT NULL,
    damage_reason VARCHAR(500),
    photo_url VARCHAR(500),
    responsible_person VARCHAR(100),
    disposal_type VARCHAR(50),
    disposal_status VARCHAR(30) DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE inventory_expiry_tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    batch_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    expiry_date DATE,
    warning_level VARCHAR(20),
    action_type VARCHAR(50),
    status VARCHAR(30) DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP
);

CREATE TABLE inventory_quality_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    batch_id BIGINT NOT NULL,
    inspector VARCHAR(50),
    inspection_type VARCHAR(50),
    result VARCHAR(255),
    moisture_content DECIMAL(5,2),
    toxicity_check VARCHAR(50),
    pass_status BOOLEAN,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Pesticide Trace
CREATE TABLE pesticide_trace_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    batch_no VARCHAR(100) NOT NULL,
    product_id BIGINT NOT NULL,
    sale_date DATE,
    customer_id BIGINT,
    customer_name VARCHAR(200),
    id_number VARCHAR(50),
    cooperative_code VARCHAR(100),
    purchase_purpose VARCHAR(500),
    quantity DECIMAL(15,2),
    sales_person VARCHAR(100),
    toxicity_level VARCHAR(20),
    signature VARCHAR(100),
    archived BOOLEAN DEFAULT FALSE,
    archived_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Sales
CREATE TABLE sales_orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(50) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    sales_person VARCHAR(100),
    order_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    total_amount DECIMAL(15,2) DEFAULT 0,
    discount_amount DECIMAL(15,2) DEFAULT 0,
    final_amount DECIMAL(15,2) DEFAULT 0,
    payment_method VARCHAR(30) DEFAULT 'CASH',
    is_credit BOOLEAN DEFAULT FALSE,
    status VARCHAR(20) DEFAULT 'DRAFT',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sales_order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    batch_id BIGINT,
    quantity DECIMAL(15,2) NOT NULL,
    unit_price DECIMAL(15,2) NOT NULL,
    subtotal DECIMAL(15,2),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES sales_orders(id)
);

CREATE TABLE sales_credit_applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    credit_amount DECIMAL(15,2) NOT NULL,
    credit_days INT DEFAULT 60,
    approved_by VARCHAR(50),
    approval_level INT DEFAULT 0,
    status VARCHAR(20) DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sales_returns (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    return_no VARCHAR(50) NOT NULL UNIQUE,
    order_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    return_reason VARCHAR(500),
    is_quality_issue BOOLEAN DEFAULT FALSE,
    total_quantity DECIMAL(15,2) DEFAULT 0,
    total_amount DECIMAL(15,2) DEFAULT 0,
    warehouse_check_status VARCHAR(30) DEFAULT 'PENDING',
    finance_settle_status VARCHAR(30) DEFAULT 'PENDING',
    status VARCHAR(30) DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sales_return_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    return_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    batch_id BIGINT,
    quantity DECIMAL(15,2) NOT NULL,
    unit_price DECIMAL(15,2) NOT NULL,
    subtotal DECIMAL(15,2),
    FOREIGN KEY (return_id) REFERENCES sales_returns(id)
);

CREATE TABLE sales_performance_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sales_person VARCHAR(100),
    period VARCHAR(20),
    order_count INT DEFAULT 0,
    total_amount DECIMAL(15,2) DEFAULT 0,
    credit_amount DECIMAL(15,2) DEFAULT 0,
    return_amount DECIMAL(15,2) DEFAULT 0,
    commission DECIMAL(15,2) DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE price_simulations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    customer_id BIGINT,
    base_price DECIMAL(15,2),
    customer_discount DECIMAL(5,4) DEFAULT 0,
    quantity_discount DECIMAL(5,4) DEFAULT 0,
    payment_discount DECIMAL(5,4) DEFAULT 0,
    region_discount DECIMAL(5,4) DEFAULT 0,
    promotion_discount DECIMAL(5,4) DEFAULT 0,
    final_price DECIMAL(15,2),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE price_rule_conflicts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    simulation_id BIGINT,
    rule1_id BIGINT,
    rule2_id BIGINT,
    conflict_description TEXT,
    status VARCHAR(30) DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE promotions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    start_date DATE,
    end_date DATE,
    discount_type VARCHAR(50),
    discount_value DECIMAL(15,2),
    mutual_exclusive_group VARCHAR(50),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE promotion_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    promotion_id BIGINT NOT NULL,
    rule_type VARCHAR(50),
    rule_config_json TEXT,
    priority INT DEFAULT 0,
    FOREIGN KEY (promotion_id) REFERENCES promotions(id)
);

CREATE TABLE customer_receivables (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    paid_amount DECIMAL(15,2) DEFAULT 0,
    balance DECIMAL(15,2),
    due_date DATE,
    status VARCHAR(30) DEFAULT 'NORMAL',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Purchase
CREATE TABLE purchase_plans (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plan_no VARCHAR(50) NOT NULL UNIQUE,
    title VARCHAR(255) NOT NULL,
    season_type VARCHAR(50),
    plan_year INT,
    farming_start_date DATE,
    plan_start_date DATE,
    approval_deadline DATE,
    total_amount DECIMAL(15,2) DEFAULT 0,
    status VARCHAR(20) DEFAULT 'DRAFT',
    created_by VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE purchase_plan_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plan_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    planned_quantity DECIMAL(15,2),
    estimated_unit_price DECIMAL(15,2),
    estimated_total DECIMAL(15,2),
    FOREIGN KEY (plan_id) REFERENCES purchase_plans(id)
);

CREATE TABLE purchase_orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(50) NOT NULL UNIQUE,
    plan_id BIGINT,
    supplier_id BIGINT NOT NULL,
    warehouse_id BIGINT,
    total_amount DECIMAL(15,2) DEFAULT 0,
    status VARCHAR(30) DEFAULT 'DRAFT',
    payment_terms VARCHAR(255),
    created_by VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE purchase_order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity DECIMAL(15,2) NOT NULL,
    unit_price DECIMAL(15,2) NOT NULL,
    subtotal DECIMAL(15,2),
    FOREIGN KEY (order_id) REFERENCES purchase_orders(id)
);

CREATE TABLE purchase_batches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    order_item_id BIGINT,
    batch_no VARCHAR(100) NOT NULL,
    quantity DECIMAL(15,2) NOT NULL,
    received_date DATE,
    production_date DATE,
    expiry_date DATE,
    inspection_status VARCHAR(30) DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE purchase_inspections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    inspection_no VARCHAR(50) NOT NULL UNIQUE,
    order_id BIGINT NOT NULL,
    batch_id BIGINT,
    inspector VARCHAR(50),
    inspection_date DATE,
    result VARCHAR(30) DEFAULT 'PENDING',
    defect_quantity DECIMAL(15,2) DEFAULT 0,
    defect_description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE purchase_quote_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    supplier_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quoted_price DECIMAL(15,2),
    historical_avg_price DECIMAL(15,2),
    price_diff_percent DECIMAL(5,2),
    is_lowest BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE purchase_emergency_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_no VARCHAR(50) NOT NULL UNIQUE,
    order_id BIGINT,
    reason TEXT,
    is_risk_batch BOOLEAN DEFAULT FALSE,
    alternative_supplier_id BIGINT,
    status VARCHAR(30) DEFAULT 'OPEN',
    created_by VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Finance
CREATE TABLE accounts_receivable (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    total_amount DECIMAL(15,2) NOT NULL,
    paid_amount DECIMAL(15,2) DEFAULT 0,
    balance DECIMAL(15,2),
    due_date DATE,
    aging_days INT DEFAULT 0,
    status VARCHAR(30) DEFAULT 'NORMAL',
    freeze_credit BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE accounts_payable (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    supplier_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    total_amount DECIMAL(15,2) NOT NULL,
    paid_amount DECIMAL(15,2) DEFAULT 0,
    balance DECIMAL(15,2),
    due_date DATE,
    status VARCHAR(30) DEFAULT 'NORMAL',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE payment_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_no VARCHAR(50) NOT NULL UNIQUE,
    receivable_id BIGINT,
    payable_id BIGINT,
    amount DECIMAL(15,2) NOT NULL,
    payment_method VARCHAR(30),
    payment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    confirmed_by VARCHAR(50),
    confirmed_at TIMESTAMP,
    status VARCHAR(30) DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE invoice_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_no VARCHAR(100) NOT NULL UNIQUE,
    order_id BIGINT,
    supplier_id BIGINT,
    invoice_type VARCHAR(50),
    amount DECIMAL(15,2),
    tax_amount DECIMAL(15,2),
    issue_date DATE,
    certification_date DATE,
    linked_purchase_id BIGINT,
    link_date DATE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE three_way_match_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    purchase_order_id BIGINT NOT NULL,
    inbound_id BIGINT NOT NULL,
    invoice_id BIGINT NOT NULL,
    match_status VARCHAR(30) DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE cost_adjustments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    adjustment_no VARCHAR(50) NOT NULL UNIQUE,
    batch_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    original_cost DECIMAL(15,2),
    adjusted_cost DECIMAL(15,2),
    difference DECIMAL(15,2),
    difference_percent DECIMAL(5,2),
    reason TEXT,
    approved_by VARCHAR(50),
    status VARCHAR(30) DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE rebate_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    supplier_id BIGINT NOT NULL,
    product_id BIGINT,
    rebate_type VARCHAR(50),
    rebate_rate DECIMAL(5,4),
    threshold_amount DECIMAL(15,2),
    effective_from DATE,
    effective_to DATE,
    is_active BOOLEAN DEFAULT TRUE
);

CREATE TABLE rebate_settlements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    settlement_no VARCHAR(50) NOT NULL UNIQUE,
    supplier_id BIGINT NOT NULL,
    rule_id BIGINT,
    calculated_amount DECIMAL(15,2),
    offset_ar_amount DECIMAL(15,2) DEFAULT 0,
    net_amount DECIMAL(15,2),
    status VARCHAR(30) DEFAULT 'PENDING',
    settled_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE subsidy_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    record_no VARCHAR(50) NOT NULL UNIQUE,
    batch_no VARCHAR(100),
    invoice_no VARCHAR(100),
    order_no VARCHAR(50),
    policy_no VARCHAR(100),
    amount DECIMAL(15,2) NOT NULL,
    customer_id BIGINT,
    status VARCHAR(30) DEFAULT 'PENDING',
    first_sign_by VARCHAR(50),
    second_sign_by VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE profit_snapshots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    snapshot_date DATE NOT NULL,
    total_revenue DECIMAL(15,2) DEFAULT 0,
    total_cost DECIMAL(15,2) DEFAULT 0,
    gross_profit DECIMAL(15,2) DEFAULT 0,
    with_subsidy_profit DECIMAL(15,2) DEFAULT 0,
    without_subsidy_profit DECIMAL(15,2) DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Boss Dashboard
CREATE TABLE dashboard_snapshots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    snapshot_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    daily_sales DECIMAL(15,2) DEFAULT 0,
    daily_payments DECIMAL(15,2) DEFAULT 0,
    daily_new_credit DECIMAL(15,2) DEFAULT 0,
    inventory_capital DECIMAL(15,2) DEFAULT 0,
    credit_ratio DECIMAL(5,4) DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE boss_decision_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rule_name VARCHAR(200) NOT NULL,
    rule_type VARCHAR(50),
    threshold_value DECIMAL(15,2),
    action_type VARCHAR(50),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE credit_unlock_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    unlocked_by VARCHAR(50),
    unlock_reason TEXT,
    second_auth_code VARCHAR(100),
    unlocked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE risk_warning_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    warning_type VARCHAR(50) NOT NULL,
    business_id VARCHAR(100),
    warning_level VARCHAR(20),
    warning_message TEXT,
    is_resolved BOOLEAN DEFAULT FALSE,
    resolved_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE business_kpi_snapshots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    snapshot_date DATE NOT NULL,
    sales_person VARCHAR(100),
    sales_amount DECIMAL(15,2) DEFAULT 0,
    payment_amount DECIMAL(15,2) DEFAULT 0,
    credit_amount DECIMAL(15,2) DEFAULT 0,
    region VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Seed Data
INSERT INTO roles (name, description) VALUES ('ROLE_ADMIN', '系统管理员');
INSERT INTO roles (name, description) VALUES ('ROLE_BOSS', '老板');
INSERT INTO roles (name, description) VALUES ('ROLE_SALES_MANAGER', '销售经理');
INSERT INTO roles (name, description) VALUES ('ROLE_SALESMAN', '业务员');
INSERT INTO roles (name, description) VALUES ('ROLE_WAREHOUSE', '库管');
INSERT INTO roles (name, description) VALUES ('ROLE_PURCHASE', '采购员');
INSERT INTO roles (name, description) VALUES ('ROLE_FINANCE', '财务');
INSERT INTO roles (name, description) VALUES ('ROLE_QUALITY_INSPECTOR', '质检员');

INSERT INTO users (username, password, real_name, phone, department, enabled)
VALUES ('admin', '$2a$10$RxVH/z/rs3OXd4sNKuqGnucUrxiTYCyqp6Vn7iMZUTpby4xKwRU5W', '系统管理员', '13800000000', '管理部', TRUE);

INSERT INTO user_roles (user_id, role_id) VALUES (1, 1);

INSERT INTO system_rules (rule_key, rule_name, rule_value, description, enabled) VALUES
('CREDIT_DAYS_DEFAULT', '默认赊销账期', '60', '赊销默认账期（天）', TRUE),
('CREDIT_WARNING_THRESHOLD', '赊销预警阈值', '80', '赊销额度使用预警百分比', TRUE),
('CREDIT_OVERDUE_FREEZE_DAYS', '逾期冻结天数', '30', '逾期多少天冻结赊销资格', TRUE),
('FARMING_PLAN_ADVANCE_DAYS', '农时采购提前天数', '90', '农时采购计划提前天数', TRUE),
('PRICE_INCREASE_MAX_PERCENT', '报价涨幅上限', '20', '报价高于均价最大百分比', TRUE),
('PURCHASE_MANAGER_APPROVAL_AMOUNT', '总经理审批金额', '500000', '单笔采购超此金额需总经理审批', TRUE),
('COST_DIFF_APPROVAL_THRESHOLD', '成本差异审批阈值', '2', '成本差异超此百分比需审批', TRUE),
('INVENTORY_CAPITAL_WARNING', '库存资金占用预警', '35', '库存资金占用超此百分比预警', TRUE),
('INVENTORY_CAPITAL_LOCK', '库存资金占用锁定', '60', '库存资金占用超此百分比锁采购', TRUE),
('RETURN_DAYS_LIMIT', '退货期限', '30', '默认退货期限（天）', TRUE),
('INBOUND_INSPECTION_HOURS', '入库初验小时', '4', '入库初验完成时限（小时）', TRUE),
('PESTICIDE_INSPECTION_HOURS', '农药质检小时', '24', '农药质检完成时限（小时）', TRUE),
('EXPIRY_WARNING_90_DAYS', '效期90天预警', '90', '效期前多少天生成预警任务', TRUE),
('EXPIRY_LOCK_30_DAYS', '效期30天锁定', '30', '效期前多少天锁定库存', TRUE);
