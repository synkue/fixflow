package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record SignatureDTO(@NotBlank(message = "请填写签署人姓名") String signerName,
                           @NotBlank(message = "请提供客户签名") String signatureData) {
}
