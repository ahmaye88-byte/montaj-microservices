package com.montaj.montage.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;

/** The part of an order that this service needs, read from the Order Service through REST. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderSummary(Long id, String clientName, String serviceType, String purpose,
                           String targetAudience, Integer durationSeconds, LocalDate deadline,
                           String status) { }
