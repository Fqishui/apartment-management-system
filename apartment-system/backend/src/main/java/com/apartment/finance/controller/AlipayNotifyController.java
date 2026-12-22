package com.apartment.finance.controller;

import com.apartment.finance.payment.AlipayPaymentChannel;
import com.apartment.finance.payment.AlipayProperties;
import com.apartment.finance.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Map;
import java.util.Optional;

/**
 * 支付宝支付回调。
 * 两个入口都不经过 JWT 拦截：异步通知由支付宝服务器直接请求，
 * 安全性完全依赖渠道验签 + APPID 校验 + 金额校验，因此这是唯一
 * 能把真实渠道订单置为已缴的入口。
 */
@RestController
@RequestMapping("/api/payment/alipay")
public class AlipayNotifyController {

    private static final Logger log = LoggerFactory.getLogger(AlipayNotifyController.class);
    private static final String TRADE_SUCCESS = "TRADE_SUCCESS";
    private static final String TRADE_FINISHED = "TRADE_FINISHED";

    private final Optional<AlipayPaymentChannel> alipayChannel;
    private final AlipayProperties properties;
    private final PaymentService paymentService;

    public AlipayNotifyController(Optional<AlipayPaymentChannel> alipayChannel,
                                  AlipayProperties properties, PaymentService paymentService) {
        this.alipayChannel = alipayChannel;
        this.properties = properties;
        this.paymentService = paymentService;
    }

    /**
     * 异步通知：验签通过且交易成功才入账，返回纯文本 success 告知支付宝无需重推。
     */
    @PostMapping(value = "/notify", produces = "text/plain;charset=UTF-8")
    public String notify(@RequestParam Map<String, String> params) {
        if (alipayChannel.isEmpty()) {
            log.warn("收到支付宝回调，但当前未启用支付宝渠道");
            return "failure";
        }
        if (!alipayChannel.get().verifyNotify(params)) {
            log.warn("支付宝回调验签失败 out_trade_no={}", params.get("out_trade_no"));
            return "failure";
        }
        if (properties.getAppId() != null && !properties.getAppId().equals(params.get("app_id"))) {
            log.warn("支付宝回调 APPID 不匹配 app_id={}", params.get("app_id"));
            return "failure";
        }

        String tradeStatus = params.get("trade_status");
        if (!TRADE_SUCCESS.equals(tradeStatus) && !TRADE_FINISHED.equals(tradeStatus)) {
            // 非成功态（如等待付款）直接应答，避免支付宝重推
            return "success";
        }

        String orderNo = params.get("out_trade_no");
        String amount = params.get("total_amount");
        try {
            paymentService.confirmAlipay(orderNo, params.get("trade_no"),
                    amount == null ? null : new BigDecimal(amount));
            return "success";
        } catch (Exception e) {
            log.error("支付宝回调入账失败 out_trade_no={}", orderNo, e);
            return "failure";
        }
    }

    /**
     * 同步跳转：用户付款后浏览器回到此处，仅做跳转，不改变订单状态。
     */
    @GetMapping("/return")
    public ResponseEntity<Void> syncReturn() {
        return ResponseEntity.status(302).location(URI.create(properties.getReturnUrl())).build();
    }
}
