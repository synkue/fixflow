package com.fixflow.integration;

/**
 * AI 服务提供商适配接口：业务代码只依赖该接口，不绑定具体厂商。
 * API Key 仅从后端环境变量读取；未配置时由业务层降级到本地知识库检索。
 */
public interface AiProvider {
    String providerName();

    String model();

    boolean isConfigured();

    String chat(String systemPrompt, String userPrompt) throws Exception;
}
