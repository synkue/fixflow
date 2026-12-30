package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ContractDTO(@NotNull(message = "合同客户不能为空") Long customerId,
                          @NotBlank(message = "合同名称不能为空") String name,
                          String type,
                          BigDecimal amount,
                          @NotNull(message = "生效日期不能为空") LocalDate startDate,
                          @NotNull(message = "到期日期不能为空") LocalDate endDate,
                          String serviceScope,
                          Integer serviceTimes,
                          String serviceCycle,
                          String warrantyPolicy,
                          String attachmentUrl,
                          List<Long> deviceIds,
                          String remark) {
}
