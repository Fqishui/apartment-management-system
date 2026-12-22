package com.apartment.finance.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 发起支付后返回给前端的订单信息。
 * payForm 为空表示当前为模拟渠道，由前端调用确认接口完成支付；
 * 不为空则是支付宝收银台表单，前端在新窗口写入后自动提交。
 */
@Data
public class PaymentOrderVO {

    private String orderNo;
    private String billNo;
    private BigDecimal amount;
    private String channel;
    /** CREATED / PAID / CLOSED */
    private String orderStatus;
    /** 支付宝收银台自动提交表单，仅真实渠道返回 */
    private String payForm;
}
