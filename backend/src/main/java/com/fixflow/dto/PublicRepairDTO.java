package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;
import java.util.List;

public record PublicRepairDTO(@NotBlank(message = "请填写联系人") String name,
                              @NotBlank(message = "请填写联系电话") String phone,
                              @NotBlank(message = "请填写服务地址") String address,
                              Long deviceId,
                              String deviceType,
                              String deviceModel,
                              String faultCategory,
                              @NotBlank(message = "请描述故障现象") String faultDesc,
                              String urgency,
                              OffsetDateTime appointmentTime,
                              List<String> images,
                              String captchaId,
                              String captchaCode) {
}
