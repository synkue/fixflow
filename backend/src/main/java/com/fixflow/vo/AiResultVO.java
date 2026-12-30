package com.fixflow.vo;

import lombok.Data;

import java.util.Map;

@Data
public class AiResultVO {
    private String scene;
    private boolean suggestion = true;
    private String provider;
    private String model;
    private boolean fallback;
    private String content;
    private Map<String, Object> structured;
    private String disclaimer = "以上内容为系统或 AI 生成的建议，仅供参考，须由具备权限的人员人工确认后执行；系统不会自动执行涉及派单、资金和库存的操作。";
    private long durationMs;
}
