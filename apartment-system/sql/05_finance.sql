-- ============================================================
-- 05_finance.sql  收费与缴费模块（缴费中心）
-- 依据：业主端缴费中心设计方案（自动按月开单 + 手工补单，
--       不支持部分支付，逾期动态判定，模拟支付闭环）
-- ============================================================

-- ------------------------------------------------------------
-- 1. 房间补充面积与月租金（计费依据；本段可重复执行）
-- ------------------------------------------------------------
SET @has_area = (SELECT COUNT(*) FROM information_schema.columns
                 WHERE table_schema = DATABASE() AND table_name = 'room' AND column_name = 'area');
SET @sql_area = IF(@has_area = 0,
    'ALTER TABLE room ADD COLUMN area DECIMAL(8,2) DEFAULT NULL COMMENT ''建筑面积（平方米）'' AFTER layout_desc',
    'DO 0');
PREPARE stmt_area FROM @sql_area;
EXECUTE stmt_area;
DEALLOCATE PREPARE stmt_area;

SET @has_rent = (SELECT COUNT(*) FROM information_schema.columns
                 WHERE table_schema = DATABASE() AND table_name = 'room' AND column_name = 'monthly_rent');
SET @sql_rent = IF(@has_rent = 0,
    'ALTER TABLE room ADD COLUMN monthly_rent DECIMAL(10,2) DEFAULT NULL COMMENT ''月租金（元）'' AFTER area',
    'DO 0');
PREPARE stmt_rent FROM @sql_rent;
EXECUTE stmt_rent;
DEALLOCATE PREPARE stmt_rent;

-- 演示数据：按房间编号给出可复现的面积与租金；只填充空值，重复执行不会覆盖人工调整
UPDATE room SET area = 58.00 + MOD(id, 3) * 15.00 WHERE area IS NULL;
UPDATE room SET monthly_rent = 2000.00 + MOD(id, 4) * 400.00 WHERE monthly_rent IS NULL;

