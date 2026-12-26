package com.montaj.stage.dto;

import com.montaj.stage.models.Stage;

/** A stage together with the summary of its order (combined from the two services). */
public record StageDetails(Stage stage, OrderSummary order) {
}
