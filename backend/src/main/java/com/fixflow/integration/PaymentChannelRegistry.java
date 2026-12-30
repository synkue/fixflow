package com.fixflow.integration;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class PaymentChannelRegistry {
    private final WechatPaymentChannel wechatPaymentChannel;
    private final AlipayPaymentChannel alipayPaymentChannel;

    public PaymentChannel get(String code) {
        if ("WECHAT".equalsIgnoreCase(code)) {
            return wechatPaymentChannel;
        }
        if ("ALIPAY".equalsIgnoreCase(code)) {
            return alipayPaymentChannel;
        }
        return null;
    }

    public List<Map<String, Object>> status() {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(offline("CASH", "现金"));
        list.add(offline("BANK", "银行转账"));
        list.add(offline("OTHER", "其他线下方式"));
        for (PaymentChannel channel : List.of(wechatPaymentChannel, alipayPaymentChannel)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", channel.code());
            m.put("name", channel.name());
            m.put("configured", channel.isConfigured());
            m.put("offline", false);
            m.put("hint", channel.configHint());
            list.add(m);
        }
        return list;
    }

    private Map<String, Object> offline(String code, String name) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code);
        m.put("name", name);
        m.put("configured", true);
        m.put("offline", true);
        m.put("hint", "线下收款登记：记录真实到账流水，不经过第三方在线网关");
        return m;
    }
}
