-- =============================================================
-- 04_seed_realistic.sql
-- 补充更真实的演示数据：D 栋入住、跨月份入住记录、待办结退房、
-- 访客/车辆/公告/咨询记录等，全部使用固定主键 + INSERT IGNORE，
-- 可重复执行且不会产生重复数据。
-- 执行前提：已执行 01~03 脚本，演示账号 zhangwei 存在。
-- =============================================================

-- ---------- 0. 清理早期自测遗留数据 ----------
DELETE FROM notice_read WHERE notice_id IN (SELECT id FROM notice WHERE title LIKE '自测公告-%');
DELETE FROM notice WHERE title LIKE '自测公告-%';
DELETE FROM dialogue_record
 WHERE session_id IN (
   SELECT id FROM dialogue_session
    WHERE session_title LIKE '自测问题%' OR session_title LIKE '小区附近有地铁站吗%'
 );
DELETE FROM dialogue_session
 WHERE session_title LIKE '自测问题%' OR session_title LIKE '小区附近有地铁站吗%';
DELETE FROM access_permission WHERE id = 13;

-- ---------- 1. 新增业主账号（密码与演示账号一致，均为 123456） ----------
INSERT IGNORE INTO sys_account
  (username, password_hash, role, audit_status, account_status, display_name, avatar_path, created_at, updated_at)
SELECT 'wanghaitao', password_hash, 'OWNER', 'APPROVED', 'ENABLED', '王海涛', NULL, '2026-05-15 10:00:00', '2026-05-15 10:00:00'
  FROM sys_account WHERE username = 'zhangwei';
INSERT IGNORE INTO sys_account
  (username, password_hash, role, audit_status, account_status, display_name, avatar_path, created_at, updated_at)
SELECT 'chenjing', password_hash, 'OWNER', 'APPROVED', 'ENABLED', '陈静', NULL, '2026-06-05 09:20:00', '2026-06-05 09:20:00'
  FROM sys_account WHERE username = 'zhangwei';
INSERT IGNORE INTO sys_account
  (username, password_hash, role, audit_status, account_status, display_name, avatar_path, created_at, updated_at)
SELECT 'liguodong', password_hash, 'OWNER', 'APPROVED', 'ENABLED', '李国栋', NULL, '2026-07-18 14:10:00', '2026-07-18 14:10:00'
  FROM sys_account WHERE username = 'zhangwei';
INSERT IGNORE INTO sys_account
  (username, password_hash, role, audit_status, account_status, display_name, avatar_path, created_at, updated_at)
SELECT 'zhaoxue', password_hash, 'OWNER', 'APPROVED', 'ENABLED', '赵雪', NULL, '2026-08-30 16:40:00', '2026-08-30 16:40:00'
  FROM sys_account WHERE username = 'zhangwei';
INSERT IGNORE INTO sys_account
  (username, password_hash, role, audit_status, account_status, display_name, avatar_path, created_at, updated_at)
SELECT 'sunming', password_hash, 'OWNER', 'APPROVED', 'ENABLED', '孙明', NULL, '2026-10-08 11:15:00', '2026-10-08 11:15:00'
  FROM sys_account WHERE username = 'zhangwei';
INSERT IGNORE INTO sys_account
  (username, password_hash, role, audit_status, account_status, display_name, avatar_path, created_at, updated_at)
SELECT 'zhoulin', password_hash, 'OWNER', 'APPROVED', 'ENABLED', '周琳', NULL, '2026-11-22 15:30:00', '2026-11-22 15:30:00'
  FROM sys_account WHERE username = 'zhangwei';