-- ------------------------------------------------------------
-- D23 收费标准表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS fee_rule (
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '规则编号',
    fee_type    VARCHAR(16)   NOT NULL COMMENT '费用类型 RENT/PROPERTY/WATER/ELECTRIC/PARKING',
    name        VARCHAR(64)   NOT NULL COMMENT '规则名称',
    scope_type  VARCHAR(16)   NOT NULL DEFAULT 'GLOBAL' COMMENT '适用范围 GLOBAL/BUILDING/ROOM',
    building_id BIGINT        DEFAULT NULL COMMENT '楼宇编号（scope_type=BUILDING 时使用）',
    room_id     BIGINT        DEFAULT NULL COMMENT '房间编号（scope_type=ROOM 时使用）',
    unit_price  DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '单价（按面积计费时为元/㎡）',
    calc_mode   VARCHAR(16)   NOT NULL DEFAULT 'FIXED' COMMENT '计算方式 FIXED/BY_AREA',
    enabled     TINYINT(1)    NOT NULL DEFAULT 1 COMMENT '是否启用',
    remark      VARCHAR(255)  DEFAULT NULL COMMENT '备注',
    created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_fee_rule_type (fee_type, enabled),
    KEY idx_fee_rule_scope (scope_type, building_id, room_id),
    CONSTRAINT fk_fee_rule_building FOREIGN KEY (building_id) REFERENCES building (id),
    CONSTRAINT fk_fee_rule_room FOREIGN KEY (room_id) REFERENCES room (id),
    CONSTRAINT ck_fee_rule_type CHECK (fee_type IN ('RENT', 'PROPERTY', 'WATER', 'ELECTRIC', 'PARKING')),
    CONSTRAINT ck_fee_rule_scope CHECK (scope_type IN ('GLOBAL', 'BUILDING', 'ROOM')),
    CONSTRAINT ck_fee_rule_calc CHECK (calc_mode IN ('FIXED', 'BY_AREA'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='收费标准表 D23';

-- ------------------------------------------------------------
-- D24 账单表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS bill (
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '账单编号',
    bill_no     VARCHAR(32)   NOT NULL COMMENT '账单编号',
    owner_id    BIGINT        NOT NULL COMMENT '业主账号编号',
    room_id     BIGINT        NOT NULL COMMENT '房间编号',
    stay_id     BIGINT        DEFAULT NULL COMMENT '入住记录编号（溯源用）',
    fee_type    VARCHAR(16)   NOT NULL COMMENT '费用类型',
    fee_rule_id BIGINT        DEFAULT NULL COMMENT '收费标准编号',
    period      CHAR(7)       NOT NULL COMMENT '费用所属期 2026-12',
    amount      DECIMAL(10, 2) NOT NULL COMMENT '应缴金额',
    due_date    DATE          NOT NULL COMMENT '缴费截止日期',
    bill_status VARCHAR(16)   NOT NULL DEFAULT 'PENDING' COMMENT '账单状态 PENDING/PAID/CANCELLED',
    source      VARCHAR(16)   NOT NULL DEFAULT 'AUTO' COMMENT '来源 AUTO/MANUAL',
    remark      VARCHAR(255)  DEFAULT NULL COMMENT '备注',
    created_by  BIGINT        DEFAULT NULL COMMENT '开单人（手工补单时记录）',
    paid_at     DATETIME      DEFAULT NULL COMMENT '缴清时间',
    created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_bill_no (bill_no),
    UNIQUE KEY uk_bill_room_fee_period (room_id, fee_type, period),
    KEY idx_bill_owner_status (owner_id, bill_status),
    KEY idx_bill_due_date (due_date),
    CONSTRAINT fk_bill_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT fk_bill_room FOREIGN KEY (room_id) REFERENCES room (id),
    CONSTRAINT fk_bill_stay FOREIGN KEY (stay_id) REFERENCES stay_record (id),
    CONSTRAINT fk_bill_rule FOREIGN KEY (fee_rule_id) REFERENCES fee_rule (id),
    CONSTRAINT ck_bill_status CHECK (bill_status IN ('PENDING', 'PAID', 'CANCELLED')),
    CONSTRAINT ck_bill_source CHECK (source IN ('AUTO', 'MANUAL'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='账单表 D24';

-- ------------------------------------------------------------
-- D25 支付订单表（幂等：request_key 唯一）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS payment_order (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '订单编号',
    order_no     VARCHAR(32)   NOT NULL COMMENT '支付订单号',
    bill_id      BIGINT        NOT NULL COMMENT '账单编号',
    owner_id     BIGINT        NOT NULL COMMENT '业主账号编号',
    amount       DECIMAL(10, 2) NOT NULL COMMENT '支付金额',
    channel      VARCHAR(16)   NOT NULL DEFAULT 'MOCK' COMMENT '支付渠道 MOCK/WECHAT/ALIPAY',
    order_status VARCHAR(16)   NOT NULL DEFAULT 'CREATED' COMMENT '订单状态 CREATED/PAID/FAILED/CLOSED',
    request_key  VARCHAR(64)   NOT NULL COMMENT '幂等键',
    paid_at      DATETIME      DEFAULT NULL COMMENT '支付完成时间',
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_payment_order_no (order_no),
    UNIQUE KEY uk_payment_request_key (request_key),
    KEY idx_payment_order_bill (bill_id),
    KEY idx_payment_order_owner (owner_id, order_status),
    CONSTRAINT fk_payment_order_bill FOREIGN KEY (bill_id) REFERENCES bill (id),
    CONSTRAINT fk_payment_order_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT ck_payment_order_status CHECK (order_status IN ('CREATED', 'PAID', 'FAILED', 'CLOSED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='支付订单表 D25';

-- ------------------------------------------------------------
-- D26 缴费流水表（凭证编号唯一）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS payment_record (
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '流水编号',
    order_id    BIGINT        NOT NULL COMMENT '支付订单编号',
    bill_id     BIGINT        NOT NULL COMMENT '账单编号',
    owner_id    BIGINT        NOT NULL COMMENT '业主账号编号',
    amount      DECIMAL(10, 2) NOT NULL COMMENT '缴费金额',
    record_no   VARCHAR(32)   NOT NULL COMMENT '缴费凭证编号',
    pay_method  VARCHAR(16)   NOT NULL DEFAULT 'MOCK' COMMENT '缴费方式 MOCK/OFFLINE/ALIPAY',
    paid_at     DATETIME      NOT NULL COMMENT '缴费时间',
    operator_id BIGINT        DEFAULT NULL COMMENT '经办人（线下收款时记录）',
    remark      VARCHAR(255)  DEFAULT NULL COMMENT '备注',
    created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_payment_record_no (record_no),
    UNIQUE KEY uk_payment_record_order (order_id),
    KEY idx_payment_record_owner (owner_id, paid_at),
    CONSTRAINT fk_payment_record_order FOREIGN KEY (order_id) REFERENCES payment_order (id),
    CONSTRAINT fk_payment_record_bill FOREIGN KEY (bill_id) REFERENCES bill (id),
    CONSTRAINT fk_payment_record_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT ck_payment_record_method CHECK (pay_method IN ('MOCK', 'OFFLINE', 'ALIPAY'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='缴费流水表 D26';

-- ------------------------------------------------------------
-- 2. 演示用收费标准
-- ------------------------------------------------------------
INSERT INTO fee_rule (fee_type, name, scope_type, unit_price, calc_mode, enabled, remark)
SELECT 'PROPERTY', '物业费（按建筑面积）', 'GLOBAL', 2.50, 'BY_AREA', 1, '按房间建筑面积计算，每月一单'
WHERE NOT EXISTS (SELECT 1 FROM fee_rule WHERE fee_type = 'PROPERTY' AND name = '物业费（按建筑面积）');

INSERT INTO fee_rule (fee_type, name, scope_type, unit_price, calc_mode, enabled, remark)
SELECT 'PARKING', '停车费（每车每月）', 'GLOBAL', 150.00, 'FIXED', 1, '按登记车辆计算，每月一单'
WHERE NOT EXISTS (SELECT 1 FROM fee_rule WHERE fee_type = 'PARKING' AND name = '停车费（每车每月）');

INSERT INTO fee_rule (fee_type, name, scope_type, unit_price, calc_mode, enabled, remark)
SELECT 'RENT', '房租（按房间月租金）', 'GLOBAL', 0.00, 'FIXED', 1, '金额取房间月租金字段'
WHERE NOT EXISTS (SELECT 1 FROM fee_rule WHERE fee_type = 'RENT' AND name = '房租（按房间月租金）');

-- ------------------------------------------------------------
-- 3. 为全部在住记录生成 2026-12 的房租与物业费账单
-- ------------------------------------------------------------
INSERT IGNORE INTO bill (bill_no, owner_id, room_id, stay_id, fee_type, fee_rule_id, period, amount, due_date, bill_status, source)
SELECT CONCAT('B202612R', s.id), s.owner_id, s.room_id, s.id, 'RENT', NULL, '2026-12', r.monthly_rent, '2026-12-10', 'PENDING', 'AUTO'
FROM stay_record s
JOIN room r ON r.id = s.room_id
WHERE s.stay_status = 'ACTIVE' AND r.monthly_rent IS NOT NULL;

INSERT IGNORE INTO bill (bill_no, owner_id, room_id, stay_id, fee_type, fee_rule_id, period, amount, due_date, bill_status, source)
SELECT CONCAT('B202612P', s.id), s.owner_id, s.room_id, s.id, 'PROPERTY', fr.id, '2026-12', ROUND(r.area * fr.unit_price, 2), '2026-12-10', 'PENDING', 'AUTO'
FROM stay_record s
JOIN room r ON r.id = s.room_id
JOIN fee_rule fr ON fr.fee_type = 'PROPERTY' AND fr.enabled = 1 AND fr.scope_type = 'GLOBAL'
WHERE s.stay_status = 'ACTIVE' AND r.area IS NOT NULL;

-- ------------------------------------------------------------
-- 4. 演示：把 zhangwei 的 2026-12 房租标记为已缴，并补一条订单与流水
-- ------------------------------------------------------------
UPDATE bill b
JOIN sys_account a ON a.id = b.owner_id
SET b.bill_status = 'PAID', b.paid_at = '2026-12-05 10:20:00'
WHERE a.username = 'zhangwei' AND b.period = '2026-12' AND b.fee_type = 'RENT';

INSERT IGNORE INTO payment_order (order_no, bill_id, owner_id, amount, channel, order_status, request_key, paid_at)
SELECT CONCAT('MOCK202612050001'), b.id, b.owner_id, b.amount, 'MOCK', 'PAID', CONCAT('seed-', b.id), '2026-12-05 10:18:00'
FROM bill b
JOIN sys_account a ON a.id = b.owner_id
WHERE a.username = 'zhangwei' AND b.period = '2026-12' AND b.fee_type = 'RENT';

INSERT IGNORE INTO payment_record (order_id, bill_id, owner_id, amount, record_no, pay_method, paid_at, remark)
SELECT o.id, o.bill_id, o.owner_id, o.amount, CONCAT('PR202612050001'), 'MOCK', '2026-12-05 10:18:00', '演示数据：模拟支付'
FROM payment_order o
WHERE o.order_no = 'MOCK202612050001';
