-- ============================================================
-- 07_demo_reset.sql   演示数据重置脚本（可反复执行 / 幂等）
-- ------------------------------------------------------------
-- 【用途】
--   把"交易类"数据全部清空，再用 02/03 号 seed 中真实存在的账号、
--   楼栋、房间、收费标准重建一套干净、时间跟随当天的演示数据，
--   方便答辩 / 录屏 / 现场演示前快速把库恢复到同一个初始状态。
--
-- 【执行方式】PowerShell（必须显式 -Encoding UTF8，否则中文会乱码）
--   Get-Content .\sql\07_demo_reset.sql -Raw -Encoding UTF8 | `
--     & "C:\ServBay\packages\mysql\8.4\bin\mysql.exe" -h 127.0.0.1 -P 3306 `
--       -uroot --password=ServBay.dev -D apartment_management --default-character-set=utf8mb4
--
-- 【会清空的表（只删数据，不改结构）】
--   refund_record、refund_request、payment_record、payment_order、bill、
--   checkin_voucher、access_permission、visitor_reservation、vehicle_registration、
--   stay_record、approval_record、housing_application、operation_log、notice_read
--
-- 【不会改动的表 / 数据】
--   sys_account、resident_profile、building、room（仅把 OCCUPIED 复位为 VACANT，
--   房间号、面积、月租金、停用状态等基础资料原样保留）、access_area、notice、
--   fee_rule、knowledge_category、consultation_knowledge、dialogue_session、
--   dialogue_record、export_record、file_resource、login_log，
--   以及 sql/backup/ 目录下的任何备份文件（脚本不读写备份）。
--
-- 【幂等做法】
--   1. 先按外键依赖倒序 DELETE 清空交易表（并发安全性由会话内 FOREIGN_KEY_CHECKS=0 保证，
--      脚本结束前恢复为 1）；
--   2. 再用固定主键 + 固定单据编号 INSERT，行集合完全可复现；
--   3. 所有"当月/上月"的所属期、入住时间都取自 CURDATE()，任何时候执行都是当期账。
--   因此重复执行只会得到同一批数据：条数不翻倍、不会撞唯一键。
-- ============================================================

USE apartment_management;
SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;
START TRANSACTION;

-- ------------------------------------------------------------
-- 1. 清空交易类数据（顺序：子表 -> 父表，便于阅读）
-- ------------------------------------------------------------
DELETE FROM notice_read;              -- 公告阅读记录
DELETE FROM operation_log;            -- 后台操作日志
DELETE FROM refund_record;            -- 退款流水
DELETE FROM refund_request;           -- 退款申请
DELETE FROM payment_record;           -- 缴费流水
DELETE FROM payment_order;            -- 支付订单
DELETE FROM bill;                     -- 账单
DELETE FROM checkin_voucher;          -- 入住凭证
DELETE FROM access_permission;        -- 门禁权限
DELETE FROM visitor_reservation;      -- 访客预约
DELETE FROM vehicle_registration;     -- 车辆登记
DELETE FROM stay_record;              -- 入住记录
DELETE FROM approval_record;          -- 审批记录
DELETE FROM housing_application;      -- 入住 / 退房申请

-- ------------------------------------------------------------
-- 2. 房间使用状态复位：已入住 -> 空置
--    停用（DISABLED，如"待维修"房间）属于基础资料，保持原状不动
-- ------------------------------------------------------------
UPDATE room SET use_status = 'VACANT' WHERE use_status = 'OCCUPIED';

-- ------------------------------------------------------------
-- 3. 当期时间变量（跟随服务器当天日期，脚本可长期反复使用）
-- ------------------------------------------------------------
SET @period      = DATE_FORMAT(CURDATE(), '%Y-%m');                    -- 当月，如 2026-12
SET @prev_period = DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m'); -- 上一个自然月
SET @cur_due     = DATE_ADD(CURDATE(), INTERVAL 10 DAY);               -- 当月缴费截止日：今天起 10 天，避免一执行就显示逾期
SET @prev_due    = DATE_FORMAT(CURDATE() - INTERVAL 1 MONTH, '%Y-%m-10');

-- ------------------------------------------------------------
-- 4. 入住申请：3 条已完成（对应 3 条入住记录）+ 1 条待审批
--    业主/房间全部取自 seed，房间均为空置且在 3 个不同楼栋：
--      zhangwei -> 房间 7  （B 栋 301，月租 3200，面积 73）
--      chenchen -> 房间 11 （C 栋 201，月租 3200，面积 88）
--      zhaomin  -> 房间 15 （D 栋 201，月租 3200，面积 58）
--    待审批申请：zhaoxue -> 房间 18（D 栋 302，空置）
-- ------------------------------------------------------------
INSERT INTO housing_application
    (id, application_type, owner_id, room_id, related_stay_id, request_key, remark,
     application_status, submitted_at, updated_at)
