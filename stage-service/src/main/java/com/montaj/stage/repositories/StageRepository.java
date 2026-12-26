package com.montaj.stage.repositories;

import com.montaj.stage.models.Stage;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StageRepository extends JpaRepository<Stage, Long> {

    /** All stages of one order, in pipeline order. */
    List<Stage> findByOrderIdOrderBySequenceNo(Long orderId);
}
