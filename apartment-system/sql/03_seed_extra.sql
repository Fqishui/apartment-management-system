-- ============================================================
-- 住宅公寓管理系统 追加演示数据（03）
-- 目的：让两端页面的统计、列表、时间线更接近真实社区
-- 特点：全部使用显式主键 + INSERT IGNORE，可重复执行不产生重复数据
-- 说明：密码哈希与演示账号一致，统一为 123456
-- ============================================================
SET NAMES utf8mb4;
START TRANSACTION;

-- ---------- 1. D 栋楼宇与房源 ----------
INSERT IGNORE INTO building (id, building_code, building_name, address_desc, building_status, created_at)
VALUES (4, 'D', 'D 栋', '园区西侧，近 4 号门', 'ENABLED', '2026-05-18 09:00:00');

INSERT IGNORE INTO room (id, building_id, room_number, layout_desc, use_status, public_desc, updated_at) VALUES
(13, 4, '101', '一室一厅 / 38㎡', 'VACANT', '朝南，近 4 号门', '2026-05-18 09:10:00'),
(14, 4, '102', '一室一厅 / 38㎡', 'VACANT', '朝南，独立厨房', '2026-05-18 09:10:00'),
(15, 4, '201', '两室一厅 / 56㎡', 'VACANT', '南北通透，带阳台', '2026-05-18 09:10:00'),
(16, 4, '202', '两室一厅 / 56㎡', 'VACANT', '朝南，近儿童活动区', '2026-05-18 09:10:00'),
(17, 4, '301', '两室一厅 / 72㎡', 'VACANT', '高层视野开阔', '2026-05-18 09:10:00'),
(18, 4, '302', '三室一厅 / 89㎡', 'VACANT', '顶层带露台', '2026-05-18 09:10:00');

INSERT IGNORE INTO access_area (id, area_code, area_name, building_id, area_status, created_at)
VALUES (5, 'D-GATE', 'D 栋单元门', 4, 'ENABLED', '2026-05-18 09:20:00');

-- ---------- 2. 业主账号（密码均为 123456） ----------
INSERT IGNORE INTO sys_account (id, username, password_hash, role, audit_status, account_status, display_name, avatar_path, created_at, updated_at) VALUES
(7, 'chenchen', '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OWNER', 'APPROVED', 'ENABLED', '陈晨', NULL, '2026-08-20 09:15:00', '2026-08-21 10:00:00'),
(8, 'zhaomin', '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OWNER', 'APPROVED', 'ENABLED', '赵敏', NULL, '2026-10-02 14:20:00', '2026-10-03 09:30:00'),
(9, 'sunyue', '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OWNER', 'APPROVED', 'ENABLED', '孙悦', NULL, '2026-10-25 10:40:00', '2026-10-26 11:00:00'),
(10, 'zhoujie', '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OWNER', 'APPROVED', 'ENABLED', '周杰', NULL, '2026-03-20 09:00:00', '2026-03-22 15:10:00'),
(11, 'wujing', '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OWNER', 'PENDING', 'ENABLED', '吴静', NULL, '2026-12-11 20:10:00', '2026-12-11 20:10:00'),
(12, 'liuyang', '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OWNER', 'PENDING', 'ENABLED', '刘洋', NULL, '2026-12-12 09:30:00', '2026-12-12 09:30:00'),
(13, 'huangli', '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OWNER', 'APPROVED', 'ENABLED', '黄丽', NULL, '2026-12-06 16:20:00', '2026-12-07 09:00:00'),
(14, 'xulei', '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OWNER', 'APPROVED', 'ENABLED', '徐磊', NULL, '2026-12-05 11:05:00', '2026-12-06 10:20:00'),
(15, 'zhengkai', '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OWNER', 'APPROVED', 'ENABLED', '郑凯', NULL, '2026-11-15 10:10:00', '2026-11-16 09:40:00'),
(16, 'fengxue', '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OWNER', 'APPROVED', 'ENABLED', '冯雪', NULL, '2026-11-10 13:30:00', '2026-11-11 09:10:00');