-- ---------- 2. 业主实名档案 ----------
INSERT IGNORE INTO resident_profile (owner_id, real_name, phone, identity_ref, verify_status, updated_at)
SELECT id, '王海涛', '13811002233', 'ID-110221-1988', 'APPROVED', '2026-05-15 10:05:00' FROM sys_account WHERE username = 'wanghaitao';
INSERT IGNORE INTO resident_profile (owner_id, real_name, phone, identity_ref, verify_status, updated_at)
SELECT id, '陈静', '13911003344', 'ID-110223-1992', 'APPROVED', '2026-06-05 09:25:00' FROM sys_account WHERE username = 'chenjing';
INSERT IGNORE INTO resident_profile (owner_id, real_name, phone, identity_ref, verify_status, updated_at)
SELECT id, '李国栋', '13711004455', 'ID-110225-1979', 'APPROVED', '2026-07-18 14:15:00' FROM sys_account WHERE username = 'liguodong';
INSERT IGNORE INTO resident_profile (owner_id, real_name, phone, identity_ref, verify_status, updated_at)
SELECT id, '赵雪', '13611005566', 'ID-110227-1995', 'APPROVED', '2026-08-30 16:45:00' FROM sys_account WHERE username = 'zhaoxue';
INSERT IGNORE INTO resident_profile (owner_id, real_name, phone, identity_ref, verify_status, updated_at)
SELECT id, '孙明', '13511006677', 'ID-110229-1986', 'APPROVED', '2026-10-08 11:20:00' FROM sys_account WHERE username = 'sunming';
INSERT IGNORE INTO resident_profile (owner_id, real_name, phone, identity_ref, verify_status, updated_at)
SELECT id, '周琳', '13411007788', 'ID-110231-1993', 'APPROVED', '2026-11-22 15:35:00' FROM sys_account WHERE username = 'zhoulin';

-- ---------- 3. 入住申请（已完成，跨 5~11 月） ----------
INSERT IGNORE INTO housing_application
  (id, application_type, owner_id, room_id, related_stay_id, request_key, remark, application_status, submitted_at, updated_at)
SELECT 101, 'CHECK_IN', id, 13, NULL, 'seed-ci-2026-01', 'D 栋 101 首次入住，资料已核验', 'COMPLETED', '2026-05-15 10:20:00', '2026-05-18 09:40:00'
  FROM sys_account WHERE username = 'wanghaitao';
INSERT IGNORE INTO housing_application
  (id, application_type, owner_id, room_id, related_stay_id, request_key, remark, application_status, submitted_at, updated_at)
SELECT 102, 'CHECK_IN', id, 14, NULL, 'seed-ci-2026-02', 'D 栋 102 首次入住', 'COMPLETED', '2026-06-05 09:30:00', '2026-06-09 10:10:00'
  FROM sys_account WHERE username = 'chenjing';
INSERT IGNORE INTO housing_application
  (id, application_type, owner_id, room_id, related_stay_id, request_key, remark, application_status, submitted_at, updated_at)
SELECT 103, 'CHECK_IN', id, 16, NULL, 'seed-ci-2026-03', 'D 栋 202 首次入住，含家具入户申请', 'COMPLETED', '2026-07-18 14:20:00', '2026-07-21 15:20:00'
  FROM sys_account WHERE username = 'liguodong';
INSERT IGNORE INTO housing_application
  (id, application_type, owner_id, room_id, related_stay_id, request_key, remark, application_status, submitted_at, updated_at)
SELECT 104, 'CHECK_IN', id, 17, NULL, 'seed-ci-2026-04', 'D 栋 301 首次入住', 'COMPLETED', '2026-08-30 16:50:00', '2026-09-03 09:50:00'
  FROM sys_account WHERE username = 'zhaoxue';
INSERT IGNORE INTO housing_application
  (id, application_type, owner_id, room_id, related_stay_id, request_key, remark, application_status, submitted_at, updated_at)
SELECT 105, 'CHECK_IN', id, 2, NULL, 'seed-ci-2026-05', 'A 栋 102 调换入住', 'COMPLETED', '2026-10-08 11:25:00', '2026-10-12 10:30:00'
  FROM sys_account WHERE username = 'sunming';
INSERT IGNORE INTO housing_application
  (id, application_type, owner_id, room_id, related_stay_id, request_key, remark, application_status, submitted_at, updated_at)
SELECT 106, 'CHECK_IN', id, 3, NULL, 'seed-ci-2026-06', 'A 栋 201 首次入住', 'COMPLETED', '2026-11-22 15:40:00', '2026-11-26 09:30:00'
  FROM sys_account WHERE username = 'zhoulin';

-- ---------- 4. 待办结的退房申请（用于演示“待办结退房”） ----------
INSERT IGNORE INTO housing_application
  (id, application_type, owner_id, room_id, related_stay_id, request_key, remark, application_status, submitted_at, updated_at)
