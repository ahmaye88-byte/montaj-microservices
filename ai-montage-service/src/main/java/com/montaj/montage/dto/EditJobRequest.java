package com.montaj.montage.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * Body of POST /api/edit-jobs: which order, which template, the client's answers,
 * the footage grouped by folder, the references he liked, and (for the CUSTOM template)
 * the primary reference video whose style is copied.
 */
public record EditJobRequest(@NotNull Long orderId,
                             @NotNull Long templateId,
                             @NotNull Map<String, String> answers,
                             @NotEmpty List<@Valid FootageRequest> footage,
                             List<@Valid ReferenceRequest> references,
                             @Valid ReferenceRequest primaryReference) {

    /** Never null, so the service does not need to check. */
    public List<ReferenceRequest> referencesOrEmpty() {
        return references == null ? List.of() : references;
    }
}
