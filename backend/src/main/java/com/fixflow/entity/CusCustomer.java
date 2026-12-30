package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("cus_customer")
public class CusCustomer {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String customerNo;
    private String name;
    private String type;
    private String contactName;
    private String phone;
    private String phoneAlt;
    private String address;
    private String tags;
    private String level;
    private String source;
    private String remark;
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
