package com.montaj.montage.specs;

import com.montaj.montage.models.Genre;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CommercialRules implements GenreRules {
    public Genre genre() { return Genre.COMMERCIAL; }
    public List<String> editingRules() {
        return List.of(
            "Hook in the first 2 seconds (movement, question or bold text)",
            "The product is on screen most of the time",
            "Show the key selling points as short on-screen text",
            "Call to action and logo in the last 3 seconds",
            "Respect the safe zones of the target platform");
    }
}
