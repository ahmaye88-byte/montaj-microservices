package com.montaj.stage.controllers;

import com.montaj.stage.dto.StageDetails;
import com.montaj.stage.dto.StageRequest;
import com.montaj.stage.dto.StatusRequest;
import com.montaj.stage.models.Stage;
import com.montaj.stage.services.StageService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * RESTful interface of the Stage Service.
 *   POST /api/stages                 -> Create a stage (checks the order in the Order Service first)
 *   GET  /api/stages?orderId={id}    -> Read the stages of an order
 *   GET  /api/stages/{id}            -> Read one stage
 *   GET  /api/stages/{id}/details    -> Read one stage + its order (data from the Order Service)
 *   PUT  /api/stages/{id}/status     -> Update the status (review, approve, revision round)
 */
@RestController
@RequestMapping("/api/stages")
public class StageController {

    private final StageService stageService;

    public StageController(StageService stageService) {      // dependency injection
        this.stageService = stageService;
    }

    /** Create: HTTP POST. */
    @PostMapping
    public ResponseEntity<Stage> create(@Valid @RequestBody StageRequest request) {
        Stage saved = stageService.addStage(request);
        return ResponseEntity
                .created(URI.create("/api/stages/" + saved.getId()))
                .body(saved);
    }

    /** Read: HTTP GET, all stages of one order. */
    @GetMapping
    public List<Stage> readByOrder(@RequestParam Long orderId) {
        return stageService.getStagesOfOrder(orderId);
    }

    /** Read: HTTP GET, one stage. */
    @GetMapping("/{id}")
    public Stage readOne(@PathVariable Long id) {
        return stageService.getStageById(id);
    }

    /** Read: HTTP GET, one stage with its order details retrieved from the Order Service. */
    @GetMapping("/{id}/details")
    public StageDetails readDetails(@PathVariable Long id) {
        return stageService.getStageWithOrder(id);
    }

    /** Update: HTTP PUT. Body example: {"status": "IN_REVIEW", "previewUrl": "https://..."} */
    @PutMapping("/{id}/status")
    public Stage updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return stageService.changeStatus(id, request);
    }
}
