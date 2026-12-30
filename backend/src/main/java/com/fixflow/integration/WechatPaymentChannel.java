package com.fixflow.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class WechatPaymentChannel implements PaymentChannel {
    @Value("${fixflow.payment.wechat-mch-id:}")
    private String mchId;
    @Value("${fixflow.payment.wechat-api-key:}")
    private String apiKey;

    @Override
    public String code() {
        return "WECHAT";
    }

    @Override
    public String name() {
        return "微信支付";
    }

    @Override
    public boolean isConfigured() {
        return mchId != null && !mchId.isBlank() && apiKey != null && !apiKey.isBlank();
    }

    @Override
    public String configHint() {
        return isConfigured() ? "已配置商户参数，但微信支付下单通道尚未接入实现，请使用线下收款登记" : "未配置 WECHAT_PAY_MCH_ID / WECHAT_PAY_API_KEY";
    }

    @Override
    public ChannelResult pay(ChannelRequest request) {
        if (!isConfigured()) {
            return new ChannelResult(false, null, "微信支付网关未配置，无法发起在线支付");
        }
        return new ChannelResult(false, null, "微信支付网关适配层已预留，但下单/回调通道尚未接入实现，请改用线下收款登记");
    }
}