SELECT 1, 'CHECK_IN', a.id, 7, NULL, CONCAT('demo-reset-ci-', a.username),
       '演示数据：B 栋 301 首次入住', 'COMPLETED',
       TIMESTAMP(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '09:10:00'),
       TIMESTAMP(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '09:40:00')
FROM sys_account a WHERE a.username = 'zhangwei'
UNION ALL
SELECT 2, 'CHECK_IN', a.id, 11, NULL, CONCAT('demo-reset-ci-', a.username),
       '演示数据：C 栋 201 首次入住', 'COMPLETED',
       TIMESTAMP(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '09:10:00'),
       TIMESTAMP(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '09:40:00')
FROM sys_account a WHERE a.username = 'chenchen'
UNION ALL
SELECT 3, 'CHECK_IN', a.id, 15, NULL, CONCAT('demo-reset-ci-', a.username),
       '演示数据：D 栋 201 首次入住', 'COMPLETED',
       TIMESTAMP(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '09:10:00'),
       TIMESTAMP(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '09:40:00')
FROM sys_account a WHERE a.username = 'zhaomin'
UNION ALL
SELECT 4, 'CHECK_IN', a.id, 18, NULL, CONCAT('demo-reset-ci-', a.username),
       '演示数据：待审批的入住申请', 'SUBMITTED',
       TIMESTAMP(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '11:00:00'),
       TIMESTAMP(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '11:00:00')
FROM sys_account a WHERE a.username = 'zhaoxue';

-- ------------------------------------------------------------
-- 5. 审批记录：已完成申请各补 REVIEW(APPROVED) + COMPLETE(COMPLETED)
--    唯一键 uk_approval_app_stage(application_id, process_stage) 保证一阶段一条
-- ------------------------------------------------------------
INSERT INTO approval_record
    (id, application_id, admin_id, process_stage, process_result, opinion, processed_at)
SELECT ha.id * 2 - 1, ha.id, 1, 'REVIEW', 'APPROVED', '演示数据：身份材料齐全，同意入住',
       TIMESTAMP(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '09:25:00')
FROM housing_application ha
WHERE ha.id IN (1, 2, 3) AND ha.application_status = 'COMPLETED';

INSERT INTO approval_record
    (id, application_id, admin_id, process_stage, process_result, opinion, processed_at)
SELECT ha.id * 2, ha.id, 1, 'COMPLETE', 'COMPLETED', '演示数据：现场确认完成，已交付钥匙',
       TIMESTAMP(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '09:40:00')
FROM housing_application ha
WHERE ha.id IN (1, 2, 3) AND ha.application_status = 'COMPLETED';

-- ------------------------------------------------------------
-- 6. 入住记录：本月办理入住，状态 ACTIVE
--    主键与入住申请编号一一对应（1/2/3），便于溯源
-- ------------------------------------------------------------
INSERT INTO stay_record
    (id, checkin_application_id, owner_id, room_id, actual_checkin_at, actual_checkout_at, stay_status)
SELECT ha.id, ha.id, ha.owner_id, ha.room_id,
       TIMESTAMP(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '09:40:00'), NULL, 'ACTIVE'
FROM housing_application ha
WHERE ha.id IN (1, 2, 3) AND ha.application_status = 'COMPLETED';

-- ------------------------------------------------------------
-- 7. 入住凭证：每位业主 1 张，状态 VALID
-- ------------------------------------------------------------
INSERT INTO checkin_voucher
    (id, stay_id, voucher_code, file_key, issued_at, voucher_status, expire_at)
SELECT s.id, s.id,
       CONCAT('VCH-DEMO-', DATE_FORMAT(CURDATE(), '%Y%m%d'), '-', LPAD(s.id, 4, '0')),
       NULL, s.actual_checkin_at, 'VALID', NULL
FROM stay_record s
WHERE s.stay_status = 'ACTIVE';

-- ------------------------------------------------------------
-- 8. 门禁权限：每位业主 1 条，授权到所在楼栋的单元门（*-GATE）
--    permission_status 取 01_schema.sql 定义的 PENDING/VALID/INVALID
-- ------------------------------------------------------------
INSERT INTO access_permission
    (id, stay_id, owner_id, access_scope, effective_at, expire_at, permission_status, updated_at)
SELECT s.id, s.id, s.owner_id, a.area_code, s.actual_checkin_at,
       DATE_ADD(s.actual_checkin_at, INTERVAL 1 YEAR), 'VALID', s.actual_checkin_at
