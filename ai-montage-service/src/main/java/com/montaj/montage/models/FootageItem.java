package com.montaj.montage.models;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * One uploaded file or link, with the folder (group) it belongs to,
 * e.g. group = "Appeals / testimonies", ref = "https://drive.google.com/…/appeal_01.mp4".
 */
@Embeddable
public class FootageItem {

    @Column(name = "footage_group")
    private String group;

    @Column(length = 1000)
    private String ref;

    protected FootageItem() { }

    public FootageItem(String group, String ref) {
        this.group = group;
        this.ref = ref;
    }

    public String getGroup() { return group; }
    public String getRef() { return ref; }
}
