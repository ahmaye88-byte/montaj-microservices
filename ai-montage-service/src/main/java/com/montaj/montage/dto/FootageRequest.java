package com.montaj.montage.dto;

import jakarta.validation.constraints.NotBlank;

/** One footage file or link in POST /api/edit-jobs, with its folder (group). */
public record FootageRequest(String group, @NotBlank String ref) { }
