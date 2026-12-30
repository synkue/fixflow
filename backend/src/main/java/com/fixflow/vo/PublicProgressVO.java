package com.fixflow.vo;

import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

@Data
public class PublicProgressVO {
    private String ticketNo;
    private String status;
    private String statusLabel;
    private String faultCategory;
    private String faultDesc;
    private OffsetDateTime createdAt;
    private OffsetDateTime completedAt;
    private List<TimelineItem> timeline;

    @Data
    public static class TimelineItem {
        private String status;
        private String statusLabel;
        private String reason;
        private OffsetDateTime time;
    }
}
