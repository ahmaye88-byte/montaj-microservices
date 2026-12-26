package com.montaj.montage.specs;

import com.montaj.montage.models.Genre;
import java.util.List;
import org.springframework.stereotype.Component;

/** Rules for an AI-generated product video that follows the style of the client's reference video. */
@Component
public class AiVideoRules implements GenreRules {
    public Genre genre() { return Genre.AI_VIDEO; }
    public List<String> editingRules() {
        return List.of(
            "First analyse the reference video shot by shot: shot length, camera movement, lighting, colour, text and music",
            "Write one generation prompt per shot from that analysis before generating anything",
            "Generate every shot with the client's real product photos as reference, so the product stays exactly the same",
            "Copy the style of the reference, never its content or its brand",
            "Match the reference's pacing and aspect ratio unless the client asked otherwise");
    }
}
