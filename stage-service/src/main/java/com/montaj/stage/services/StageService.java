package com.montaj.stage.services;

import com.montaj.stage.clients.OrderClient;
import com.montaj.stage.dto.OrderSummary;
import com.montaj.stage.dto.StageDetails;
import com.montaj.stage.dto.StageRequest;
import com.montaj.stage.dto.StatusRequest;
import com.montaj.stage.models.Stage;
import com.montaj.stage.repositories.StageRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Business layer of the Stage Service.
 * Uses the repository for its own data (stage_db) and the OrderClient
 * to read order data from the Order Service through REST.
 */
@Service
public class StageService {

    private final StageRepository stageRepository;
    private final OrderClient orderClient;
    private final int includedRounds;

    public StageService(StageRepository stageRepository,
                        OrderClient orderClient,
                        @Value("${montaj.stages.included-rounds}") int includedRounds) {
        this.stageRepository = stageRepository;
        this.orderClient = orderClient;
        this.includedRounds = includedRounds;     // value comes from the Configuration Server
    }

    /** A stage can only be added to an existing, active order (checked in the Order Service). */
    public Stage addStage(StageRequest request) {
        OrderSummary order = orderClient.getOrder(request.orderId());   // REST call to Order Service

        if (!"ACTIVE".equals(order.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order " + order.id() + " is " + order.status() + ", stages cannot be added");
        }
        return stageRepository.save(
                new Stage(request.orderId(), request.name(), request.sequenceNo(), includedRounds));
    }

    public List<Stage> getStagesOfOrder(Long orderId) {
        return stageRepository.findByOrderIdOrderBySequenceNo(orderId);
    }

    /** Throws 404 Not Found if the stage does not exist. */
    public Stage getStageById(Long id) {
        return stageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Stage " + id + " not found"));
    }

    /** One stage + the summary of its order, combined from the two services. */
    public StageDetails getStageWithOrder(Long id) {
        Stage stage = getStageById(id);
        OrderSummary order = orderClient.getOrder(stage.getOrderId());  // REST call to Order Service
        return new StageDetails(stage, order);
    }

    /** Review, approve, or revision round. Breaking a rule of the stage gives 409 Conflict. */
    public Stage changeStatus(Long id, StatusRequest request) {
        Stage stage = getStageById(id);
        try {
            stage.changeStatus(request.status(), request.previewUrl(), request.note());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
        return stageRepository.save(stage);
    }
}
