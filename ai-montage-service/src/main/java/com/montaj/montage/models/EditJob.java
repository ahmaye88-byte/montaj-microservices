package com.montaj.montage.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * An AI edit job: one order edited with one template.
 * It keeps only the IDs of the order (owned by the Order Service) and of the template,
 * never a copy of the order table (Domain Driven Design: each aggregate has one owner).
 */
@Entity
@Table(name = "edit_jobs")
public class EditJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long orderId;                   // reference to the Order aggregate (Order Service)

    @Column(nullable = false)
    private Long templateId;

    /** The client's answers to the template's questions (question -> answer). */
    @ElementCollection(fetch = FetchType.EAGER)
    @MapKeyColumn(name = "question", length = 500)
    @Column(name = "answer", length = 2000)
    private Map<String, String> answers = new LinkedHashMap<>();

    /** The footage the client uploaded, each file or link with its folder (group). */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "edit_job_footage_items")
    @OrderColumn
    private List<FootageItem> footage = new ArrayList<>();

    /** CUSTOM template only: the client's own reference video, analysed frame by frame. */
    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "url", column = @Column(name = "primary_ref_url", length = 1000)),
        @AttributeOverride(name = "section", column = @Column(name = "primary_ref_section")),
        @AttributeOverride(name = "likedAspect", column = @Column(name = "primary_ref_liked", length = 1000))
    })
    private ReferenceNote primaryReference;

    /** Reference videos the client liked, and what he liked in each one. */
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn
    private List<ReferenceNote> references = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    private EditJobStatus status = EditJobStatus.SPEC_READY;

    /** The generated edit spec (JSON) - the input of the AI executor. */
    @Column(columnDefinition = "text")
    private String editSpec;

    private String resultUrl;               // link of the edited video when DELIVERED

    @Column(length = 1000)
    private String note;

    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected EditJob() { }                 // for JPA

    public EditJob(Long orderId, Long templateId, Map<String, String> answers, List<FootageItem> footage,
                   List<ReferenceNote> references, ReferenceNote primaryReference) {
        this.orderId = orderId;
        this.templateId = templateId;
        this.answers = new LinkedHashMap<>(answers);
        this.footage = new ArrayList<>(footage);
        this.references = new ArrayList<>(references);
        this.primaryReference = primaryReference;
    }

    /** Moves the job to a new status if the life-cycle rules allow it. */
    public void moveTo(EditJobStatus next, String resultUrl, String note) {
        if (!status.canMoveTo(next)) {
            throw new IllegalStateException("An edit job cannot move from " + status + " to " + next);
        }
        if (next == EditJobStatus.DELIVERED && (resultUrl == null || resultUrl.isBlank())) {
            throw new IllegalStateException("A delivered job must have the link of the edited video");
        }
        this.status = next;
        if (resultUrl != null && !resultUrl.isBlank()) this.resultUrl = resultUrl;
        if (note != null) this.note = note;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Long getTemplateId() { return templateId; }
    public Map<String, String> getAnswers() { return answers; }
    public List<FootageItem> getFootage() { return footage; }
    public ReferenceNote getPrimaryReference() { return primaryReference; }
    public List<ReferenceNote> getReferences() { return references; }
    public EditJobStatus getStatus() { return status; }
    @JsonIgnore                              // read it through GET /api/edit-jobs/{id}/spec
    public String getEditSpec() { return editSpec; }
    public void setEditSpec(String editSpec) { this.editSpec = editSpec; }
    public String getResultUrl() { return resultUrl; }
    public String getNote() { return note; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