INSERT IGNORE INTO resident_profile (id, owner_id, real_name, phone, identity_ref, verify_status, updated_at) VALUES
(4, 7, '陈晨', '13800000007', NULL, 'APPROVED', '2026-08-21 10:00:00'),
(5, 8, '赵敏', '13800000008', NULL, 'APPROVED', '2026-10-03 09:30:00'),
(6, 9, '孙悦', '13800000009', NULL, 'APPROVED', '2026-10-26 11:00:00'),
(7, 10, '周杰', '13800000010', NULL, 'APPROVED', '2026-03-22 15:10:00'),
(8, 11, '吴静', '13800000011', NULL, 'PENDING', '2026-12-11 20:10:00'),
(9, 12, '刘洋', '13800000012', NULL, 'PENDING', '2026-12-12 09:30:00'),
(10, 13, '黄丽', '13800000013', NULL, 'APPROVED', '2026-12-07 09:00:00'),
(11, 14, '徐磊', '13800000014', NULL, 'APPROVED', '2026-12-06 10:20:00'),
(12, 15, '郑凯', '13800000015', NULL, 'APPROVED', '2026-11-16 09:40:00'),
(13, 16, '冯雪', '13800000016', NULL, 'APPROVED', '2026-11-11 09:10:00');

-- ---------- 3. 入住 / 退房申请（跨月份，便于趋势图） ----------
INSERT IGNORE INTO housing_application (id, application_type, owner_id, room_id, related_stay_id, request_key, remark, application_status, submitted_at, updated_at) VALUES
(5, 'CHECK_IN', 7, 6, NULL, 'seed-app-5', '本人独自居住，希望 9 月初入住', 'COMPLETED', '2026-08-25 10:12:00', '2026-09-01 09:40:00'),
(6, 'CHECK_IN', 8, 4, NULL, 'seed-app-6', '夫妻二人入住，需要两个门禁权限', 'COMPLETED', '2026-10-08 14:05:00', '2026-10-15 10:20:00'),
(7, 'CHECK_IN', 9, 9, NULL, 'seed-app-7', '公司派驻，租期一年', 'COMPLETED', '2026-10-28 09:30:00', '2026-11-05 11:00:00'),
(8, 'CHECK_IN', 6, 10, NULL, 'seed-app-8', '希望尽快办理入住', 'COMPLETED', '2026-08-12 16:40:00', '2026-08-20 09:50:00'),
(9, 'CHECK_IN', 10, 7, NULL, 'seed-app-9', '首次入住，请协助验收', 'COMPLETED', '2026-03-30 10:00:00', '2026-04-10 09:30:00'),
(10, 'CHECK_OUT', 10, 7, 6, 'seed-app-10', '工作调动，计划 10 月中旬退房', 'COMPLETED', '2026-10-01 09:15:00', '2026-10-10 15:00:00'),
(11, 'CHECK_IN', 5, 11, NULL, 'seed-app-11', '希望申请 C 栋两室', 'REJECTED', '2026-11-18 11:20:00', '2026-11-19 10:05:00'),
(12, 'CHECK_IN', 14, 8, NULL, 'seed-app-12', '预计 12 月中旬入住', 'APPROVED', '2026-12-08 09:10:00', '2026-12-09 09:30:00'),
(13, 'CHECK_IN', 13, 13, NULL, 'seed-app-13', 'D 栋新房，希望 12 月入住', 'SUBMITTED', '2026-12-10 09:00:00', '2026-12-10 09:00:00'),
(14, 'CHECK_IN', 15, 15, NULL, 'seed-app-14', '三口之家，希望申请两室', 'SUBMITTED', '2026-12-11 15:30:00', '2026-12-11 15:30:00'),
(15, 'CHECK_IN', 16, 16, NULL, 'seed-app-15', '希望春节前入住', 'REJECTED', '2026-11-20 13:00:00', '2026-11-21 09:20:00');

-- ---------- 4. 入住记录 ----------
INSERT IGNORE INTO stay_record (id, checkin_application_id, owner_id, room_id, actual_checkin_at, actual_checkout_at, stay_status) VALUES
(2, 5, 7, 6, '2026-09-01 10:00:00', NULL, 'ACTIVE'),
(3, 6, 8, 4, '2026-10-15 10:30:00', NULL, 'ACTIVE'),
(4, 7, 9, 9, '2026-11-05 11:00:00', NULL, 'ACTIVE'),
(5, 8, 6, 10, '2026-08-20 10:00:00', NULL, 'ACTIVE'),
(6, 9, 10, 7, '2026-04-10 10:00:00', '2026-10-10 15:00:00', 'CLOSED');