SELECT 107, 'CHECK_OUT', owner_id, room_id, 2, 'seed-co-2026-01', '工作调动，申请 12 月底退房', 'APPROVED', '2026-12-12 10:20:00', '2026-12-13 09:10:00'
  FROM stay_record WHERE id = 2;
INSERT IGNORE INTO housing_application
  (id, application_type, owner_id, room_id, related_stay_id, request_key, remark, application_status, submitted_at, updated_at)
SELECT 108, 'CHECK_OUT', owner_id, room_id, 4, 'seed-co-2026-02', '购置新房，申请月底退房', 'APPROVED', '2026-12-11 16:40:00', '2026-12-12 10:05:00'
  FROM stay_record WHERE id = 4;

-- ---------- 5. 入住记录（ACTIVE） ----------
INSERT IGNORE INTO stay_record (id, checkin_application_id, owner_id, room_id, actual_checkin_at, actual_checkout_at, stay_status)
SELECT 101, 101, owner_id, 13, '2026-05-18 09:40:00', NULL, 'ACTIVE' FROM housing_application WHERE id = 101;
INSERT IGNORE INTO stay_record (id, checkin_application_id, owner_id, room_id, actual_checkin_at, actual_checkout_at, stay_status)
SELECT 102, 102, owner_id, 14, '2026-06-09 10:10:00', NULL, 'ACTIVE' FROM housing_application WHERE id = 102;
INSERT IGNORE INTO stay_record (id, checkin_application_id, owner_id, room_id, actual_checkin_at, actual_checkout_at, stay_status)
SELECT 103, 103, owner_id, 16, '2026-07-21 15:20:00', NULL, 'ACTIVE' FROM housing_application WHERE id = 103;
INSERT IGNORE INTO stay_record (id, checkin_application_id, owner_id, room_id, actual_checkin_at, actual_checkout_at, stay_status)
SELECT 104, 104, owner_id, 17, '2026-09-03 09:50:00', NULL, 'ACTIVE' FROM housing_application WHERE id = 104;
INSERT IGNORE INTO stay_record (id, checkin_application_id, owner_id, room_id, actual_checkin_at, actual_checkout_at, stay_status)
SELECT 105, 105, owner_id, 2, '2026-10-12 10:30:00', NULL, 'ACTIVE' FROM housing_application WHERE id = 105;
INSERT IGNORE INTO stay_record (id, checkin_application_id, owner_id, room_id, actual_checkin_at, actual_checkout_at, stay_status)
SELECT 106, 106, owner_id, 3, '2026-11-26 09:30:00', NULL, 'ACTIVE' FROM housing_application WHERE id = 106;

-- 房源占用状态与入住记录保持一致
UPDATE room SET use_status = 'OCCUPIED' WHERE id IN (2, 3, 13, 14, 16, 17);

-- ---------- 6. 审批记录 ----------
INSERT IGNORE INTO approval_record (id, application_id, admin_id, process_stage, process_result, opinion, processed_at) VALUES
 (201, 101, 1, 'REVIEW', 'APPROVED', '身份与工作证明齐全，同意入住', '2026-05-16 10:00:00'),
 (202, 101, 1, 'COMPLETE', 'COMPLETED', '钥匙与门禁卡已交接，确认入住', '2026-05-18 09:40:00'),
 (203, 102, 1, 'REVIEW', 'APPROVED', '资料核验通过', '2026-06-06 09:30:00'),
 (204, 102, 1, 'COMPLETE', 'COMPLETED', '已完成入住交接', '2026-06-09 10:10:00'),
 (205, 103, 1, 'REVIEW', 'APPROVED', '家具入户时间已报备，同意入住', '2026-07-19 14:00:00'),
 (206, 103, 1, 'COMPLETE', 'COMPLETED', '入住手续办理完成', '2026-07-21 15:20:00'),
 (207, 104, 1, 'REVIEW', 'APPROVED', '资料齐全', '2026-09-01 09:00:00'),
 (208, 104, 1, 'COMPLETE', 'COMPLETED', '确认入住并发放门禁', '2026-09-03 09:50:00'),
 (209, 105, 1, 'REVIEW', 'APPROVED', '调换房源理由合理，同意入住', '2026-10-09 10:20:00'),
 (210, 105, 1, 'COMPLETE', 'COMPLETED', '已完成房源调换与交接', '2026-10-12 10:30:00'),
 (211, 106, 1, 'REVIEW', 'APPROVED', '资料齐全，同意入住', '2026-11-23 10:00:00'),
 (212, 106, 1, 'COMPLETE', 'COMPLETED', '已确认入住', '2026-11-26 09:30:00'),
 (213, 107, 1, 'REVIEW', 'APPROVED', '同意退房，请按约定时间办理交接', '2026-12-13 09:10:00'),
 (214, 108, 1, 'REVIEW', 'APPROVED', '同意退房，结清费用后办理', '2026-12-12 10:05:00');

