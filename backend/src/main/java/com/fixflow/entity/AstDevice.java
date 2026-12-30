package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
@TableName("ast_device")
public class AstDevice {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long customerId;
    private String deviceNo;
    private String name;
    private Long categoryId;
    private String brand;
    private String model;
    private String sn;
    private String location;
    private LocalDate purchaseDate;
    private LocalDate installDate;
    private LocalDate warrantyStart;
    private LocalDate warrantyEnd;
    private String status;
    private String photoUrl;
    private String remark;
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