-- ---------- 5. 审批记录（审核 + 办结） ----------
INSERT IGNORE INTO approval_record (id, application_id, admin_id, process_stage, process_result, opinion, processed_at) VALUES
(5, 5, 1, 'REVIEW', 'APPROVED', '身份材料齐全，同意入住', '2026-08-26 09:10:00'),
(6, 5, 1, 'COMPLETE', 'COMPLETED', '现场确认完成，已交付钥匙', '2026-09-01 09:40:00'),
(7, 6, 1, 'REVIEW', 'APPROVED', '材料齐全，同意入住', '2026-10-09 10:20:00'),
(8, 6, 1, 'COMPLETE', 'COMPLETED', '已完成现场确认', '2026-10-15 10:20:00'),
(9, 7, 1, 'REVIEW', 'APPROVED', '单位派驻材料已核实', '2026-10-29 09:40:00'),
(10, 7, 1, 'COMPLETE', 'COMPLETED', '入住手续办理完成', '2026-11-05 11:00:00'),
(11, 8, 1, 'REVIEW', 'APPROVED', '材料齐全，同意入住', '2026-08-13 10:00:00'),
(12, 8, 1, 'COMPLETE', 'COMPLETED', '已完成验房', '2026-08-20 09:50:00'),
(13, 9, 1, 'REVIEW', 'APPROVED', '首次入住，已安排管家对接', '2026-03-31 09:30:00'),
(14, 9, 1, 'COMPLETE', 'COMPLETED', '现场确认完成', '2026-04-10 09:30:00'),
(15, 10, 1, 'REVIEW', 'APPROVED', '同意退房，费用已结清', '2026-10-02 10:10:00'),
(16, 10, 1, 'COMPLETE', 'COMPLETED', '验房通过，押金已退还', '2026-10-10 15:00:00'),
(17, 11, 1, 'REVIEW', 'REJECTED', '身份证信息与本人不符，请重新提交材料', '2026-11-19 10:05:00'),
(18, 12, 1, 'REVIEW', 'APPROVED', '材料齐全，同意入住，请等待现场确认', '2026-12-09 09:30:00'),
(19, 15, 1, 'REVIEW', 'REJECTED', '该房源已进入其他申请流程，请选择其他房间', '2026-11-21 09:20:00');

-- ---------- 6. 入住凭证 ----------
INSERT IGNORE INTO checkin_voucher (id, stay_id, voucher_code, file_key, issued_at, voucher_status, expire_at) VALUES
(2, 2, 'VCH-20260901-0002', NULL, '2026-09-01 10:00:05', 'VALID', NULL),
(3, 3, 'VCH-20261015-0003', NULL, '2026-10-15 10:30:03', 'VALID', NULL),
(4, 4, 'VCH-20261105-0004', NULL, '2026-11-05 11:00:04', 'VALID', NULL),
(5, 5, 'VCH-20260820-0005', NULL, '2026-08-20 10:00:02', 'VALID', NULL),
(6, 6, 'VCH-20260410-0006', NULL, '2026-04-10 10:00:01', 'INVALID', '2026-10-10 15:00:00');

-- ---------- 7. 门禁授权 ----------
INSERT IGNORE INTO access_permission (id, stay_id, owner_id, access_scope, effective_at, expire_at, permission_status, updated_at) VALUES
(3, 2, 7, 'B-GATE', '2026-09-01 10:00:00', '2027-09-01 00:00:00', 'VALID', '2026-09-01 10:00:00'),
(4, 3, 8, 'A-GATE', '2026-10-15 10:30:00', '2027-10-15 00:00:00', 'VALID', '2026-10-15 10:30:00'),
(5, 3, 8, 'A-GARAGE', '2026-10-15 10:30:00', '2027-10-15 00:00:00', 'VALID', '2026-10-15 10:30:00'),
(6, 4, 9, 'C-GATE', '2026-11-05 11:00:00', '2027-11-05 00:00:00', 'VALID', '2026-11-05 11:00:00'),
(7, 5, 6, 'C-GATE', '2026-08-20 10:00:00', '2027-08-20 00:00:00', 'VALID', '2026-08-20 10:00:00'),
(8, 6, 10, 'B-GATE', '2026-04-10 10:00:00', '2026-10-10 15:00:00', 'INVALID', '2026-10-10 15:00:00');