-- ---------- 7. 入住凭证 ----------
INSERT IGNORE INTO checkin_voucher (id, stay_id, voucher_code, file_key, issued_at, voucher_status, expire_at) VALUES
 (101, 101, 'VCH-20260518-0101', NULL, '2026-05-18 09:45:00', 'VALID', NULL),
 (102, 102, 'VCH-20260609-0102', NULL, '2026-06-09 10:15:00', 'VALID', NULL),
 (103, 103, 'VCH-20260721-0103', NULL, '2026-07-21 15:25:00', 'VALID', NULL),
 (104, 104, 'VCH-20260903-0104', NULL, '2026-09-03 09:55:00', 'VALID', NULL),
 (105, 105, 'VCH-20261012-0105', NULL, '2026-10-12 10:35:00', 'VALID', NULL),
 (106, 106, 'VCH-20261126-0106', NULL, '2026-11-26 09:35:00', 'VALID', NULL);

-- ---------- 8. 门禁授权（周琳为待配置，便于演示配置流程） ----------
INSERT IGNORE INTO access_permission (id, stay_id, owner_id, access_scope, effective_at, expire_at, permission_status, updated_at) VALUES
 (201, 101, (SELECT owner_id FROM stay_record WHERE id = 101), 'D-GATE', '2026-05-18 09:40:00', '2027-05-18 00:00:00', 'VALID', '2026-05-18 09:40:00'),
 (202, 102, (SELECT owner_id FROM stay_record WHERE id = 102), 'D-GATE', '2026-06-09 10:10:00', '2027-06-09 00:00:00', 'VALID', '2026-06-09 10:10:00'),
 (203, 103, (SELECT owner_id FROM stay_record WHERE id = 103), 'D-GATE', '2026-07-21 15:20:00', '2027-07-21 00:00:00', 'VALID', '2026-07-21 15:20:00'),
 (204, 104, (SELECT owner_id FROM stay_record WHERE id = 104), 'D-GATE', '2026-09-03 09:50:00', '2027-09-03 00:00:00', 'VALID', '2026-09-03 09:50:00'),
 (205, 105, (SELECT owner_id FROM stay_record WHERE id = 105), 'A-GATE', '2026-10-12 10:30:00', '2027-10-12 00:00:00', 'VALID', '2026-10-12 10:30:00'),
 (206, 105, (SELECT owner_id FROM stay_record WHERE id = 105), 'A-GARAGE', '2026-10-12 10:30:00', '2027-10-12 00:00:00', 'VALID', '2026-10-12 10:30:00'),
 (207, 106, (SELECT owner_id FROM stay_record WHERE id = 106), 'A-GATE', '2026-11-26 09:30:00', NULL, 'PENDING', '2026-11-26 09:30:00');

-- ---------- 9. 车辆登记 ----------
INSERT IGNORE INTO vehicle_registration (id, owner_id, stay_id, plate_number, vehicle_type, entry_at, record_status, created_at) VALUES
 (101, (SELECT owner_id FROM stay_record WHERE id = 101), 101, '京N8H236', '小型汽车', '2026-05-18 10:00:00', 'CONFIRMED', '2026-05-18 10:00:00'),
 (102, (SELECT owner_id FROM stay_record WHERE id = 102), 102, '京Q3T781', '小型汽车', '2026-06-09 10:30:00', 'CONFIRMED', '2026-06-09 10:30:00'),
 (103, (SELECT owner_id FROM stay_record WHERE id = 105), 105, '京M2K915', '新能源车', '2026-10-12 11:00:00', 'CONFIRMED', '2026-10-12 11:00:00');

