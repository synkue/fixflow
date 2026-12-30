package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("wko_order_attachment")
public class WkoOrderAttachment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long orderId;
    private String type;
    private String fileName;
    private String url;
    private Long sizeBytes;
    private Long uploadedBy;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
