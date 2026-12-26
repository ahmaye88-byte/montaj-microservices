package com.montaj.montage.controllers;

import com.montaj.montage.models.Genre;
import com.montaj.montage.models.Template;
import com.montaj.montage.services.TemplateService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 *   GET  /api/templates              -> all templates (optional ?genre=HUMANITARIAN)
 *   GET  /api/templates/{id}         -> one template
 *   POST /api/templates              -> add a new template (provider)
 */
@RestController
@RequestMapping("/api/templates")
public class TemplateController {

    private final TemplateService service;

    public TemplateController(TemplateService service) {
        this.service = service;
    }

    @GetMapping
    public List<Template> readAll(@RequestParam(required = false) Genre genre) {
        return service.findAll(genre);
    }

    @GetMapping("/{id}")
    public Template readOne(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<Template> create(@Valid @RequestBody Template template) {
        Template saved = service.create(template);
        return ResponseEntity.created(URI.create("/api/templates/" + saved.getId())).body(saved);
    }
}
