package com.apartment.finance.payment;

import com.alipay.easysdk.factory.Factory;
import com.alipay.easysdk.kernel.Config;
import com.alipay.easysdk.payment.common.models.AlipayTradeQueryResponse;
import com.alipay.easysdk.payment.page.models.AlipayTradePagePayResponse;
import com.alipay.easysdk.payment.wap.models.AlipayTradeWapPayResponse;
import com.apartment.common.BusinessException;
import com.apartment.common.ResultCode;
import com.apartment.finance.entity.Bill;
import com.apartment.finance.entity.PaymentOrder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Map;

/**
 * 支付宝渠道（沙箱 / 生产共用）。
 * 只有在 app.alipay.enabled=true 且关键参数齐全时才会装配，
 * 否则系统回落到 MOCK 渠道，避免没有密钥时启动失败。
 */
@Component
@ConditionalOnProperty(prefix = "app.alipay", name = "enabled", havingValue = "true")
public class AlipayPaymentChannel implements PaymentChannel {

    public static final String CODE = "ALIPAY";
    private static final Logger log = LoggerFactory.getLogger(AlipayPaymentChannel.class);

    private final AlipayProperties properties;
    private volatile boolean ready = false;

    public AlipayPaymentChannel(AlipayProperties properties) {
        this.properties = properties;
    }

    @Override
    public String code() {
        return CODE;
    }

    /** 电脑网站支付与手机网站支付，返回自动提交的收银台表单 */
    @Override
    public String createPayForm(PaymentOrder order, Bill bill, String terminal) {
        prepare();
        String subject = properties.getSubjectPrefix() + "-" + bill.getBillNo();
        String amount = order.getAmount().toPlainString();
        try {
            if ("H5".equalsIgnoreCase(terminal) || "MOBILE".equalsIgnoreCase(terminal)) {
                // 手机网站支付多一个中途退出地址，这里与同步跳转保持一致
                AlipayTradeWapPayResponse response = Factory.Payment.Wap()
                        .pay(subject, order.getOrderNo(), amount,
                                properties.getReturnUrl(), properties.getReturnUrl());
                return response.getBody();
            }
            AlipayTradePagePayResponse response = Factory.Payment.Page()
                    .pay(subject, order.getOrderNo(), amount, properties.getReturnUrl());
            return response.getBody();
        } catch (Exception e) {
            log.error("支付宝下单失败 orderNo={}", order.getOrderNo(), e);
            throw new BusinessException(ResultCode.CONFLICT, "支付宝下单失败：" + e.getMessage());
        }
    }

    /** 异步通知验签，验签不通过一律视为伪造 */
    public boolean verifyNotify(Map<String, String> params) {        prepare();
        try {
            return Factory.Payment.Common().verifyNotify(params);
        } catch (Exception e) {
            log.error("支付宝异步通知验签异常", e);
            return false;
        }
    }

    /**
     * 主动查询交易状态。
     * 没有公网回调地址时，前端轮询订单状态会走到这里，用支付宝的权威结果入账，
     * 避免「用户已付款但本地仍是待缴」。
     */
    public TradeState query(String orderNo) {
        prepare();
        try {
            AlipayTradeQueryResponse response = Factory.Payment.Common().query(orderNo);
            if (response == null || response.getTradeStatus() == null) {
                return null;
            }
            String amount = response.getTotalAmount();
            return new TradeState(response.getTradeStatus(), response.getTradeNo(),
                    amount == null ? null : new BigDecimal(amount));
        } catch (Exception e) {
            log.warn("主动查询支付宝订单失败 orderNo={}：{}", orderNo, e.getMessage());
            return null;
        }
    }

    /** 交易查询结果，避免把 SDK 类型暴露到业务层 */
    public static class TradeState {
        private final String status;
        private final String tradeNo;
        private final BigDecimal amount;

        public TradeState(String status, String tradeNo, BigDecimal amount) {
            this.status = status;
            this.tradeNo = tradeNo;
            this.amount = amount;
        }

        public String getStatus() {
            return status;
        }

        public String getTradeNo() {
            return tradeNo;
        }

        public BigDecimal getAmount() {
            return amount;
        }
    }

    /** 退款：按原订单号整单退回 */
    public void refund(String orderNo, BigDecimal amount) {
        prepare();
        try {
            Factory.Payment.Common().refund(orderNo, amount.toPlainString());
            log.info("支付宝退款成功 orderNo={} amount={}", orderNo, amount);
        } catch (Exception e) {
            log.error("支付宝退款失败 orderNo={}", orderNo, e);
            throw new BusinessException(ResultCode.CONFLICT, "支付宝退款失败：" + e.getMessage());
        }
    }

    /** 关单：超时未支付时回收支付宝侧订单 */
    public void close(String orderNo) {
        prepare();
        try {
            Factory.Payment.Common().close(orderNo);
        } catch (Exception e) {
            // 关单失败不影响本地订单置为已关闭，仅记录日志
            log.warn("支付宝关单失败 orderNo={}：{}", orderNo, e.getMessage());
        }
    }

    /** 初始化 SDK，全局只需一次 */
    private void prepare() {
        if (ready) {
            return;
        }
        synchronized (this) {
            if (ready) {
                return;
            }
            if (!properties.complete()) {
                throw new BusinessException(ResultCode.CONFLICT,
                        "支付宝渠道参数不完整，请检查 APPID、私钥、公钥与回调地址");
            }
            Config config = new Config();
            config.protocol = "https";
            config.gatewayHost = hostOf(properties.getGateway());
            config.appId = properties.getAppId();
            config.signType = "RSA2";
            config.merchantPrivateKey = properties.getMerchantPrivateKey().trim();
            config.alipayPublicKey = properties.getAlipayPublicKey().trim();
            config.notifyUrl = properties.getNotifyUrl();
            Factory.setOptions(config);
            ready = true;
            log.info("支付宝渠道已启用 gateway={} appId={}", config.gatewayHost, config.appId);
        }
    }

    /** 从网关地址中取出主机名，SDK 的 Config 只接受 host */
    private String hostOf(String gateway) {
        try {
            String host = URI.create(gateway).getHost();
            return host == null ? gateway : host;
        } catch (Exception e) {
            return gateway;
        }
    }
}
