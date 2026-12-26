package com.montaj.montage.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.montaj.montage.clients.OrderClient;
import com.montaj.montage.dto.EditJobRequest;
import com.montaj.montage.dto.FootageRequest;
import com.montaj.montage.dto.OrderSummary;
import com.montaj.montage.dto.ReferenceRequest;
import com.montaj.montage.models.EditJob;
import com.montaj.montage.models.Genre;
import com.montaj.montage.models.Template;
import com.montaj.montage.repositories.EditJobRepository;
import com.montaj.montage.specs.AiVideoRules;
import com.montaj.montage.specs.CommercialRules;
import com.montaj.montage.specs.CustomReferenceRules;
import com.montaj.montage.specs.DocumentaryRules;
import com.montaj.montage.specs.HumanitarianRules;
import com.montaj.montage.specs.SpecBuilder;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Unit tests of the business rules for creating an edit job.
 * The Order Service and the database are replaced by Mockito mocks.
 */
class EditJobServiceTest {

    private static final String Q1 = "Who is the donor?";
    private static final String Q2 = "How many items?";

    private EditJobRepository repository;
    private TemplateService templateService;
    private OrderClient orderClient;
    private EditJobService service;

    @BeforeEach
    void setUp() {
        repository = mock(EditJobRepository.class);
        templateService = mock(TemplateService.class);
        orderClient = mock(OrderClient.class);
        SpecBuilder specBuilder = new SpecBuilder(new ObjectMapper().findAndRegisterModules(),
                List.of(new HumanitarianRules(), new DocumentaryRules(), new CommercialRules(), new CustomReferenceRules(), new AiVideoRules()),
                "claude-agent", "1.0");
        service = new EditJobService(repository, templateService, orderClient, specBuilder);

        Template t = new Template();
        t.setCode("HUMANITARIAN-DISTRIBUTION");
        t.setName("Aid Distribution Film");
        t.setGenre(Genre.HUMANITARIAN);
        t.setTargetDurationSeconds(140);
        t.setAspectRatio("16:9");
        t.setSections(List.of("Testimony", "Quantity", "Distribution"));
        t.setQuestions(List.of(Q1, Q2));
        t.setEvaluationCriteria(List.of("Quantity is stated clearly"));
        t.setFootageGroups(List.of("Appeals / testimonies", "Distribution"));
        t.setPreparationTasks(List.of("Transcribe the appeals and choose the strongest opening line"));
        when(templateService.findById(1L)).thenReturn(t);
        when(repository.save(any(EditJob.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private OrderSummary order(String status) {
        return new OrderSummary(7L, "Rana", "VIDEO_EDITING", "Food parcels film", "Donors", 90,
                LocalDate.now().plusDays(10), status);
    }

    @Test
    void missingAnswersAreRejectedWith400AndListed() {
        when(orderClient.getOrder(7L)).thenReturn(order("ACTIVE"));
        EditJobRequest req = new EditJobRequest(7L, 1L, Map.of(Q1, "MIRAY"), List.of(new FootageRequest("Distribution", "a.mp4")), null, null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.create(req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains(Q2));
        verify(repository, never()).save(any());
    }

    @Test
    void orderThatIsNotActiveIsRejectedWith409() {
        when(orderClient.getOrder(7L)).thenReturn(order("COMPLETED"));
        EditJobRequest req = new EditJobRequest(7L, 1L, Map.of(Q1, "a", Q2, "b"), List.of(new FootageRequest(null, "a.mp4")), null, null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.create(req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void completeBriefCreatesJobWithSpecAndLikedReferences() {
        when(orderClient.getOrder(7L)).thenReturn(order("ACTIVE"));
        EditJobRequest req = new EditJobRequest(7L, 1L, Map.of(Q1, "MIRAY", Q2, "300 parcels"),
                List.of(new FootageRequest("Appeals / testimonies", "appeal.mp4"), new FootageRequest("Distribution", "handover.mp4")),
                List.of(new ReferenceRequest("https://youtu.be/ref1", "Quantity", "counting the parcels on screen")), null);

        EditJob job = service.create(req);

        assertEquals(1, job.getReferences().size());
        assertTrue(job.getEditSpec().contains("counting the parcels on screen"));
        assertTrue(job.getEditSpec().contains("\"genreRules\""));
        assertTrue(job.getEditSpec().contains("\"durationSeconds\" : 90"));
        assertTrue(job.getEditSpec().contains("\"Appeals / testimonies\" : [ \"appeal.mp4\" ]"));
        assertTrue(job.getEditSpec().contains("strongest opening line"));
    }

    @Test
    void aiVideoIsGeneratedFromTheAnalysedReferenceVideo() {
        Template ai = new Template();
        ai.setCode("AI-PRODUCT-FROM-REFERENCE");
        ai.setGenre(Genre.AI_VIDEO);
        ai.setTargetDurationSeconds(30);
        ai.setQuestions(List.of("What is the product name?"));
        when(templateService.findById(3L)).thenReturn(ai);
        when(orderClient.getOrder(7L)).thenReturn(order("ACTIVE"));
        Map<String, String> answers = Map.of("What is the product name?", "VELURE serum");
        List<FootageRequest> photos = List.of(new FootageRequest("Product photos and videos", "serum.jpg"));

        // without the reference video it is rejected
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.create(new EditJobRequest(7L, 3L, answers, photos, null, null)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        // with it, the spec carries the reference and the AI video rules
        EditJob job = service.create(new EditJobRequest(7L, 3L, answers, photos, null,
                new ReferenceRequest("https://www.instagram.com/reel/abc", null, "the slow camera moves around the product")));
        assertTrue(job.getEditSpec().contains("the slow camera moves around the product"));
        assertTrue(job.getEditSpec().contains("analyse the reference video shot by shot"));
    }

    @Test
    void customTemplateNeedsTheClientsReferenceVideo() {
        Template custom = new Template();
        custom.setCode("CUSTOM-REFERENCE");
        custom.setGenre(Genre.CUSTOM);
        custom.setTargetDurationSeconds(60);
        custom.setQuestions(List.of());
        when(templateService.findById(2L)).thenReturn(custom);
        when(orderClient.getOrder(7L)).thenReturn(order("ACTIVE"));
        EditJobRequest req = new EditJobRequest(7L, 2L, Map.of(), List.of(new FootageRequest(null, "a.mp4")), null, null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.create(req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}