FROM stay_record s
JOIN room r ON r.id = s.room_id
JOIN access_area a ON a.building_id = r.building_id AND a.area_code LIKE '%-GATE'
WHERE s.stay_status = 'ACTIVE';

-- ------------------------------------------------------------
-- 9. 账单：每位业主 4 张
--    ① 押金     ：金额 = 月租金，所属期 = 当月，已缴 PAID
--    ② 上月房租 ：金额 = 月租金，所属期 = 上月，已缴 PAID
--    ③ 当月房租 ：金额 = 月租金，所属期 = 当月，待缴 PENDING
--    ④ 当月物业费：金额 = 建筑面积 × 单价（ROOM > BUILDING > GLOBAL 匹配），待缴 PENDING
--    唯一键 uk_bill_room_fee_period(room_id, fee_type, period) 靠费用类型区分押金与房租
-- ------------------------------------------------------------
-- 9.1 押金（已缴）
INSERT INTO bill
    (id, bill_no, owner_id, room_id, stay_id, fee_type, fee_rule_id, period, amount,
     due_date, bill_status, source, remark, created_by, paid_at)
SELECT s.id, CONCAT('B', REPLACE(@period, '-', ''), 'D', s.id),
       s.owner_id, s.room_id, s.id, 'DEPOSIT', NULL, @period,
       r.monthly_rent, @cur_due, 'PAID', 'AUTO', '演示数据：入住押金（一个月租金）', NULL,
       CONCAT(@period, '-05 10:20:00')
FROM stay_record s
JOIN room r ON r.id = s.room_id
WHERE s.stay_status = 'ACTIVE' AND r.monthly_rent IS NOT NULL;

-- 9.2 上一个自然月房租（已缴）
INSERT INTO bill
    (id, bill_no, owner_id, room_id, stay_id, fee_type, fee_rule_id, period, amount,
     due_date, bill_status, source, remark, created_by, paid_at)
SELECT 3 + s.id, CONCAT('B', REPLACE(@prev_period, '-', ''), 'R', s.id),
       s.owner_id, s.room_id, s.id, 'RENT', NULL, @prev_period,
       r.monthly_rent, @prev_due, 'PAID', 'AUTO', '演示数据：上一个自然月房租', NULL,
       CONCAT(@prev_period, '-06 09:30:00')
FROM stay_record s
JOIN room r ON r.id = s.room_id
WHERE s.stay_status = 'ACTIVE' AND r.monthly_rent IS NOT NULL;

-- 9.3 当月房租（待缴）
INSERT INTO bill
    (id, bill_no, owner_id, room_id, stay_id, fee_type, fee_rule_id, period, amount,
     due_date, bill_status, source, remark, created_by, paid_at)
SELECT 6 + s.id, CONCAT('B', REPLACE(@period, '-', ''), 'R', s.id),
       s.owner_id, s.room_id, s.id, 'RENT', NULL, @period,
       r.monthly_rent, @cur_due, 'PENDING', 'AUTO', '演示数据：当月房租', NULL, NULL
FROM stay_record s
JOIN room r ON r.id = s.room_id
WHERE s.stay_status = 'ACTIVE' AND r.monthly_rent IS NOT NULL;

-- 9.4 当月物业费（待缴），按 ROOM > BUILDING > GLOBAL 的优先级匹配唯一一条启用规则
INSERT INTO bill
    (id, bill_no, owner_id, room_id, stay_id, fee_type, fee_rule_id, period, amount,
     due_date, bill_status, source, remark, created_by, paid_at)
SELECT 9 + s.id, CONCAT('B', REPLACE(@period, '-', ''), 'P', s.id),
       s.owner_id, s.room_id, s.id, 'PROPERTY', fr.id, @period,
       ROUND(r.area * fr.unit_price, 2), @cur_due, 'PENDING', 'AUTO',
       '演示数据：当月物业费（建筑面积 × 单价）', NULL, NULL
FROM stay_record s
JOIN room r ON r.id = s.room_id
JOIN fee_rule fr ON fr.id = (
        SELECT fr2.id
        FROM fee_rule fr2
        WHERE fr2.fee_type = 'PROPERTY' AND fr2.enabled = 1
          AND ((fr2.scope_type = 'ROOM'     AND fr2.room_id = r.id)
            OR (fr2.scope_type = 'BUILDING' AND fr2.building_id = r.building_id)
            OR  fr2.scope_type = 'GLOBAL')
        ORDER BY FIELD(fr2.scope_type, 'ROOM', 'BUILDING', 'GLOBAL'), fr2.id
        LIMIT 1)
WHERE s.stay_status = 'ACTIVE' AND r.area IS NOT NULL;

