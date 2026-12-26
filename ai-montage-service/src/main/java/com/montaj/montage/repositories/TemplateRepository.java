package com.montaj.montage.repositories;

import com.montaj.montage.models.Genre;
import com.montaj.montage.models.Template;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TemplateRepository extends JpaRepository<Template, Long> {
    List<Template> findByGenre(Genre genre);
    boolean existsByCode(String code);
    java.util.Optional<Template> findByCode(String code);
}
