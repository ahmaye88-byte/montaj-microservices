package com.montaj.order.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * An order placed by a client through the provider's order link,
 * together with its brief. Stored in the Order Service's own database (order_db).
 */
@Entity
@Table(name = "orders")
public class Order {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)   // set by the server, never by the request body
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String clientName;

    @NotBlank
    private String clientContact;          // phone (WhatsApp) or email

    @NotNull
    @Enumerated(EnumType.STRING)
    private ServiceType serviceType;

    private String startStage;             // the client can start at any stage (F2)

    // ---- the brief (F3) ----
    @NotBlank
    @Column(length = 1000)
    private String purpose;

    private String targetAudience;

    @Positive
    private Integer durationSeconds;

    @Column(length = 1000)
    private String referenceLinks;

    @Column(length = 2000)
    private String focusPoints;

    @Future
    private LocalDate deadline;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)   // set by the server, never by the request body
    @Enumerated(EnumType.STRING)
    private OrderStatus status = OrderStatus.ACTIVE;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)   // set by the server, never by the request body
    private LocalDateTime createdAt = LocalDateTime.now();

    /**
     * Secret part of the client's tracking link (#/track/{trackingToken}).
     * A random UUID, so a client cannot open another client's order by changing a number.
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)   // set by the server, never by the request body
    @Column(unique = true, updatable = false, length = 36)
    private String trackingToken = UUID.randomUUID().toString();

    // ---- getters and setters ----
    public Long getId() { return id; }
    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }
    public String getClientContact() { return clientContact; }
    public void setClientContact(String clientContact) { this.clientContact = clientContact; }
    public ServiceType getServiceType() { return serviceType; }
    public void setServiceType(ServiceType serviceType) { this.serviceType = serviceType; }
    public String getStartStage() { return startStage; }
    public void setStartStage(String startStage) { this.startStage = startStage; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public String getTargetAudience() { return targetAudience; }
    public void setTargetAudience(String targetAudience) { this.targetAudience = targetAudience; }
    public Integer getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(Integer durationSeconds) { this.durationSeconds = durationSeconds; }
    public String getReferenceLinks() { return referenceLinks; }
    public void setReferenceLinks(String referenceLinks) { this.referenceLinks = referenceLinks; }
    public String getFocusPoints() { return focusPoints; }
    public void setFocusPoints(String focusPoints) { this.focusPoints = focusPoints; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public OrderStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getTrackingToken() { return trackingToken; }
}
