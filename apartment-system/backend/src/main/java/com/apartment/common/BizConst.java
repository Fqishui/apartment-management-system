package com.apartment.common;

/**
 * 业务状态常量。与论文 3.1.2 的状态定义一一对应，避免代码中出现裸字符串。
 */
public final class BizConst {

    private BizConst() {
    }

    /** 角色：系统管理员 / 公寓运营人员 / 业主 */
    public static final class Role {
        public static final String ADMIN = "ADMIN";
        public static final String OPERATOR = "OPERATOR";
        public static final String OWNER = "OWNER";

        private Role() {
        }
    }

    /** 账号审核状态 */
    public static final class AuditStatus {
        public static final String PENDING = "PENDING";
        public static final String APPROVED = "APPROVED";
        public static final String REJECTED = "REJECTED";

        private AuditStatus() {
        }
    }

    /** 账号启停状态 */
    public static final class AccountStatus {
        public static final String ENABLED = "ENABLED";
        public static final String DISABLED = "DISABLED";

        private AccountStatus() {
        }
    }

    /** 申请状态 */
    public static final class ApplicationStatus {
        public static final String SUBMITTED = "SUBMITTED";
        public static final String APPROVED = "APPROVED";
        public static final String REJECTED = "REJECTED";
        public static final String COMPLETED = "COMPLETED";

        private ApplicationStatus() {
        }
    }

    /** 房间使用状态 */
    public static final class RoomStatus {
        public static final String VACANT = "VACANT";
        public static final String OCCUPIED = "OCCUPIED";
        public static final String DISABLED = "DISABLED";

        private RoomStatus() {
        }
    }

    /** 入住状态 */
    public static final class StayStatus {
        public static final String ACTIVE = "ACTIVE";
        public static final String CLOSED = "CLOSED";

        private StayStatus() {
        }
    }
}