-- ---------- 8. 访客预约 ----------
INSERT IGNORE INTO visitor_reservation (id, owner_id, stay_id, visitor_name, visitor_phone, expected_arrive_at, visit_reason, record_status, created_at) VALUES
(2, 7, 2, '张敏', '13900000011', '2026-09-10 10:00:00', '亲属探访', 'CONFIRMED', '2026-09-08 19:20:00'),
(3, 7, 2, '李强', '13900000012', '2026-12-15 15:00:00', '朋友聚会', 'SUBMITTED', '2026-12-11 21:05:00'),
(4, 8, 3, '王芳', '13900000013', '2026-10-25 09:30:00', '家政保洁', 'CONFIRMED', '2026-10-23 18:40:00'),
(5, 9, 4, '陈涛', '13900000014', '2026-11-18 19:00:00', '送快递上门', 'CANCELLED', '2026-11-17 11:10:00'),
(6, 6, 5, '赵磊', '13900000015', '2026-09-02 14:00:00', '家人探访', 'CONFIRMED', '2026-09-01 16:30:00'),
(7, 6, 5, '孙丽', '13900000016', '2026-12-20 11:00:00', '朋友来访', 'SUBMITTED', '2026-12-12 08:50:00');

-- ---------- 9. 车辆登记 ----------
INSERT IGNORE INTO vehicle_registration (id, owner_id, stay_id, plate_number, vehicle_type, entry_at, record_status, created_at) VALUES
(2, 7, 2, '京B8M2K6', '小型汽车', '2026-09-02 08:30:00', 'CONFIRMED', '2026-09-01 20:10:00'),
(3, 8, 3, '京A6T9P1', '新能源车', '2026-10-16 09:10:00', 'CONFIRMED', '2026-10-15 21:00:00'),
(4, 9, 4, '沪C3D8F2', 'SUV', '2026-12-01 10:00:00', 'SUBMITTED', '2026-12-01 09:30:00'),
(5, 6, 5, '京N5H7L3', '小型汽车', '2026-08-21 07:50:00', 'CONFIRMED', '2026-08-20 20:20:00'),
(6, 10, 6, '京E2K4M8', '小型汽车', '2026-10-05 10:40:00', 'CANCELLED', '2026-10-05 10:40:00');

-- ---------- 10. 公告 ----------
INSERT IGNORE INTO notice (id, title, content, publisher_id, publish_at, effective_at, expire_at, notice_status, updated_at) VALUES
(4, 'D 栋交付使用公告', 'D 栋已完成交付验收，即日起开放入住申请。D 栋共 6 套房源，含一室一厅至三室一厅，可在手机端「房源申请」中查看。办理入住请携带身份证原件。', 1, '2026-12-01 09:00:00', '2026-12-01 09:00:00', NULL, 'PUBLISHED', '2026-12-01 09:00:00'),
(5, '冬季供暖系统检查通知', '物业将于 12 月 15 日至 12 月 18 日对园区供暖系统进行年度检查，检查期间可能出现短时温度波动，请各位业主提前知悉。', 1, '2026-11-20 10:30:00', '2026-11-20 10:30:00', '2026-12-20 23:59:59', 'PUBLISHED', '2026-11-20 10:30:00'),
(6, '地下车库门禁设备升级完成', 'A 栋、B 栋地下车库门禁已完成升级，原门禁权限已自动迁移，无需重新申请。如刷卡异常，请联系物业服务中心。', 1, '2026-06-15 09:20:00', '2026-06-15 09:20:00', '2026-12-31 23:59:59', 'PUBLISHED', '2026-06-15 09:20:00'),
(7, '中秋节社区游园活动回顾', '9 月 10 日社区中秋游园活动已顺利结束，共有 120 余户业主参与。感谢各位业主的支持，后续活动安排请关注公告。', 1, '2026-09-10 18:00:00', '2026-09-10 18:00:00', '2026-09-30 23:59:59', 'PUBLISHED', '2026-09-10 18:00:00'),
(8, '访客登记流程调整（草稿）', '拟自下月起调整访客登记流程：访客需提前 2 小时在业主端提交预约，由物业确认后方可进入园区。', 1, NULL, '2026-12-20 09:00:00', NULL, 'DRAFT', '2026-12-10 15:40:00'),
(9, '10 月 8 日临时停水通知', '因市政管网施工，10 月 8 日 09:00-17:00 园区临时停水，现已恢复正常供水。', 1, '2026-10-06 16:00:00', '2026-10-06 16:00:00', '2026-10-09 00:00:00', 'DISABLED', '2026-10-09 09:00:00');

