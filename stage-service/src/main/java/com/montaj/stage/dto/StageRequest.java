package com.montaj.stage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** The JSON body that the client sends to create a stage. */
public record StageRequest(
        @NotNull Long orderId,
        @NotBlank String name,
        @NotNull @Positive Integer sequenceNo) {
}
