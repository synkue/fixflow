package com.fixflow.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AlipayPaymentChannel implements PaymentChannel {
    @Value("${fixflow.payment.alipay-app-id:}")
    private String appId;
    @Value("${fixflow.payment.alipay-private-key:}")
    private String privateKey;

    @Override
    public String code() {
        return "ALIPAY";
    }

    @Override
    public String name() {
        return "支付宝";
    }

    @Override
    public boolean isConfigured() {
        return appId != null && !appId.isBlank() && privateKey != null && !privateKey.isBlank();
    }

    @Override
    public String configHint() {
        return isConfigured() ? "已配置应用参数，但支付宝下单通道尚未接入实现，请使用线下收款登记" : "未配置 ALIPAY_APP_ID / ALIPAY_PRIVATE_KEY";
    }

    @Override
    public ChannelResult pay(ChannelRequest request) {
        if (!isConfigured()) {
            return new ChannelResult(false, null, "支付宝网关未配置，无法发起在线支付");
        }
        return new ChannelResult(false, null, "支付宝网关适配层已预留，但下单/回调通道尚未接入实现，请改用线下收款登记");
    }
}
