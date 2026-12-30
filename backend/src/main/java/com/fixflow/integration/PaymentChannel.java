package com.fixflow.integration;

import java.math.BigDecimal;

/**
 * 支付网关适配接口：Cash/Bank 等线下收款由财务登记真实流水；
 * 微信/支付宝等在线网关在未配置或未对接时明确返回不可用，不伪造支付成功。
 */
public interface PaymentChannel {
    String code();

    String name();

    boolean isConfigured();

    String configHint();

    ChannelResult pay(ChannelRequest request);

    record ChannelRequest(String outTradeNo, BigDecimal amount, String subject) {
    }

    record ChannelResult(boolean success, String channelTradeNo, String message) {
    }
}
