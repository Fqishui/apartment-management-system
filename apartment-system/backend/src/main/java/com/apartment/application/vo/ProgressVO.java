package com.apartment.application.vo;

import com.apartment.application.entity.ApprovalRecord;
import lombok.Data;

import java.util.List;

/**
 * 审批进度：申请当前状态 + 全部处理意见 + 关联入住与凭证状态。
 */
@Data
public class ProgressVO {

    private ApplicationVO application;
    private List<ApprovalRecord> approvals;
    private StayVO stay;
}
