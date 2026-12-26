package com.montaj.montage.models;

/**
 * Life cycle of an AI edit job (a small state machine):
 *   SPEC_READY  -> IN_EDITING -> DELIVERED
 *   IN_EDITING  -> SPEC_READY   (the spec had to be corrected)
 */
public enum EditJobStatus {
    SPEC_READY,     // the edit spec was generated from the template + the client's answers
    IN_EDITING,     // the AI executor (Claude agent) is producing the video
    DELIVERED;      // the edited video is ready and its link is saved

    public boolean canMoveTo(EditJobStatus next) {
        return switch (this) {
            case SPEC_READY -> next == IN_EDITING;
            case IN_EDITING -> next == DELIVERED || next == SPEC_READY;
            case DELIVERED  -> false;          // a delivered job is locked
        };
    }
}
