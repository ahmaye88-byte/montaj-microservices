package com.montaj.montage.dto;

import com.montaj.montage.models.EditJobStatus;
import jakarta.validation.constraints.NotNull;

/** Body of PUT /api/edit-jobs/{id}/status. */
public record JobStatusRequest(@NotNull EditJobStatus status, String resultUrl, String note) { }
