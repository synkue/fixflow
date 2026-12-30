package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("srv_record_attachment")
public class SrvRecordAttachment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long orderId;
    private Long recordId;
    private String stage;
    private String url;
    private String fileName;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
