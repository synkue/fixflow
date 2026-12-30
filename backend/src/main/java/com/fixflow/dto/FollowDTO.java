package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

public record FollowDTO(@NotNull(message = "客户不能为空") Long customerId,
                        @NotBlank(message = "跟进内容不能为空") String content,
                        OffsetDateTime nextFollowAt) {
}
