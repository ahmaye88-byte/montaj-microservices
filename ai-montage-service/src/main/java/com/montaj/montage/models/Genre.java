package com.montaj.montage.models;

/**
 * Video genres that have their own montage templates (same genres as the research paper).
 * CUSTOM = the client brings his own reference video; its style is extracted frame by frame.
 * AI_VIDEO = a product video generated with AI on the style of an analysed reference video.
 */
public enum Genre {
    HUMANITARIAN,
    DOCUMENTARY,
    COMMERCIAL,
    CUSTOM,
    AI_VIDEO
}
