-- ============================================================
-- 住宅公寓管理系统 - 建库建表脚本
-- 对应论文 3.1 数据库设计（22 张表）
-- 环境：MySQL 8.0+ / InnoDB / utf8mb4
-- 执行方式：mysql -u root -p < 01_schema.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS apartment_management
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE apartment_management;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS notice_read;
DROP TABLE IF EXISTS login_log;
DROP TABLE IF EXISTS operation_log;
DROP TABLE IF EXISTS file_resource;
DROP TABLE IF EXISTS export_record;
DROP TABLE IF EXISTS dialogue_record;
DROP TABLE IF EXISTS dialogue_session;
DROP TABLE IF EXISTS consultation_knowledge;
DROP TABLE IF EXISTS vehicle_registration;
DROP TABLE IF EXISTS visitor_reservation;
DROP TABLE IF EXISTS access_permission;
DROP TABLE IF EXISTS access_area;
DROP TABLE IF EXISTS checkin_voucher;
DROP TABLE IF EXISTS stay_record;
DROP TABLE IF EXISTS approval_record;
DROP TABLE IF EXISTS housing_application;
DROP TABLE IF EXISTS notice;
DROP TABLE IF EXISTS room;
DROP TABLE IF EXISTS building;
DROP TABLE IF EXISTS resident_profile;
DROP TABLE IF EXISTS knowledge_category;
DROP TABLE IF EXISTS sys_account;

SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- 支撑表：知识分类（D12）
-- ------------------------------------------------------------
CREATE TABLE knowledge_category (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '分类编号',
    category_code   VARCHAR(32)  NOT NULL COMMENT '分类编码',
    category_name   VARCHAR(64)  NOT NULL COMMENT '分类名称',
    display_order   INT          NOT NULL DEFAULT 0 COMMENT '显示顺序',
    category_status VARCHAR(16)  NOT NULL DEFAULT 'ENABLED' COMMENT '分类状态 ENABLED/DISABLED',
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_code (category_code),
    CONSTRAINT ck_category_status CHECK (category_status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='知识分类表 D12';

-- ------------------------------------------------------------
-- D1 账号信息表
-- ------------------------------------------------------------
CREATE TABLE sys_account (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '账号编号',
    username      VARCHAR(50)  NOT NULL COMMENT '用户名',
    password_hash VARCHAR(100) NOT NULL COMMENT '口令加盐摘要（BCrypt）',
    role          VARCHAR(16)  NOT NULL COMMENT '角色 ADMIN/OPERATOR/OWNER',
    audit_status  VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT '审核状态 PENDING/APPROVED/REJECTED',
    account_status VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT '账号状态 ENABLED/DISABLED',
    display_name  VARCHAR(50)  NOT NULL COMMENT '显示名称',
    avatar_path   VARCHAR(255)          DEFAULT NULL COMMENT '头像文件标识',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_account_role_audit (role, audit_status),
    CONSTRAINT ck_account_role CHECK (role IN ('ADMIN', 'OPERATOR', 'OWNER')),
    CONSTRAINT ck_account_audit CHECK (audit_status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT ck_account_status CHECK (account_status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='账号信息表 D1';

-- ------------------------------------------------------------
-- D2 住户档案表
-- ------------------------------------------------------------
CREATE TABLE resident_profile (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '档案编号',
    owner_id      BIGINT      NOT NULL COMMENT '业主账号编号',
    real_name     VARCHAR(50) NOT NULL COMMENT '姓名',
    phone         VARCHAR(20) NOT NULL COMMENT '联系方式',
    identity_ref  VARCHAR(64)          DEFAULT NULL COMMENT '身份核验材料文件标识',
    verify_status VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '核验状态 PENDING/APPROVED/REJECTED',
    updated_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_profile_owner (owner_id),
    KEY idx_profile_verify (verify_status),
    CONSTRAINT fk_profile_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT ck_profile_verify CHECK (verify_status IN ('PENDING', 'APPROVED', 'REJECTED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='住户档案表 D2';

-- ------------------------------------------------------------
-- D3 楼宇信息表
-- ------------------------------------------------------------
CREATE TABLE building (
    id              BIGINT      NOT NULL AUTO_INCREMENT COMMENT '楼宇编号',
    building_code   VARCHAR(32) NOT NULL COMMENT '楼宇编码',
    building_name   VARCHAR(64) NOT NULL COMMENT '楼宇名称',
    address_desc    VARCHAR(255)         DEFAULT NULL COMMENT '地址说明',
    building_status VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT '楼宇状态 ENABLED/DISABLED',
    created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_building_code (building_code),
    CONSTRAINT ck_building_status CHECK (building_status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='楼宇信息表 D3';

-- ------------------------------------------------------------
-- D4 房间信息表
-- ------------------------------------------------------------
CREATE TABLE room (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '房间编号',
    building_id  BIGINT       NOT NULL COMMENT '所属楼宇编号',
    room_number  VARCHAR(32)  NOT NULL COMMENT '房间号',
    layout_desc  VARCHAR(64)           DEFAULT NULL COMMENT '户型说明',
    use_status   VARCHAR(16)  NOT NULL DEFAULT 'VACANT' COMMENT '使用状态 VACANT/OCCUPIED/DISABLED',
    public_desc  VARCHAR(255)          DEFAULT NULL COMMENT '公开房源说明',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_room_building_number (building_id, room_number),
    KEY idx_room_building_status (building_id, use_status),
    CONSTRAINT fk_room_building FOREIGN KEY (building_id) REFERENCES building (id),
    CONSTRAINT ck_room_status CHECK (use_status IN ('VACANT', 'OCCUPIED', 'DISABLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='房间信息表 D4';

-- ------------------------------------------------------------
-- D11 公告信息表
-- ------------------------------------------------------------
CREATE TABLE notice (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '公告编号',
    title        VARCHAR(120) NOT NULL COMMENT '公告标题',
    content      TEXT         NOT NULL COMMENT '公告正文',
    publisher_id BIGINT       NOT NULL COMMENT '发布管理员账号编号',
    publish_at   DATETIME              DEFAULT NULL COMMENT '发布时间',
    effective_at DATETIME     NOT NULL COMMENT '生效时间',
    expire_at    DATETIME              DEFAULT NULL COMMENT '失效时间',
    notice_status VARCHAR(16) NOT NULL DEFAULT 'DRAFT' COMMENT '公告状态 DRAFT/PUBLISHED/DISABLED',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_notice_status_effective (notice_status, effective_at),
    CONSTRAINT fk_notice_publisher FOREIGN KEY (publisher_id) REFERENCES sys_account (id),
    CONSTRAINT ck_notice_status CHECK (notice_status IN ('DRAFT', 'PUBLISHED', 'DISABLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='公告信息表 D11';

-- ------------------------------------------------------------
-- D5 业务申请表（入住 / 退房）
-- ------------------------------------------------------------
CREATE TABLE housing_application (
    id                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '申请编号',
    application_type   VARCHAR(16)  NOT NULL COMMENT '申请类型 CHECK_IN/CHECK_OUT',
    owner_id           BIGINT       NOT NULL COMMENT '业主账号编号',
    room_id            BIGINT       NOT NULL COMMENT '目标房间编号',
    related_stay_id    BIGINT                DEFAULT NULL COMMENT '关联入住编号（退房申请必填）',
    request_key        VARCHAR(64)  NOT NULL COMMENT '请求标识（幂等）',
    remark             VARCHAR(255)          DEFAULT NULL COMMENT '申请说明',
    application_status VARCHAR(16)  NOT NULL DEFAULT 'SUBMITTED' COMMENT '申请状态 SUBMITTED/APPROVED/REJECTED/COMPLETED',
    submitted_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    updated_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_application_request (owner_id, request_key),
    KEY idx_application_owner_time (owner_id, submitted_at),
    KEY idx_application_status_time (application_status, submitted_at),
    CONSTRAINT fk_application_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT fk_application_room FOREIGN KEY (room_id) REFERENCES room (id),
    CONSTRAINT ck_application_type CHECK (application_type IN ('CHECK_IN', 'CHECK_OUT')),
    CONSTRAINT ck_application_status CHECK (application_status IN ('SUBMITTED', 'APPROVED', 'REJECTED', 'COMPLETED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='业务申请表 D5';

-- ------------------------------------------------------------
-- D6 审批记录表
-- ------------------------------------------------------------
CREATE TABLE approval_record (
    id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '审批编号',
    application_id   BIGINT       NOT NULL COMMENT '申请编号',
    admin_id         BIGINT       NOT NULL COMMENT '处理管理员账号编号',
    process_stage    VARCHAR(16)  NOT NULL COMMENT '处理阶段 REVIEW/COMPLETE',
    process_result   VARCHAR(16)  NOT NULL COMMENT '处理结果 APPROVED/REJECTED/COMPLETED',
    opinion          VARCHAR(255)          DEFAULT NULL COMMENT '处理意见',
    processed_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '处理时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_approval_app_stage (application_id, process_stage),
    KEY idx_approval_admin_time (admin_id, processed_at),
    CONSTRAINT fk_approval_application FOREIGN KEY (application_id) REFERENCES housing_application (id),
    CONSTRAINT fk_approval_admin FOREIGN KEY (admin_id) REFERENCES sys_account (id),
    CONSTRAINT ck_approval_stage CHECK (process_stage IN ('REVIEW', 'COMPLETE'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='审批记录表 D6';

-- ------------------------------------------------------------
-- D7 入住记录表
-- ------------------------------------------------------------
CREATE TABLE stay_record (
    id                     BIGINT      NOT NULL AUTO_INCREMENT COMMENT '入住编号',
    checkin_application_id BIGINT      NOT NULL COMMENT '入住申请编号',
    owner_id               BIGINT      NOT NULL COMMENT '业主账号编号',
    room_id                BIGINT      NOT NULL COMMENT '房间编号',
    actual_checkin_at      DATETIME    NOT NULL COMMENT '实际入住时间',
    actual_checkout_at     DATETIME             DEFAULT NULL COMMENT '实际退房时间',
    stay_status            VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '入住状态 ACTIVE/CLOSED',
    PRIMARY KEY (id),
    UNIQUE KEY uk_stay_application (checkin_application_id),
    KEY idx_stay_room_status (room_id, stay_status),
    KEY idx_stay_owner_status (owner_id, stay_status),
    CONSTRAINT fk_stay_application FOREIGN KEY (checkin_application_id) REFERENCES housing_application (id),
    CONSTRAINT fk_stay_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT fk_stay_room FOREIGN KEY (room_id) REFERENCES room (id),
    CONSTRAINT ck_stay_status CHECK (stay_status IN ('ACTIVE', 'CLOSED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='入住记录表 D7';

-- ------------------------------------------------------------
-- 入住凭证表（由 D7 派生）
-- ------------------------------------------------------------
CREATE TABLE checkin_voucher (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '凭证编号',
    stay_id        BIGINT       NOT NULL COMMENT '关联入住编号',
    voucher_code   VARCHAR(64)  NOT NULL COMMENT '凭证编码',
    file_key       VARCHAR(64)           DEFAULT NULL COMMENT '文件标识',
    issued_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '签发时间',
    voucher_status VARCHAR(16)  NOT NULL DEFAULT 'VALID' COMMENT '凭证状态 VALID/INVALID',
    expire_at      DATETIME              DEFAULT NULL COMMENT '失效时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_voucher_code (voucher_code),
    KEY idx_voucher_stay_status (stay_id, voucher_status),
    CONSTRAINT fk_voucher_stay FOREIGN KEY (stay_id) REFERENCES stay_record (id),
    CONSTRAINT ck_voucher_status CHECK (voucher_status IN ('VALID', 'INVALID'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='入住凭证表';

-- ------------------------------------------------------------
-- 门禁区域表（D8 引用）
-- ------------------------------------------------------------
CREATE TABLE access_area (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '区域编号',
    area_code     VARCHAR(32) NOT NULL COMMENT '区域编码',
    area_name     VARCHAR(64) NOT NULL COMMENT '区域名称',
    building_id   BIGINT      NOT NULL COMMENT '所属楼宇编号',
    area_status   VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT '区域状态 ENABLED/DISABLED',
    created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_area_code (area_code),
    KEY idx_area_building_status (building_id, area_status),
    CONSTRAINT fk_area_building FOREIGN KEY (building_id) REFERENCES building (id),
    CONSTRAINT ck_area_status CHECK (area_status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='门禁区域表';

-- ------------------------------------------------------------
-- D8 门禁权限表
-- ------------------------------------------------------------
CREATE TABLE access_permission (
    id                BIGINT      NOT NULL AUTO_INCREMENT COMMENT '权限编号',
    stay_id           BIGINT      NOT NULL COMMENT '关联入住编号',
    owner_id          BIGINT      NOT NULL COMMENT '授权对象账号编号',
    access_scope      VARCHAR(64) NOT NULL COMMENT '授权区域编码',
    effective_at      DATETIME    NOT NULL COMMENT '生效时间',
    expire_at         DATETIME             DEFAULT NULL COMMENT '失效时间',
    permission_status VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '权限状态 PENDING/VALID/INVALID',
    updated_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_permission_stay_status (stay_id, permission_status),
    KEY idx_permission_owner (owner_id),
    CONSTRAINT fk_permission_stay FOREIGN KEY (stay_id) REFERENCES stay_record (id),
    CONSTRAINT fk_permission_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT ck_permission_status CHECK (permission_status IN ('PENDING', 'VALID', 'INVALID'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='门禁权限表 D8';

-- ------------------------------------------------------------
-- D9 访客预约表
-- ------------------------------------------------------------
CREATE TABLE visitor_reservation (
    id                BIGINT      NOT NULL AUTO_INCREMENT COMMENT '预约编号',
    owner_id          BIGINT      NOT NULL COMMENT '预约业主账号编号',
    stay_id           BIGINT      NOT NULL COMMENT '关联入住编号',
    visitor_name      VARCHAR(50) NOT NULL COMMENT '访客姓名',
    visitor_phone     VARCHAR(20) NOT NULL COMMENT '联系电话',
    expected_arrive_at DATETIME   NOT NULL COMMENT '预计到访时间',
    visit_reason      VARCHAR(255)         DEFAULT NULL COMMENT '访问理由',
    record_status     VARCHAR(16) NOT NULL DEFAULT 'SUBMITTED' COMMENT '记录状态 SUBMITTED/CONFIRMED/CANCELLED',
    created_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_visitor_owner_time (owner_id, created_at),
    KEY idx_visitor_status (record_status),
    CONSTRAINT fk_visitor_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT fk_visitor_stay FOREIGN KEY (stay_id) REFERENCES stay_record (id),
    CONSTRAINT ck_visitor_status CHECK (record_status IN ('SUBMITTED', 'CONFIRMED', 'CANCELLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='访客预约表 D9';

-- ------------------------------------------------------------
-- D10 车辆登记表
-- ------------------------------------------------------------
CREATE TABLE vehicle_registration (
    id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '登记编号',
    owner_id     BIGINT      NOT NULL COMMENT '业主账号编号',
    stay_id      BIGINT      NOT NULL COMMENT '关联入住编号',
    plate_number VARCHAR(20) NOT NULL COMMENT '车牌号码',
    vehicle_type VARCHAR(32)          DEFAULT NULL COMMENT '车辆类型',
    entry_at     DATETIME    NOT NULL COMMENT '登记入库时间',
    record_status VARCHAR(16) NOT NULL DEFAULT 'SUBMITTED' COMMENT '记录状态 SUBMITTED/CONFIRMED/CANCELLED',
    created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_vehicle_owner_time (owner_id, created_at),
    KEY idx_vehicle_plate (plate_number),
    CONSTRAINT fk_vehicle_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT fk_vehicle_stay FOREIGN KEY (stay_id) REFERENCES stay_record (id),
    CONSTRAINT ck_vehicle_status CHECK (record_status IN ('SUBMITTED', 'CONFIRMED', 'CANCELLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='车辆登记表 D10';

-- ------------------------------------------------------------
-- D12 咨询知识表
-- ------------------------------------------------------------
CREATE TABLE consultation_knowledge (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '知识编号',
    category_id       BIGINT       NOT NULL COMMENT '分类编号',
    standard_question VARCHAR(120) NOT NULL COMMENT '标准问题',
    keywords          VARCHAR(255) NOT NULL COMMENT '检索关键词（逗号分隔）',
    answer_text       TEXT         NOT NULL COMMENT '答复内容',
    apply_scope       VARCHAR(32)  NOT NULL DEFAULT 'COMMON' COMMENT '适用范围 COMMON/ROOM/APPLICATION',
    valid_status      VARCHAR(16)  NOT NULL DEFAULT 'ENABLED' COMMENT '有效状态 ENABLED/DISABLED',
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_knowledge_category (category_id, valid_status),
    CONSTRAINT fk_knowledge_category FOREIGN KEY (category_id) REFERENCES knowledge_category (id),
    CONSTRAINT ck_knowledge_status CHECK (valid_status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='咨询知识表 D12';

-- ------------------------------------------------------------
-- 咨询会话表（D13 归组）
-- ------------------------------------------------------------
CREATE TABLE dialogue_session (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '会话编号',
    owner_id      BIGINT       NOT NULL COMMENT '业主账号编号',
    session_title VARCHAR(120)          DEFAULT NULL COMMENT '会话标题',
    session_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '会话状态 ACTIVE/CLOSED',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_session_owner_time (owner_id, updated_at),
    CONSTRAINT fk_session_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT ck_session_status CHECK (session_status IN ('ACTIVE', 'CLOSED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='咨询会话表 D13';

-- ------------------------------------------------------------
-- D13 对话记录表
-- ------------------------------------------------------------
CREATE TABLE dialogue_record (
    id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '对话编号',
    session_id     BIGINT      NOT NULL COMMENT '会话编号',
    owner_id       BIGINT      NOT NULL COMMENT '咨询业主账号编号',
    question_text  VARCHAR(500) NOT NULL COMMENT '问题文本',
    answer_text    TEXT                 DEFAULT NULL COMMENT '答复文本',
    source_refs    VARCHAR(255)         DEFAULT NULL COMMENT '依据标识 JSON',
    process_result VARCHAR(16) NOT NULL DEFAULT 'ANSWERED' COMMENT '处理结果 ANSWERED/NO_MATCH',
    dialogue_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '对话时间',
    PRIMARY KEY (id),
    KEY idx_dialogue_session_time (session_id, dialogue_at),
    KEY idx_dialogue_owner_time (owner_id, dialogue_at),
    CONSTRAINT fk_dialogue_session FOREIGN KEY (session_id) REFERENCES dialogue_session (id),
    CONSTRAINT fk_dialogue_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT ck_dialogue_result CHECK (process_result IN ('ANSWERED', 'NO_MATCH'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='对话记录表 D13';

-- ------------------------------------------------------------
-- D14 导出记录表
-- ------------------------------------------------------------
CREATE TABLE export_record (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '导出编号',
    admin_id      BIGINT       NOT NULL COMMENT '导出管理员账号编号',
    stat_condition VARCHAR(500) NOT NULL COMMENT '统计条件 JSON',
    data_scope    VARCHAR(255)          DEFAULT NULL COMMENT '统计口径与字段范围',
    record_count  INT          NOT NULL DEFAULT 0 COMMENT '导出数据条数',
    exported_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '导出时间',
    file_token    VARCHAR(64)           DEFAULT NULL COMMENT '受控文件标识',
    process_result VARCHAR(16) NOT NULL DEFAULT 'SUCCESS' COMMENT '处理结果 SUCCESS/FAILED',
    PRIMARY KEY (id),
    KEY idx_export_admin_time (admin_id, exported_at),
    CONSTRAINT fk_export_admin FOREIGN KEY (admin_id) REFERENCES sys_account (id),
    CONSTRAINT ck_export_result CHECK (process_result IN ('SUCCESS', 'FAILED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='导出记录表 D14';

-- ------------------------------------------------------------
-- 文件资源表（D2/D7/D14 共同引用）
-- ------------------------------------------------------------
CREATE TABLE file_resource (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '文件编号',
    file_key      VARCHAR(64)  NOT NULL COMMENT '文件标识',
    owner_id      BIGINT                DEFAULT NULL COMMENT '归属账号编号',
    file_purpose  VARCHAR(32)  NOT NULL COMMENT '文件用途 IDENTITY/AVATAR/VOUCHER/REPORT',
    original_name VARCHAR(255)          DEFAULT NULL COMMENT '原文件名',
    storage_path  VARCHAR(255) NOT NULL COMMENT '存储路径',
    file_status   VARCHAR(16)  NOT NULL DEFAULT 'VALID' COMMENT '文件状态 VALID/INVALID',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_file_key (file_key),
    KEY idx_file_owner_purpose (owner_id, file_purpose),
    CONSTRAINT fk_file_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id),
    CONSTRAINT ck_file_status CHECK (file_status IN ('VALID', 'INVALID'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='文件资源表';

-- ------------------------------------------------------------
-- 后台操作日志表
-- ------------------------------------------------------------
CREATE TABLE operation_log (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志编号',
    admin_id       BIGINT       NOT NULL COMMENT '管理员账号编号',
    biz_module     VARCHAR(32)  NOT NULL COMMENT '业务模块',
    action_name    VARCHAR(64)  NOT NULL COMMENT '操作名称',
    biz_id         BIGINT                DEFAULT NULL COMMENT '业务编号',
    process_result VARCHAR(16)  NOT NULL DEFAULT 'SUCCESS' COMMENT '处理结果 SUCCESS/FAILED',
    operated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_operation_admin_time (admin_id, operated_at),
    CONSTRAINT fk_operation_admin FOREIGN KEY (admin_id) REFERENCES sys_account (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='后台操作日志表';

-- ------------------------------------------------------------
-- 登录日志表
-- ------------------------------------------------------------
CREATE TABLE login_log (
    id               BIGINT      NOT NULL AUTO_INCREMENT COMMENT '日志编号',
    account_id       BIGINT               DEFAULT NULL COMMENT '账号编号（登录失败时可能为空）',
    login_identifier VARCHAR(50) NOT NULL COMMENT '登录标识（用户名）',
    login_result     VARCHAR(16) NOT NULL COMMENT '登录结果 SUCCESS/FAILED',
    fail_reason_code VARCHAR(32)          DEFAULT NULL COMMENT '失败原因码',
    login_at         DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
    PRIMARY KEY (id),
    KEY idx_login_account_time (account_id, login_at),
    CONSTRAINT fk_login_account FOREIGN KEY (account_id) REFERENCES sys_account (id),
    CONSTRAINT ck_login_result CHECK (login_result IN ('SUCCESS', 'FAILED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='登录日志表';

-- ------------------------------------------------------------
-- 公告阅读记录表
-- ------------------------------------------------------------
CREATE TABLE notice_read (
    id             BIGINT   NOT NULL AUTO_INCREMENT COMMENT '阅读编号',
    notice_id      BIGINT   NOT NULL COMMENT '公告编号',
    owner_id       BIGINT   NOT NULL COMMENT '业主账号编号',
    first_read_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '首次阅读时间',
    last_read_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最近阅读时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_notice_read (notice_id, owner_id),
    KEY idx_notice_read_owner (owner_id),
    CONSTRAINT fk_read_notice FOREIGN KEY (notice_id) REFERENCES notice (id),
    CONSTRAINT fk_read_owner FOREIGN KEY (owner_id) REFERENCES sys_account (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='公告阅读记录表';