-- ---------- 10. 访客预约 ----------
INSERT IGNORE INTO visitor_reservation
  (id, owner_id, stay_id, visitor_name, visitor_phone, expected_arrive_at, visit_reason, record_status, created_at) VALUES
 (101, (SELECT owner_id FROM stay_record WHERE id = 101), 101, '李思远', '13812345678', '2026-12-16 19:00:00', '探亲访友', 'SUBMITTED', '2026-12-13 20:10:00'),
 (102, (SELECT owner_id FROM stay_record WHERE id = 102), 102, '张慧敏', '13987654321', '2026-12-17 14:30:00', '家政保洁', 'CONFIRMED', '2026-12-12 09:40:00'),
 (103, (SELECT owner_id FROM stay_record WHERE id = 104), 104, '王梓涵', '13755556666', '2026-12-18 10:00:00', '朋友聚会', 'SUBMITTED', '2026-12-13 21:30:00');

-- ---------- 11. 公告与阅读记录 ----------
INSERT IGNORE INTO notice (id, title, content, publisher_id, publish_at, effective_at, expire_at, notice_status, updated_at) VALUES
 (101, 'D 栋电梯年度检修停运通知',
  '为保障电梯运行安全，D 栋电梯将于 12 月 20 日 09:00—17:00 进行年度检修，期间暂停使用。请各位业主提前安排出行，老人及搬运需求可联系物业协助。给您带来不便，敬请谅解。',
  1, '2026-12-13 09:00:00', '2026-12-13 09:00:00', '2026-12-21 00:00:00', 'PUBLISHED', '2026-12-13 09:00:00'),
 (102, '冬季供暖与管道防冻温馨提示',
  '近期气温持续走低，请各位业主注意检查室内门窗密封情况；长期空置房屋建议关闭进水总阀并排空管道，避免冻裂。如发现暖气不热或管道渗漏，请及时联系物业维修。',
  1, '2026-12-10 15:00:00', '2026-12-10 15:00:00', NULL, 'PUBLISHED', '2026-12-10 15:00:00');
INSERT IGNORE INTO notice_read (id, notice_id, owner_id, first_read_at, last_read_at)
SELECT 101, 102, id, '2026-12-11 08:20:00', '2026-12-11 08:20:00' FROM sys_account WHERE username = 'zhangwei';

-- ---------- 12. 咨询记录（一条知识库答复 + 一条 AI 答复） ----------
INSERT IGNORE INTO dialogue_session (id, owner_id, session_title, session_status, created_at, updated_at)
SELECT 101, id, '门禁卡怎么办理？', 'ACTIVE', '2026-12-08 19:20:00', '2026-12-08 19:26:00'
  FROM sys_account WHERE username = 'wanghaitao';
INSERT IGNORE INTO dialogue_record (id, session_id, owner_id, question_text, answer_text, source_refs, process_result, dialogue_at)
SELECT 101, 101, id, '门禁卡怎么办理？',
       '完成入住确认后，系统会自动生成门禁授权记录，待物业配置生效后即可刷卡通行；如卡片遗失，请携带身份证到物业前台补办。',
       '["knowledge:2"]', 'ANSWERED', '2026-12-08 19:20:30'
  FROM sys_account WHERE username = 'wanghaitao';
INSERT IGNORE INTO dialogue_record (id, session_id, owner_id, question_text, answer_text, source_refs, process_result, dialogue_at)
SELECT 102, 101, id, '访客需要提前多久登记？',
       '建议至少提前一天在手机端提交访客预约，填写访客姓名、电话和预计到访时间；物业确认后访客可凭登记信息进入小区。',
       '["knowledge:4"]', 'ANSWERED', '2026-12-08 19:23:10'
  FROM sys_account WHERE username = 'wanghaitao';
INSERT IGNORE INTO dialogue_record (id, session_id, owner_id, question_text, answer_text, source_refs, process_result, dialogue_at)
SELECT 103, 101, id, '退房后押金多久退还？',
       '退房办结后，物业会核对房屋设施与费用结算情况，一般在 7 个工作日内原路退还押金。如超过时间未到账，可联系前台查询处理进度。',
       '["ai:glm-4-flash"]', 'ANSWERED', '2026-12-08 19:25:40'
  FROM sys_account WHERE username = 'wanghaitao';
