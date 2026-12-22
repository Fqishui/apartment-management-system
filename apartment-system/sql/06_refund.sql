-- ============================================================
-- 06_refund.sql  收费模块 - 退款（退费）能力
-- 设计要点：
--   1. 不删除任何历史数据：原 payment_order / payment_record 永久保留
--   2. 仅支持整单退款（与「不支持部分支付」保持一致）
--   3. 业主申请 -> 物业审批通过即执行模拟退款；驳回则账单恢复 PAID
--   4. 账单状态扩展：PAID -> REFUNDING -> REFUNDED（终态）
-- 本脚本可重复执行
-- ============================================================

-- ------------------------------------------------------------
-- 1. 账单状态新增 REFUNDING / REFUNDED，并补充退款时间
-- ------------------------------------------------------------
SET @has_refunded_at = (SELECT COUNT(*) FROM information_schema.columns
                        WHERE table_schema = DATABASE() AND table_name = 'bill' AND column_name = 'refunded_at');
SET @sql_refunded_at = IF(@has_refunded_at = 0,
    'ALTER TABLE bill ADD COLUMN refunded_at DATETIME DEFAULT NULL COMMENT ''退款完成时间'' AFTER paid_at',
    'DO 0');
PREPARE stmt_refunded_at FROM @sql_refunded_at;
EXECUTE stmt_refunded_at;
DEALLOCATE PREPARE stmt_refunded_at;

-- 重建状态约束，纳入退款中与已退款
SET @has_old_check = (SELECT COUNT(*) FROM information_schema.table_constraints
                      WHERE table_schema = DATABASE() AND table_name = 'bill'
                        AND constraint_name = 'ck_bill_status');
SET @sql_drop_check = IF(@has_old_check > 0, 'ALTER TABLE bill DROP CHECK ck_bill_status', 'DO 0');
PREPARE stmt_drop_check FROM @sql_drop_check;
EXECUTE stmt_drop_check;
DEALLOCATE PREPARE stmt_drop_check;

ALTER TABLE bill
    ADD CONSTRAINT ck_bill_status
    CHECK (bill_status IN ('PENDING', 'PAID', 'REFUNDING', 'REFUNDED', 'CANCELLED'));

-- ------------------------------------------------------------
-- D27 退款申请表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS refund_request (
    id               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '申请编号',
    request_no       VARCHAR(32)   NOT NULL COMMENT '退费申请单号',
    bill_id          BIGINT        NOT NULL COMMENT '账单编号',
    owner_id         BIGINT        NOT NULL COMMENT '业主账号编号',
    payment_order_id BIGINT        DEFAULT NULL COMMENT '原支付订单编号',
    amount           DECIMAL(10, 2) NOT NULL COMMENT '退款金额（整单）',
    reason           VARCHAR(255)  NOT NULL COMMENT '退款原因',
    request_status   VARCHAR(16)   NOT NULL DEFAULT 'PENDING' COMMENT '状态 PENDING/APPROVED/REJECTED',
    request_key      VARCHAR(64)   NOT NULL COMMENT '幂等键',
    operator_id      BIGINT        DEFAULT NULL COMMENT '审批人',
    audit_remark     VARCHAR(255)  DEFAULT NULL COMMENT '审批意见',
    audited_at       DATETIME      DEFAULT NULL COMMENT '审批时间',
    created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    updated_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_refund_request_no (request_no),
    UNIQUE KEY uk_refund_request_key (request_key),
    KEY idx_refund_bill_status (bill_id, request_status),
    KEY idx_refund_owner_status (owner_id, request_status),
    CONSTRAINT fk_refund_request_bill FOREIGN KEY (bill_id) REFERENCES bill (id),
    CONSTRAINT fk_refund_request_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT fk_refund_request_order FOREIGN KEY (payment_order_id) REFERENCES payment_order (id),
    CONSTRAINT ck_refund_request_status CHECK (request_status IN ('PENDING', 'APPROVED', 'REJECTED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='退款申请表 D27';

-- ------------------------------------------------------------
-- D28 退款流水表（只增不改，与 payment_record 对称）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS refund_record (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '流水编号',
    refund_no     VARCHAR(32)   NOT NULL COMMENT '退款凭证编号',
    request_id    BIGINT        NOT NULL COMMENT '退款申请编号',
    bill_id       BIGINT        NOT NULL COMMENT '账单编号',
    owner_id      BIGINT        NOT NULL COMMENT '业主账号编号',
    amount        DECIMAL(10, 2) NOT NULL COMMENT '退款金额',
    refund_method VARCHAR(16)   NOT NULL DEFAULT 'MOCK' COMMENT '退款方式 MOCK',
    refunded_at   DATETIME      NOT NULL COMMENT '退款时间',
    operator_id   BIGINT        DEFAULT NULL COMMENT '经办人',
    remark        VARCHAR(255)  DEFAULT NULL COMMENT '备注',
    created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_refund_no (refund_no),
    UNIQUE KEY uk_refund_request (request_id),
    KEY idx_refund_record_owner (owner_id, refunded_at),
    CONSTRAINT fk_refund_record_request FOREIGN KEY (request_id) REFERENCES refund_request (id),
    CONSTRAINT fk_refund_record_bill FOREIGN KEY (bill_id) REFERENCES bill (id),
    CONSTRAINT fk_refund_record_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT ck_refund_record_method CHECK (refund_method IN ('MOCK'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='退款流水表 D28';
