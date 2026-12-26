package com.montaj.montage.controllers;

import com.montaj.montage.dto.EditJobRequest;
import com.montaj.montage.dto.JobStatusRequest;
import com.montaj.montage.models.EditJob;
import com.montaj.montage.services.EditJobService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 *   POST /api/edit-jobs                 -> create a job (checks order + template + answers, builds the spec)
 *   GET  /api/edit-jobs?orderId={id}    -> the jobs of an order
 *   GET  /api/edit-jobs/{id}            -> one job
 *   GET  /api/edit-jobs/{id}/spec       -> the edit spec only (JSON for the AI executor)
 *   PUT  /api/edit-jobs/{id}/status     -> IN_EDITING, DELIVERED (with resultUrl) or back to SPEC_READY
 */
@RestController
@RequestMapping("/api/edit-jobs")
public class EditJobController {

    private final EditJobService service;

    public EditJobController(EditJobService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<EditJob> create(@Valid @RequestBody EditJobRequest request) {
        EditJob saved = service.create(request);
        return ResponseEntity.created(URI.create("/api/edit-jobs/" + saved.getId())).body(saved);
    }

    @GetMapping
    public List<EditJob> read(@RequestParam(required = false) Long orderId) {
        return orderId == null ? service.findAll() : service.findByOrder(orderId);
    }

    @GetMapping("/{id}")
    public EditJob readOne(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping(value = "/{id}/spec", produces = MediaType.APPLICATION_JSON_VALUE)
    public String readSpec(@PathVariable Long id) {
        return service.findById(id).getEditSpec();
    }

    @PutMapping("/{id}/status")
    public EditJob changeStatus(@PathVariable Long id, @Valid @RequestBody JobStatusRequest request) {
        return service.changeStatus(id, request);
    }
}
