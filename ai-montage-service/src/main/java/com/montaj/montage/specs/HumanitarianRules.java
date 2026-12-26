package com.montaj.montage.specs;

import com.montaj.montage.models.Genre;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class HumanitarianRules implements GenreRules {
    public Genre genre() { return Genre.HUMANITARIAN; }
    public List<String> editingRules() {
        return List.of(
            "Open with the strongest appeal or testimony line, not with a logo",
            "Keep beneficiaries' dignity: no close-ups that humiliate, blur children's faces if asked",
            "State the quantity and the donor clearly (caption or speaker)",
            "Show the handover moment completely - never cut before the parcel is received",
            "End with thanks to the donor and the organization's logo");
    }
}
