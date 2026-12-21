-- ============================================================
-- 住宅公寓管理系统 - 初始化数据
-- 密码统一为 123456（BCrypt 摘要）
-- 执行顺序：先 01_schema.sql，再本文件
-- ============================================================

USE apartment_management;
SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 知识分类
-- ------------------------------------------------------------
INSERT INTO knowledge_category (id, category_code, category_name, display_order, category_status) VALUES
(1, 'CHECKIN',  '入住与退房', 1, 'ENABLED'),
(2, 'ROOM',     '房源与房型', 2, 'ENABLED'),
(3, 'SERVICE',  '日常服务',   3, 'ENABLED'),
(4, 'ACCESS',   '门禁与车辆', 4, 'ENABLED');

-- ------------------------------------------------------------
-- 账号（1 个系统管理员 + 1 个公寓运营人员 + 3 个业主）
-- ------------------------------------------------------------
INSERT INTO sys_account (id, username, password_hash, role, audit_status, account_status, display_name, created_at) VALUES
(1, 'admin',      '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'ADMIN',    'APPROVED', 'ENABLED', '公寓管理员', '2026-02-20 09:00:00'),
(2, 'operator01', '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OPERATOR', 'APPROVED', 'ENABLED', '公寓运营员', '2026-02-20 09:10:00'),
(4, 'zhangwei',   '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OWNER',    'APPROVED', 'ENABLED', '张伟',       '2026-02-22 10:12:00'),
(5, 'lina',       '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OWNER',    'APPROVED', 'ENABLED', '李娜',       '2026-02-25 14:30:00'),
(6, 'wangqiang',  '$2b$10$f9hA4jFvPqQSsuB2tnEkY.PV8/zgnnglV3q/5gIxjmNMD2h6A5fke', 'OWNER',    'PENDING',  'ENABLED', '王强',       '2026-03-02 08:45:00');

-- ------------------------------------------------------------
-- 住户档案
-- ------------------------------------------------------------
INSERT INTO resident_profile (id, owner_id, real_name, phone, verify_status) VALUES
(1, 4, '张伟', '13800000001', 'APPROVED'),
(2, 5, '李娜', '13800000002', 'APPROVED'),
(3, 6, '王强', '13800000003', 'PENDING');

-- ------------------------------------------------------------
-- 楼宇
-- ------------------------------------------------------------
INSERT INTO building (id, building_code, building_name, address_desc, building_status) VALUES
(1, 'A', 'A 栋', '园区东侧，1-6 层', 'ENABLED'),
(2, 'B', 'B 栋', '园区中部，1-6 层', 'ENABLED'),
(3, 'C', 'C 栋', '园区西侧，1-4 层', 'ENABLED');

-- ------------------------------------------------------------
-- 房间（A 栋 101 已被张伟入住，其余空置）
-- ------------------------------------------------------------
INSERT INTO room (id, building_id, room_number, layout_desc, use_status, public_desc) VALUES
(1,  1, '101', '一室一厅 / 38㎡', 'OCCUPIED', '朝南，近园区东门'),
(2,  1, '102', '一室一厅 / 38㎡', 'VACANT',   '朝南，近园区东门'),
(3,  1, '201', '两室一厅 / 56㎡', 'VACANT',   '朝南，带独立阳台'),
(4,  1, '202', '两室一厅 / 56㎡', 'VACANT',   '朝北，安静'),
(5,  2, '101', '一室一厅 / 40㎡', 'VACANT',   '近园区超市'),
(6,  2, '102', '一室一厅 / 40㎡', 'VACANT',   '近园区超市'),
(7,  2, '301', '两室一厅 / 60㎡', 'VACANT',   '高层视野好'),
(8,  2, '302', '两室一厅 / 60㎡', 'VACANT',   '高层视野好'),
(9,  3, '101', '单间 / 26㎡',     'VACANT',   '适合单人居住'),
(10, 3, '102', '单间 / 26㎡',     'VACANT',   '适合单人居住'),
(11, 3, '201', '一室一厅 / 36㎡', 'VACANT',   '带小阳台'),
(12, 3, '202', '一室一厅 / 36㎡', 'DISABLED', '待维修');

-- ------------------------------------------------------------
-- 门禁区域
-- ------------------------------------------------------------
INSERT INTO access_area (id, area_code, area_name, building_id, area_status) VALUES
(1, 'A-GATE',   'A 栋单元门', 1, 'ENABLED'),
(2, 'A-GARAGE', 'A 栋地下车库', 1, 'ENABLED'),
(3, 'B-GATE',   'B 栋单元门', 2, 'ENABLED'),
(4, 'C-GATE',   'C 栋单元门', 3, 'ENABLED');

-- ------------------------------------------------------------
-- 公告
-- ------------------------------------------------------------
INSERT INTO notice (id, title, content, publisher_id, publish_at, effective_at, expire_at, notice_status) VALUES
(1, '入住办理须知', '请携带身份证原件在管理室办理入住确认；入住凭证可在手机端“我的入住”下载。退房需提前 3 个工作日提交申请。', 1, '2026-03-01 09:00:00', '2026-03-01 09:00:00', '2026-12-31 23:59:59', 'PUBLISHED'),
(2, 'A 栋电梯检修通知', 'A 栋 2 号电梯于 3 月 10 日 9:00-12:00 检修，请走 1 号电梯。', 1, '2026-03-05 10:00:00', '2026-03-05 10:00:00', '2026-03-11 00:00:00', 'PUBLISHED'),
(3, '春季消防演练（草稿）', '拟于 3 月 20 日组织消防演练，方案待确认。', 1, NULL, '2026-03-20 09:00:00', NULL, 'DRAFT');

-- ------------------------------------------------------------
-- 咨询知识
-- ------------------------------------------------------------
INSERT INTO consultation_knowledge (id, category_id, standard_question, keywords, answer_text, apply_scope, valid_status) VALUES
(1, 1, '入住申请需要哪些材料？', '入住,申请,材料,需要,身份证', '需要填写入住申请并选择房间；后台核对身份信息后，管理员会给出审批意见。审批通过后还需完成入住确认，才形成正式入住记录。', 'APPLICATION', 'ENABLED'),
(2, 1, '审批通过是不是就已经入住了？', '审批,通过,入住,区别,状态', '不是。审批通过只表示同意，还需要管理员在系统中完成入住确认，房间状态才会变为已入住。', 'APPLICATION', 'ENABLED'),
(3, 1, '退房怎么办理？', '退房,办理,流程,申请', '先在手机端选择当前有效的入住记录提交退房申请；管理员审核并办结后，房间释放、门禁权限撤销、凭证失效，全部在同一事务内完成。', 'APPLICATION', 'ENABLED'),
(4, 2, '房间状态怎么看？', '房间,状态,空置,已入住,停用', '空置表示可以申请，已入住表示已有有效入住记录，停用表示暂不供使用。房间状态由入住和退房业务更新，不能直接编辑修改。', 'ROOM', 'ENABLED'),
(5, 2, '可以同时申请多个房间吗？', '多个,房间,同时,申请', '可以提交多条申请，但同一时刻一个房间只能有一条有效入住记录。最终确认入住时会重新校验房间是否空置。', 'ROOM', 'ENABLED'),
(6, 3, '访客预约怎么填写？', '访客,预约,来访,登记', '在手机端“访客预约”填写访客姓名、电话、预计到访时间和来访理由，需要本人有有效入住记录。管理员可核对并修改记录状态。', 'COMMON', 'ENABLED'),
(7, 4, '门禁权限什么时候生效？', '门禁,权限,生效,时间', '门禁权限需管理员配置区域和有效期；只有入住有效、权限开启且当前时间在授权区间内才算有效。', 'COMMON', 'ENABLED'),
(8, 4, '车辆入库怎么登记？', '车辆,入库,登记,车牌', '在手机端“车辆登记”填写车牌号和车辆类型，登记记录与本人入住信息关联，管理员可查询核对。', 'COMMON', 'ENABLED');

-- ------------------------------------------------------------
-- 业务申请 / 审批 / 入住 / 凭证 / 门禁（一套完整演示数据）
-- ------------------------------------------------------------
INSERT INTO housing_application (id, application_type, owner_id, room_id, related_stay_id, request_key, remark, application_status, submitted_at) VALUES
(1, 'CHECK_IN', 4, 1, NULL, 'REQ-20260301-0001', '本人工作调动，希望尽快入住 A 栋 101', 'COMPLETED', '2026-03-01 09:20:00'),
(2, 'CHECK_IN', 5, 5, NULL, 'REQ-20260306-0002', '希望入住 B 栋 101', 'SUBMITTED', '2026-03-06 10:05:00'),
(3, 'CHECK_IN', 4, 2, NULL, 'REQ-20260306-0003', '同一栋房源备选申请', 'SUBMITTED', '2026-03-06 10:40:00');

INSERT INTO approval_record (id, application_id, admin_id, process_stage, process_result, opinion, processed_at) VALUES
(1, 1, 1, 'REVIEW',   'APPROVED',  '身份材料齐全，同意入住', '2026-03-01 11:00:00'),
(2, 1, 1, 'COMPLETE', 'COMPLETED', '已完成现场确认，房间交付', '2026-03-02 09:30:00');

INSERT INTO stay_record (id, checkin_application_id, owner_id, room_id, actual_checkin_at, actual_checkout_at, stay_status) VALUES
(1, 1, 4, 1, '2026-03-02 09:30:00', NULL, 'ACTIVE');

INSERT INTO checkin_voucher (id, stay_id, voucher_code, file_key, issued_at, voucher_status) VALUES
(1, 1, 'VCH-20260302-0001', NULL, '2026-03-02 09:30:05', 'VALID');

INSERT INTO access_permission (id, stay_id, owner_id, access_scope, effective_at, expire_at, permission_status) VALUES
(1, 1, 4, 'A-GATE',   '2026-03-02 09:30:00', '2027-03-01 23:59:59', 'VALID'),
(2, 1, 4, 'A-GARAGE', '2026-03-02 09:30:00', '2027-03-01 23:59:59', 'VALID');

-- ------------------------------------------------------------
-- 访客 / 车辆
-- ------------------------------------------------------------
INSERT INTO visitor_reservation (id, owner_id, stay_id, visitor_name, visitor_phone, expected_arrive_at, visit_reason, record_status) VALUES
(1, 4, 1, '刘洋', '13900000001', '2026-03-08 15:00:00', '朋友来访', 'SUBMITTED');

INSERT INTO vehicle_registration (id, owner_id, stay_id, plate_number, vehicle_type, entry_at, record_status) VALUES
(1, 4, 1, '辽A12345', '小型轿车', '2026-03-03 08:15:00', 'CONFIRMED');

-- ------------------------------------------------------------
-- 智能咨询会话与问答
-- ------------------------------------------------------------
INSERT INTO dialogue_session (id, owner_id, session_title, session_status) VALUES
(1, 4, '关于入住材料的咨询', 'ACTIVE');

INSERT INTO dialogue_record (id, session_id, owner_id, question_text, answer_text, source_refs, process_result, dialogue_at) VALUES
(1, 1, 4, '入住申请需要什么材料？', '需要填写入住申请并选择房间；后台核对身份信息后，管理员会给出审批意见。审批通过后还需完成入住确认，才形成正式入住记录。', '{"type":"KNOWLEDGE","id":1}', 'ANSWERED', '2026-03-07 19:20:00');

-- ------------------------------------------------------------
-- 公告阅读 / 日志
-- ------------------------------------------------------------
INSERT INTO notice_read (id, notice_id, owner_id, first_read_at, last_read_at) VALUES
(1, 1, 4, '2026-03-02 10:00:00', '2026-03-07 19:25:00');

INSERT INTO login_log (id, account_id, login_identifier, login_result, fail_reason_code, login_at) VALUES
(1, 1, 'admin', 'SUCCESS', NULL, '2026-03-08 08:30:00'),
(2, NULL, 'unknown_user', 'FAILED', 'ACCOUNT_NOT_FOUND', '2026-03-08 08:31:00');

INSERT INTO operation_log (id, admin_id, biz_module, action_name, biz_id, process_result, operated_at) VALUES
(1, 1, 'APPLICATION', 'CONFIRM_CHECK_IN', 1, 'SUCCESS', '2026-03-02 09:30:00');
