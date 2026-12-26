package com.montaj.stage.models;

public enum StageStatus {
    WAITING,        // not started yet
    IN_PROGRESS,    // the provider is working on it
    IN_REVIEW,      // waiting for the client's review
    APPROVED,       // approved by the client (locked)
    SKIPPED         // the client provided this stage's assets himself
}
