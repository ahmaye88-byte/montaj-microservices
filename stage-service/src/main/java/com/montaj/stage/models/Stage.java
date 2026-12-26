package com.montaj.stage.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * One stage of an order (e.g. Script, Voice-over, Animation).
 * Stored in the Stage Service's own database (stage_db).
 * Note: only the orderId is stored here, not a copy of the order.
 * The order details are read from the Order Service when needed.
 */
@Entity
@Table(name = "stages")
public class Stage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;                  // reference to the order in the Order Service

    private String name;

    private Integer sequenceNo;            // position of the stage in the pipeline

    @Enumerated(EnumType.STRING)
    private StageStatus status = StageStatus.WAITING;

    private Integer includedRounds;        // from the Configuration Server (2)

    private Integer usedRounds = 0;

    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime approvedAt;

    @Column(length = 1000)
    private String previewUrl;             // link to the version sent for review (Drive, Vimeo ...)

    @Column(length = 2000)
    private String revisionNote;           // what the client asked to change in the last revision round

    protected Stage() { }                  // needed by JPA

    public Stage(Long orderId, String name, Integer sequenceNo, Integer includedRounds) {
        this.orderId = orderId;
        this.name = name;
        this.sequenceNo = sequenceNo;
        this.includedRounds = includedRounds;
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public String getName() { return name; }
    public Integer getSequenceNo() { return sequenceNo; }
    public StageStatus getStatus() { return status; }
    public Integer getIncludedRounds() { return includedRounds; }
    public Integer getUsedRounds() { return usedRounds; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public String getPreviewUrl() { return previewUrl; }
    public String getRevisionNote() { return revisionNote; }

    /**
     * Changes the status of the stage following the Montaj rules (Features F5 and F7):
     *  - an approved stage is locked and cannot change;
     *  - going back from IN_REVIEW to IN_PROGRESS means the client asked for a revision,
     *    so one revision round is used; when all included rounds are used, it is refused.
     */
    public void changeStatus(StageStatus newStatus) {
        changeStatus(newStatus, null, null);
    }

    /**
     * Same as above, plus:
     *  - when the stage is sent for review, previewUrl is the link to the version the client will watch;
     *  - when the client asks for a revision, note is what he wants changed.
     */
    public void changeStatus(StageStatus newStatus, String previewUrl, String note) {
        if (status == StageStatus.APPROVED) {
            throw new IllegalStateException("Stage is already approved and locked");
        }
        if (status == StageStatus.IN_REVIEW && newStatus == StageStatus.IN_PROGRESS) {
            if (usedRounds >= includedRounds) {
                throw new IllegalStateException(
                        "All " + includedRounds + " included revision rounds are used; an extra round needs the provider's approval");
            }
            usedRounds++;
            revisionNote = note;
        }
        if (newStatus == StageStatus.IN_REVIEW && previewUrl != null && !previewUrl.isBlank()) {
            this.previewUrl = previewUrl.trim();
        }
        if (newStatus == StageStatus.APPROVED) {
            approvedAt = LocalDateTime.now();
        }
        status = newStatus;
    }
}
