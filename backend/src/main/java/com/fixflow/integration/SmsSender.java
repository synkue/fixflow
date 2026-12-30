package com.fixflow.integration;

import com.fixflow.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 短信网关适配层：未配置时明确抛出未配置错误，绝不伪造发送成功。
 */
@Component
public class SmsSender {
    @Value("${fixflow.sms.provider:none}")
    private String provider;
    @Value("${fixflow.sms.access-key:}")
    private String accessKey;
    @Value("${fixflow.sms.secret:}")
    private String secret;
    @Value("${fixflow.sms.sign-name:}")
    private String signName;

    public boolean isConfigured() {
        return provider != null && !"none".equalsIgnoreCase(provider) && !provider.isBlank()
                && accessKey != null && !accessKey.isBlank() && secret != null && !secret.isBlank();
    }

    public String provider() {
        return provider == null ? "none" : provider;
    }

    public void sendCode(String phone, String code) {
        if (!isConfigured()) {
            throw new BizException(503, "短信服务未配置，暂时无法发送验证码，请使用报修查询凭证查询进度");
        }
        throw new BizException(503, "短信服务商 [" + provider + "] 适配通道尚未接入，无法发送验证码");
    }
}
