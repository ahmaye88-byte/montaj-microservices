package com.montaj.montage.models;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Unit tests of the EditJob state machine (no Spring, no database). */
class EditJobLifecycleTest {

    private EditJob newJob() {
        return new EditJob(1L, 1L, Map.of(), List.of(new FootageItem("General", "a.mp4")), List.of(), null);
    }

    @Test
    void newJobStartsWithSpecReady() {
        assertEquals(EditJobStatus.SPEC_READY, newJob().getStatus());
    }

    @Test
    void cannotJumpFromSpecReadyToDelivered() {
        EditJob job = newJob();
        assertThrows(IllegalStateException.class,
                () -> job.moveTo(EditJobStatus.DELIVERED, "https://video.mp4", null));
    }

    @Test
    void deliveredNeedsTheVideoLink() {
        EditJob job = newJob();
        job.moveTo(EditJobStatus.IN_EDITING, null, null);
        assertThrows(IllegalStateException.class, () -> job.moveTo(EditJobStatus.DELIVERED, "", null));
    }

    @Test
    void fullLifeCycleWorksAndDeliveredIsLocked() {
        EditJob job = newJob();
        job.moveTo(EditJobStatus.IN_EDITING, null, "agent started");
        job.moveTo(EditJobStatus.DELIVERED, "https://video.mp4", null);
        assertEquals(EditJobStatus.DELIVERED, job.getStatus());
        assertEquals("https://video.mp4", job.getResultUrl());
        assertThrows(IllegalStateException.class, () -> job.moveTo(EditJobStatus.IN_EDITING, null, null));
    }

    @Test
    void editingCanGoBackToSpecReady() {
        EditJob job = newJob();
        job.moveTo(EditJobStatus.IN_EDITING, null, null);
        job.moveTo(EditJobStatus.SPEC_READY, null, "spec corrected");
        assertEquals(EditJobStatus.SPEC_READY, job.getStatus());
    }
}
