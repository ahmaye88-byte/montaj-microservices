package com.montaj.montage.specs;

import com.montaj.montage.models.Genre;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DocumentaryRules implements GenreRules {
    public Genre genre() { return Genre.DOCUMENTARY; }
    public List<String> editingRules() {
        return List.of(
            "Build a clear story arc: character, problem, journey, turning point, resolution",
            "Let the interview breathe: no fast cuts inside an emotional sentence",
            "Every claim in the interview is supported by matching b-roll",
            "Use music under the story, never louder than the voice");
    }
}
