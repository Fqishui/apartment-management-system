package com.apartment.finance.payment;

import com.apartment.finance.entity.Bill;
import com.apartment.finance.entity.PaymentOrder;

/**
 * 支付渠道抽象：新增微信等渠道时只需实现本接口并在配置里切换。
 */
public interface PaymentChannel {

    /** 渠道编码，与 payment_order.channel、payment_record.pay_method 保持一致 */
    String code();

    /**
     * 生成收银台页面。
     * MOCK 渠道返回 null，表示由前端调用确认接口完成支付；
     * 真实渠道返回自动提交的 HTML 表单，由前端在新窗口打开。
     */
    String createPayForm(PaymentOrder order, Bill bill, String terminal);
}
