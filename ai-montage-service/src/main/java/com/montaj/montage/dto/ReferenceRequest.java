package com.montaj.montage.dto;

import jakarta.validation.constraints.NotBlank;

/** One reference in POST /api/edit-jobs: the link, the section it is for, and what the client liked in it. */
public record ReferenceRequest(@NotBlank String url, String section, @NotBlank String likedAspect) { }
