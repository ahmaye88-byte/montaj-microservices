package com.montaj.montage.repositories;

import com.montaj.montage.models.EditJob;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EditJobRepository extends JpaRepository<EditJob, Long> {
    List<EditJob> findByOrderIdOrderByIdDesc(Long orderId);
}
