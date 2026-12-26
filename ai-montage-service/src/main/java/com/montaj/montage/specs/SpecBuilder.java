package com.montaj.montage.specs;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.montaj.montage.dto.OrderSummary;
import com.montaj.montage.models.EditJob;
import com.montaj.montage.models.Genre;
import com.montaj.montage.models.Template;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Builds the Edit Spec: a structured JSON document that tells the AI executor exactly
 * how to edit the video. It joins 3 sources:
 *   1) the order (from the Order Service)    -> purpose, audience, duration, deadline
 *   2) the template (reference video style)  -> structure, pacing, captions, music, color
 *   3) the client's answers, footage and liked references -> the content of this specific video
 * and adds the evaluation criteria: general first, then genre-specific.
 */
@Component
public class SpecBuilder {

    /** General criteria that every video must pass, whatever its genre. */
    private static final List<String> GENERAL_CRITERIA = List.of(
        "Final duration is within 10% of the requested duration",
        "No black frames, flash frames or unintended jump cuts",
        "Voice is clear and audio levels are consistent",
        "Captions are readable, correctly spelled and in sync",
        "All points the client asked to focus on appear in the video");

    private final ObjectMapper mapper;
    private final Map<Genre, GenreRules> rulesByGenre = new EnumMap<>(Genre.class);
    private final String executor;
    private final String specVersion;

    public SpecBuilder(ObjectMapper mapper, List<GenreRules> allRules,
                       @Value("${montaj.montage.executor}") String executor,
                       @Value("${montaj.montage.spec-version}") String specVersion) {
        this.mapper = mapper;
        allRules.forEach(r -> rulesByGenre.put(r.genre(), r));    // one strategy per genre
        this.executor = executor;                                  // values from the Config Server
        this.specVersion = specVersion;
    }

    public String build(EditJob job, Template template, OrderSummary order) {
        ObjectNode spec = mapper.createObjectNode();
        spec.put("specVersion", specVersion);
        spec.put("executor", executor);

        ObjectNode o = spec.putObject("order");
        o.put("id", order.id());
        o.put("client", order.clientName());
        o.put("purpose", order.purpose());
        o.put("targetAudience", order.targetAudience());
        o.put("deadline", order.deadline() == null ? null : order.deadline().toString());

        ObjectNode t = spec.putObject("template");
        t.put("code", template.getCode());
        t.put("name", template.getName());
        t.put("genre", template.getGenre().name());
        t.put("referenceVideo", template.getReferenceVideo());

        ObjectNode format = spec.putObject("format");
        format.put("aspectRatio", template.getAspectRatio());
        int duration = order.durationSeconds() != null ? order.durationSeconds()
                                                      : template.getTargetDurationSeconds();
        format.put("durationSeconds", duration);

        ArrayNode structure = spec.putArray("structure");
        for (int i = 0; i < template.getSections().size(); i++) {
            structure.addObject().put("step", i + 1).put("section", template.getSections().get(i));
        }

        ObjectNode style = spec.putObject("style");
        style.put("pacing", template.getPacing());
        style.put("captions", template.getCaptionStyle());
        style.put("music", template.getMusicStyle());
        style.put("color", template.getColorLook());

        spec.set("clientAnswers", mapper.valueToTree(job.getAnswers()));
        // footage grouped by folder, e.g. { "Appeals / testimonies": [ ... ], "Distribution": [ ... ] }
        ObjectNode footage = spec.putObject("footage");
        job.getFootage().forEach(f -> {
            ArrayNode group = footage.has(f.getGroup()) ? (ArrayNode) footage.get(f.getGroup()) : footage.putArray(f.getGroup());
            group.add(f.getRef());
        });

        // work the AI agent does before editing (e.g. transcribe the appeals and pick the strongest lines)
        spec.set("preparationTasks", mapper.valueToTree(template.getPreparationTasks()));

        if (job.getPrimaryReference() != null) {
            spec.putObject("primaryReference")
                .put("url", job.getPrimaryReference().getUrl())
                .put("likedAspect", job.getPrimaryReference().getLikedAspect())
                .put("analysis", "frame-by-frame: shots, timing, captions, transitions, music cuts, colour");
        }

        // what the client liked in each reference video: the executor copies THAT part of the style
        ArrayNode refs = spec.putArray("references");
        job.getReferences().forEach(r -> refs.addObject()
                .put("url", r.getUrl())
                .put("section", r.getSection())
                .put("likedAspect", r.getLikedAspect()));
        spec.set("genreRules", mapper.valueToTree(rulesByGenre.get(template.getGenre()).editingRules()));

        ObjectNode evaluation = spec.putObject("evaluation");
        evaluation.set("general", mapper.valueToTree(GENERAL_CRITERIA));
        evaluation.set("genreSpecific", mapper.valueToTree(template.getEvaluationCriteria()));

        try {
            return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(spec);
        } catch (Exception e) {
            throw new IllegalStateException("Could not write the edit spec", e);
        }
    }
}
