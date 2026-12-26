package com.montaj.montage.specs;

import com.montaj.montage.models.Genre;
import java.util.List;
import org.springframework.stereotype.Component;

/** Rules for a montage that follows the client's own reference video instead of a ready template. */
@Component
public class CustomReferenceRules implements GenreRules {
    public Genre genre() { return Genre.CUSTOM; }
    public List<String> editingRules() {
        return List.of(
            "First analyse the primary reference frame by frame: shot order and length, text style and timing, transitions, music cuts, colour",
            "Write the extracted structure into the spec before editing and follow it section by section",
            "Copy the style, never the content: use only the client's own footage, logo and text",
            "Match the reference's duration and aspect ratio unless the client asked otherwise");
    }
}
