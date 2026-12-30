package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("srv_customer_signature")
public class SrvCustomerSignature {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long orderId;
    private String signerName;
    private String signatureData;
    private OffsetDateTime signedAt;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
