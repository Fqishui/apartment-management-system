package com.apartment.finance.payment;

import com.apartment.finance.entity.Bill;
import com.apartment.finance.entity.PaymentOrder;
import org.springframework.stereotype.Component;

/**
 * 演示用模拟渠道：不下单、不跳转，支付动作由前端确认接口完成。
 */
@Component
public class MockPaymentChannel implements PaymentChannel {

    public static final String CODE = "MOCK";

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String createPayForm(PaymentOrder order, Bill bill, String terminal) {
        return null;
    }
}
