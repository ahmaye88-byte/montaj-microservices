package com.montaj.montage.services;

import com.montaj.montage.clients.OrderClient;
import com.montaj.montage.dto.EditJobRequest;
import com.montaj.montage.dto.JobStatusRequest;
import com.montaj.montage.dto.OrderSummary;
import com.montaj.montage.models.EditJob;
import com.montaj.montage.models.FootageItem;
import com.montaj.montage.models.Genre;
import com.montaj.montage.models.ReferenceNote;
import com.montaj.montage.models.Template;
import com.montaj.montage.repositories.EditJobRepository;
import com.montaj.montage.specs.SpecBuilder;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Business layer of the AI edit jobs.
 * Creating a job = check the order (REST) + check the template + check the requirements are complete
 *                  + generate the edit spec.
 */
@Service
public class EditJobService {

    private final EditJobRepository repository;
    private final TemplateService templateService;
    private final OrderClient orderClient;
    private final SpecBuilder specBuilder;

    public EditJobService(EditJobRepository repository, TemplateService templateService,
                          OrderClient orderClient, SpecBuilder specBuilder) {
        this.repository = repository;
        this.templateService = templateService;
        this.orderClient = orderClient;
        this.specBuilder = specBuilder;
    }

    public EditJob create(EditJobRequest request) {
        OrderSummary order = orderClient.getOrder(request.orderId());        // REST call to Order Service
        if (!"ACTIVE".equals(order.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order " + order.id() + " is " + order.status() + ", it cannot get an edit job");
        }
        Template template = templateService.findById(request.templateId());

        // Requirements completeness: every question of the template must have an answer
        List<String> missing = template.getQuestions().stream()
                .filter(q -> request.answers().get(q) == null || request.answers().get(q).isBlank())
                .toList();
        if (!missing.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The brief is not complete. Missing answers: " + String.join(" | ", missing));
        }

        // CUSTOM and AI_VIDEO templates: the client's own reference video is required (its style is extracted from it)
        ReferenceNote primary = null;
        if (template.getGenre() == Genre.CUSTOM || template.getGenre() == Genre.AI_VIDEO) {
            if (request.primaryReference() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "This template needs the link of your reference video and what you like in it");
            }
            primary = new ReferenceNote(request.primaryReference().url(), null, request.primaryReference().likedAspect());
        }

        List<FootageItem> footage = request.footage().stream()
                .map(f -> new FootageItem(f.group() == null || f.group().isBlank() ? "General" : f.group(), f.ref()))
                .toList();

        List<ReferenceNote> references = request.referencesOrEmpty().stream()
                .map(r -> new ReferenceNote(r.url(), r.section(), r.likedAspect()))
                .toList();

        EditJob job = new EditJob(order.id(), template.getId(), request.answers(), footage, references, primary);
        job.setEditSpec(specBuilder.build(job, template, order));
        return repository.save(job);
    }

    public List<EditJob> findByOrder(Long orderId) {
        return repository.findByOrderIdOrderByIdDesc(orderId);
    }

    public List<EditJob> findAll() {
        return repository.findAll();
    }

    public EditJob findById(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Edit job " + id + " not found"));
    }

    public EditJob changeStatus(Long id, JobStatusRequest request) {
        EditJob job = findById(id);
        try {
            job.moveTo(request.status(), request.resultUrl(), request.note());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
        return repository.save(job);
    }
}
