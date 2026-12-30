package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record DeviceDTO(@NotNull(message = "所属客户不能为空") Long customerId,
                        @NotBlank(message = "设备名称不能为空") String name,
                        Long categoryId,
                        String brand,
                        String model,
                        String sn,
                        String location,
                        LocalDate purchaseDate,
                        LocalDate installDate,
                        LocalDate warrantyStart,
                        LocalDate warrantyEnd,
                        String status,
                        String photoUrl,
                        String remark) {
}
