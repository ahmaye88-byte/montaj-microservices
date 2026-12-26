package com.montaj.stage.dto;

import com.montaj.stage.models.StageStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * The JSON body to change the status of a stage, for example:
 *   {"status": "IN_REVIEW", "previewUrl": "https://vimeo.com/..."}   provider sends a version for review
 *   {"status": "IN_PROGRESS", "note": "Change the music"}             client asks for a revision
 *   {"status": "APPROVED"}                                             client approves
 */
public record StatusRequest(
        @NotNull StageStatus status,
        @Size(max = 1000) @Pattern(regexp = "^https?://.+", message = "previewUrl must start with http:// or https://") String previewUrl,
        @Size(max = 2000) String note) {
}