INSERT IGNORE INTO notice_read (id, notice_id, owner_id, first_read_at, last_read_at) VALUES
(2, 4, 5, '2026-12-02 08:30:00', '2026-12-02 08:30:00'),
(3, 4, 6, '2026-12-02 19:10:00', '2026-12-03 09:15:00'),
(4, 5, 7, '2026-11-21 10:00:00', '2026-11-21 10:00:00'),
(5, 6, 8, '2026-10-16 20:30:00', '2026-10-16 20:30:00');

-- ---------- 11. 咨询会话与对话记录 ----------
INSERT IGNORE INTO dialogue_session (id, owner_id, session_title, session_status, created_at, updated_at) VALUES
(5, 5, '退房流程咨询', 'ACTIVE', '2026-11-20 10:00:00', '2026-11-20 10:05:00'),
(6, 7, '门禁卡补办', 'ACTIVE', '2026-10-02 15:00:00', '2026-10-02 15:00:00'),
(7, 8, '车位租赁咨询', 'CLOSED', '2026-10-20 09:00:00', '2026-10-20 09:06:00');

INSERT IGNORE INTO dialogue_record (id, session_id, owner_id, question_text, answer_text, source_refs, process_result, dialogue_at) VALUES
(7, 5, 5, '退房需要提前多久申请？', '退房需提前 3 个工作日提交退房申请，管理员办结后会关闭入住记录、释放房间并作废门禁与凭证。', '["knowledge:5"]', 'ANSWERED', '2026-11-20 10:00:00'),
(8, 5, 5, '退房后押金多久能退？', '暂未找到相关答案，已记录并转交物业补充标准答复。', NULL, 'NO_MATCH', '2026-11-20 10:05:00'),
(9, 6, 7, '门禁卡丢了怎么补办？', '门禁卡丢失请立即联系物业服务中心挂失，挂失后原权限会被作废，补办需携带身份证原件办理。', '["knowledge:6"]', 'ANSWERED', '2026-10-02 15:00:00'),
(10, 7, 8, '怎么租地下车位？', '车位租赁需先在业主端提交车辆登记，管理员确认后可在物业服务中心办理车位租赁手续。', '["knowledge:7"]', 'ANSWERED', '2026-10-20 09:00:00'),
(11, 7, 8, '可以自己安装充电桩吗？', '暂未找到相关答案，已记录并转交物业补充标准答复。', NULL, 'NO_MATCH', '2026-10-20 09:06:00');

-- ---------- 12. 房间占用状态与已入住保持同步 ----------
UPDATE room SET use_status = 'OCCUPIED' WHERE id IN (4, 6, 9, 10) AND use_status = 'VACANT';
UPDATE room SET use_status = 'VACANT' WHERE id = 7 AND use_status = 'OCCUPIED';

COMMIT;

-- 结果核对
SELECT '楼宇' AS 项目, COUNT(*) AS 数量 FROM building
UNION ALL SELECT '房源', COUNT(*) FROM room
UNION ALL SELECT '业主账号', COUNT(*) FROM sys_account WHERE role = 'OWNER'
UNION ALL SELECT '入住申请', COUNT(*) FROM housing_application
UNION ALL SELECT '入住记录', COUNT(*) FROM stay_record
UNION ALL SELECT '凭证', COUNT(*) FROM checkin_voucher
UNION ALL SELECT '门禁授权', COUNT(*) FROM access_permission
UNION ALL SELECT '公告', COUNT(*) FROM notice
UNION ALL SELECT '访客', COUNT(*) FROM visitor_reservation
UNION ALL SELECT '车辆', COUNT(*) FROM vehicle_registration
UNION ALL SELECT '咨询记录', COUNT(*) FROM dialogue_record;
