package com.apartment.finance.payment;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 支付宝渠道配置。
 * APPID 与密钥只允许通过环境变量注入，仓库中仅保留占位；
 * enabled 为 false 时系统继续使用 MOCK 渠道，保证没有密钥也能完整演示。
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.alipay")
public class AlipayProperties {

    /** 渠道开关 */
    private boolean enabled = false;
    /** 沙箱或生产的 APPID */
    private String appId;
    /** 网关地址，沙箱为 https://openapi-sandbox.dl.alipaydev.com/gateway.do */
    private String gateway = "https://openapi-sandbox.dl.alipaydev.com/gateway.do";
    /** 应用私钥（PKCS8） */
    private String merchantPrivateKey;
    /** 支付宝公钥 */
    private String alipayPublicKey;
    /** 异步通知地址，必须是公网可访问的 https 地址 */
    private String notifyUrl;
    /** 同步跳转地址 */
    private String returnUrl = "http://localhost:5175/#/bills";
    /** 账单标题前缀 */
    private String subjectPrefix = "公寓账单";
    /** 未支付订单自动关闭的分钟数 */
    private long timeoutMinutes = 30;

    /** 关键参数是否齐全，缺一项就走 MOCK，避免半配置状态下下单必然失败 */
    public boolean complete() {
        // 回调地址为可选项：没有公网地址时靠「主动查询交易状态」兜底入账
        return notBlank(appId) && notBlank(merchantPrivateKey) && notBlank(alipayPublicKey);
    }

    private boolean notBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
