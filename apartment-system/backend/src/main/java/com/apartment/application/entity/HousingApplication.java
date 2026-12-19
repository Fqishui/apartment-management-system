package com.apartment.application.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 业务申请（housing_application，D5）
 */
@Data
public class HousingApplication {

    private Long id;

    /** CHECK_IN / CHECK_OUT */
    private String applicationType;

    private Long ownerId;
    private Long roomId;

    /** 退房申请必须指向原入住记录，入住申请为空 */
    private Long relatedStayId;

    /** 请求标识，同一业主同一请求只落一条，保证重复提交幂等 */
    private String requestKey;

    private String remark;

    /** SUBMITTED / APPROVED / REJECTED / COMPLETED */
    private String applicationStatus;

    private LocalDateTime submittedAt;
    private LocalDateTime updatedAt;
}
