package com.montaj.montage.specs;

import com.montaj.montage.models.Genre;
import java.util.List;

/**
 * Strategy pattern: every genre has its own editing rules that are added to the edit spec.
 * The SpecBuilder does not know the details of any genre; it asks the right strategy.
 */
public interface GenreRules {
    Genre genre();
    List<String> editingRules();
}
