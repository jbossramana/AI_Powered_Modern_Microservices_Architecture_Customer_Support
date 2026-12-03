package com.example.support.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SupportRequest(
    @NotBlank String customerId,
    @NotBlank String subscriptionId,
    @NotBlank String ticket,
    @NotNull Double refundAmount
) {}
