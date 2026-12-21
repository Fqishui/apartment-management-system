package com.apartment.finance.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 发起支付后返回给前端的订单信息。
 */
@Data
public class PaymentOrderVO {

    private String orderNo;
    private String billNo;
    private BigDecimal amount;
    private String channel;
}
