package com.fixflow.dto;

import jakarta.validation.constraints.NotNull;

public record PublicQueryDTO(@NotNull(message = "缺少工单号") String ticketNo,
                             String queryToken,
                             String phone,
                             String smsCode) {
}
