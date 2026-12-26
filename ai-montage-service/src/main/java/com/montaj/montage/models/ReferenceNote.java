package com.montaj.montage.models;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * A reference video the client liked, and WHAT exactly he liked in it.
 * Example: url = a distribution film, section = "Quantity", likedAspect = "the way the parcels are counted on screen".
 * Part of the EditJob aggregate (stored with it, no own identity).
 */
@Embeddable
public class ReferenceNote {

    @Column(length = 1000)
    private String url;

    private String section;                 // which part of the template it applies to (optional)

    @Column(length = 1000)
    private String likedAspect;             // what the client liked in this reference

    protected ReferenceNote() { }           // for JPA

    public ReferenceNote(String url, String section, String likedAspect) {
        this.url = url;
        this.section = section;
        this.likedAspect = likedAspect;
    }

    public String getUrl() { return url; }
    public String getSection() { return section; }
    public String getLikedAspect() { return likedAspect; }
}
