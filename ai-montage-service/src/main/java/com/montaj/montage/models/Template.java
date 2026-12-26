package com.montaj.montage.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.List;

/**
 * A montage template built from a reference video that the provider liked.
 * It describes HOW a video of this genre is edited (structure, pacing, captions, music, color)
 * and WHAT the client must answer before the editing starts (the requirement questions).
 */
@Entity
@Table(name = "templates")
public class Template {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(unique = true)
    private String code;                    // short unique name, e.g. HUMANITARIAN-DISTRIBUTION

    @NotBlank
    private String name;

    private String nameAr;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Genre genre;

    @Column(length = 1000)
    private String description;

    private String referenceVideo;          // the reference video this template was extracted from

    @Positive
    private Integer targetDurationSeconds;

    private String aspectRatio;             // 16:9, 9:16, 1:1

    // ---- the editing style extracted from the reference video ----
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn
    @Column(length = 500)
    private List<String> sections = new ArrayList<>();       // the structure, in order

    @Column(length = 500) private String pacing;
    @Column(length = 500) private String captionStyle;
    @Column(length = 500) private String musicStyle;
    @Column(length = 500) private String colorLook;

    // ---- requirements engineering: questions the client must answer ----
    @NotEmpty
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn
    @Column(length = 500)
    private List<String> questions = new ArrayList<>();

    // ---- the folders the client uploads footage into (e.g. "Appeals / testimonies", "Distribution") ----
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn
    @Column(length = 300)
    private List<String> footageGroups = new ArrayList<>();

    // ---- work the AI agent does before editing (things the client cannot do, e.g. transcribing appeals) ----
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn
    @Column(length = 500)
    private List<String> preparationTasks = new ArrayList<>();

    // ---- genre-specific evaluation criteria for the final video ----
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn
    @Column(length = 500)
    private List<String> evaluationCriteria = new ArrayList<>();

    // ---- getters and setters ----
    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getNameAr() { return nameAr; }
    public void setNameAr(String nameAr) { this.nameAr = nameAr; }
    public Genre getGenre() { return genre; }
    public void setGenre(Genre genre) { this.genre = genre; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getReferenceVideo() { return referenceVideo; }
    public void setReferenceVideo(String referenceVideo) { this.referenceVideo = referenceVideo; }
    public Integer getTargetDurationSeconds() { return targetDurationSeconds; }
    public void setTargetDurationSeconds(Integer s) { this.targetDurationSeconds = s; }
    public String getAspectRatio() { return aspectRatio; }
    public void setAspectRatio(String aspectRatio) { this.aspectRatio = aspectRatio; }
    public List<String> getSections() { return sections; }
    public void setSections(List<String> sections) { this.sections = sections; }
    public String getPacing() { return pacing; }
    public void setPacing(String pacing) { this.pacing = pacing; }
    public String getCaptionStyle() { return captionStyle; }
    public void setCaptionStyle(String captionStyle) { this.captionStyle = captionStyle; }
    public String getMusicStyle() { return musicStyle; }
    public void setMusicStyle(String musicStyle) { this.musicStyle = musicStyle; }
    public String getColorLook() { return colorLook; }
    public void setColorLook(String colorLook) { this.colorLook = colorLook; }
    public List<String> getQuestions() { return questions; }
    public void setQuestions(List<String> questions) { this.questions = questions; }
    public List<String> getFootageGroups() { return footageGroups; }
    public void setFootageGroups(List<String> g) { this.footageGroups = g; }
    public List<String> getPreparationTasks() { return preparationTasks; }
    public void setPreparationTasks(List<String> t) { this.preparationTasks = t; }
    public List<String> getEvaluationCriteria() { return evaluationCriteria; }
    public void setEvaluationCriteria(List<String> c) { this.evaluationCriteria = c; }
}
