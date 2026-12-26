package com.montaj.montage.services;

import com.montaj.montage.models.Genre;
import com.montaj.montage.models.Template;
import com.montaj.montage.repositories.TemplateRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TemplateService {

    private final TemplateRepository repository;

    public TemplateService(TemplateRepository repository) {
        this.repository = repository;
    }

    public List<Template> findAll(Genre genre) {
        return genre == null ? repository.findAll() : repository.findByGenre(genre);
    }

    public Template findById(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Template " + id + " not found"));
    }

    public Template create(Template template) {
        if (repository.existsByCode(template.getCode())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A template with code " + template.getCode() + " already exists");
        }
        return repository.save(template);
    }
}
