package com.apartment.finance.payment;

import com.apartment.finance.entity.PaymentOrder;
import com.apartment.finance.mapper.PaymentMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 支付订单超时关单：只处理支付宝渠道，避免影响演示环境里未确认的模拟订单。
 * 先调用渠道关单，再把本地订单置为 CLOSED；账单保持待缴，可重新发起支付。
 */
@Component
public class PaymentExpireJob {

    private static final Logger log = LoggerFactory.getLogger(PaymentExpireJob.class);

    private final PaymentMapper paymentMapper;
    private final AlipayProperties properties;
    private final Optional<AlipayPaymentChannel> alipayChannel;

    public PaymentExpireJob(PaymentMapper paymentMapper, AlipayProperties properties,
                            Optional<AlipayPaymentChannel> alipayChannel) {
        this.paymentMapper = paymentMapper;
        this.properties = properties;
        this.alipayChannel = alipayChannel;
    }

    @Scheduled(fixedDelay = 300_000L, initialDelay = 60_000L)
    public void closeExpiredOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(properties.getTimeoutMinutes());
        List<PaymentOrder> expired = paymentMapper.findExpiredAlipay(deadline);
        if (expired.isEmpty()) {
            return;
        }
        for (PaymentOrder order : expired) {
            alipayChannel.ifPresent(channel -> channel.close(order.getOrderNo()));
            if (paymentMapper.closeOrder(order.getId()) == 1) {
                log.info("超时关闭支付订单 {}", order.getOrderNo());
            }
        }
    }
}
