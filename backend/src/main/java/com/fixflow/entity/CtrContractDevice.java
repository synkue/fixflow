package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ctr_contract_device")
public class CtrContractDevice {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long contractId;
    private Long deviceId;
}