-- ------------------------------------------------------------
-- 10. 已缴账单配套支付订单（order_status=PAID，channel=MOCK）与缴费流水
--     订单号 / 流水号 / 幂等键都由账单编号派生，天然唯一
-- ------------------------------------------------------------
INSERT INTO payment_order
    (id, order_no, bill_id, owner_id, amount, channel, order_status, request_key, paid_at)
SELECT b.id, CONCAT('MOCK', REPLACE(b.period, '-', ''), 'B', LPAD(b.id, 3, '0')),
       b.id, b.owner_id, b.amount, 'MOCK', 'PAID',
       CONCAT('demo-reset-bill-', b.id), b.paid_at
FROM bill b
WHERE b.bill_status = 'PAID';

INSERT INTO payment_record
    (id, order_id, bill_id, owner_id, amount, record_no, pay_method, paid_at, remark)
SELECT o.id, o.id, o.bill_id, o.owner_id, o.amount,
       CONCAT('PR', REPLACE(b.period, '-', ''), 'B', LPAD(b.id, 3, '0')),
       'MOCK', o.paid_at, '演示数据：模拟支付'
FROM payment_order o
JOIN bill b ON b.id = o.bill_id;

-- ------------------------------------------------------------
-- 11. 访客预约 1 条（zhangwei 的入住记录）、车辆登记 1 条
--     状态值严格取 01_schema.sql：SUBMITTED / CONFIRMED / CANCELLED
-- ------------------------------------------------------------
INSERT INTO visitor_reservation
    (id, owner_id, stay_id, visitor_name, visitor_phone, expected_arrive_at, visit_reason,
     record_status, created_at)
SELECT 1, s.owner_id, s.id, '刘洋', '13900000001',
       TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 2 DAY), '15:00:00'), '朋友来访', 'SUBMITTED', NOW()
FROM stay_record s WHERE s.id = 1;

INSERT INTO vehicle_registration
    (id, owner_id, stay_id, plate_number, vehicle_type, entry_at, record_status, created_at)
SELECT 1, s.owner_id, s.id, '京A12345', '小型轿车',
       TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 1 DAY), '08:15:00'), 'CONFIRMED', NOW()
FROM stay_record s WHERE s.id = 1;

-- ------------------------------------------------------------
-- 12. 房间占用状态与入住记录保持一致
-- ------------------------------------------------------------
UPDATE room r
JOIN stay_record s ON s.room_id = r.id AND s.stay_status = 'ACTIVE'
SET r.use_status = 'OCCUPIED';

COMMIT;
SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- 13. 结果核对：各类数据条数（重复执行时数值应完全一致）
-- ------------------------------------------------------------
SELECT '账单' AS 数据类别, COUNT(*) AS 条数 FROM bill
UNION ALL SELECT '支付订单', COUNT(*) FROM payment_order
UNION ALL SELECT '缴费流水', COUNT(*) FROM payment_record
UNION ALL SELECT '退款申请', COUNT(*) FROM refund_request
UNION ALL SELECT '退款流水', COUNT(*) FROM refund_record
UNION ALL SELECT '入住申请', COUNT(*) FROM housing_application
UNION ALL SELECT '审批记录', COUNT(*) FROM approval_record
UNION ALL SELECT '入住记录', COUNT(*) FROM stay_record
UNION ALL SELECT '入住凭证', COUNT(*) FROM checkin_voucher
UNION ALL SELECT '门禁权限', COUNT(*) FROM access_permission
UNION ALL SELECT '访客预约', COUNT(*) FROM visitor_reservation
UNION ALL SELECT '车辆登记', COUNT(*) FROM vehicle_registration
UNION ALL SELECT '操作日志', COUNT(*) FROM operation_log
UNION ALL SELECT '公告阅读', COUNT(*) FROM notice_read
UNION ALL SELECT '房间-OCCUPIED', COUNT(*) FROM room WHERE use_status = 'OCCUPIED'
UNION ALL SELECT '房间-VACANT', COUNT(*) FROM room WHERE use_status = 'VACANT';

-- 账单状态分布
SELECT bill_status AS 账单状态, COUNT(*) AS 条数, SUM(amount) AS 金额合计
FROM bill GROUP BY bill_status ORDER BY bill_status;

-- 业主账单明细（核对金额与费用类型）
SELECT b.id, sa.username AS 业主, b.fee_type AS 费用类型, b.period AS 所属期,
       b.amount AS 金额, b.due_date AS 截止日, b.bill_status AS 状态, b.bill_no AS 账单编号
FROM bill b
JOIN sys_account sa ON sa.id = b.owner_id
ORDER BY b.id;
