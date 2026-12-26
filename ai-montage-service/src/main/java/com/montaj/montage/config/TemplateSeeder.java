package com.montaj.montage.config;

import com.montaj.montage.models.Genre;
import com.montaj.montage.models.Template;
import com.montaj.montage.repositories.TemplateRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Keeps the built-in templates in the database (inserted, or updated by their code on every start).
 * Each one was extracted from reference videos the provider liked (style.md and the reference analyses).
 *
 * Rule used for the questions: the client is asked only what he knows (donor, quantity, place, brand…).
 * Work he cannot do (transcribing appeals, choosing the strongest lines) is a preparation task of the AI agent.
 */
@Component
public class TemplateSeeder implements CommandLineRunner {

    private final TemplateRepository repository;
    private final JdbcTemplate jdbc;

    public TemplateSeeder(TemplateRepository repository, JdbcTemplate jdbc) {
        this.repository = repository;
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        // A database created by an older version has a CHECK constraint that lists the old genres only.
        // ddl-auto=update does not change it, so it is dropped here (the enum in the code is the rule now).
        jdbc.execute("ALTER TABLE templates DROP CONSTRAINT IF EXISTS templates_genre_check");

        // 1) style.md template A (box title + big word) + template C opening + measured rhythm/colour
        upsert("HUMANITARIAN-DISTRIBUTION", "Aid Distribution Film", "فيلم توزيع إغاثي", Genre.HUMANITARIAN,
            "Horizontal distribution film in the provider's own style (references: POMOZI vegetables, POMOZI clothing, Sanabel clothing).",
            140, "16:9",
            List.of("Opening (2-3s): triple-split frame of the same person (feet, face, full body), then full frame",
                    "Testimony: the film opens on a beneficiary's voice, music under it",
                    "Suffering + titles: box word + big word over the empty space beside the person",
                    "Quantity and preparation of the aid",
                    "Distribution peak: fastest part, 0.3-0.6s shots, complete handovers",
                    "Joy and reactions: calmer, 2-3s shots",
                    "Thanks to the donor + logo"),
            "Average shot 1.9-2.1s; first quarter slow (3-6s shots), middle fastest (0.3-0.6s at the peak), last quarter calm (2-3s); total 1:55-2:45",
            "Template A: solid sharp-edged box in the organization colour, white bold geometric Arabic 95-110px; big word 200-260px (silver gradient or white outline with long kashida); bloom entry 0.4-0.5s, hold 2.5-3.5s, fade+blur exit; logo small white top-left",
            "Continuous nasheed or music with no gaps longer than 0.4s; opens under a testimony; whoosh on every title bloom; -14 LUFS",
            "Heavy vignette (about -1.3 EV in the corners), steel-blue shadows, low saturation in suffering shots, more natural in distribution",
            List.of("Who is the donor or organization to thank (name and logo colour)?",
                    "What was distributed and how many items?",
                    "Where and when did the distribution happen?"),
            List.of("Appeals / testimonies", "Organization speech", "Quantity and preparation", "Distribution", "General shots (camp, people)", "Logo"),
            List.of("Transcribe every file in 'Appeals / testimonies' and 'Organization speech' (Whisper turbo, Arabic)",
                    "Choose the strongest appeal line to open the film and the best speech lines for the spine",
                    "Write the two-part titles (box word / big word) from the testimonies",
                    "Sort the shots into the template sections; keep only complete handover moments"),
            List.of("Film opens with a testimony and the triple-split opening",
                    "Titles follow template A exactly (box, big word, bloom timing)",
                    "Shot length follows the four-quarter rhythm",
                    "Every handover shot is shown until the item is received",
                    "Organization logo top-left, thanks + donor at the end"));

        // 2) Al Jazeera 'Mohawalat Fahm' cold-open reference (Ref C)
        upsert("DOCUMENTARY-COLD-OPEN", "Documentary Cold Open", "افتتاحية وثائقية قوية", Genre.DOCUMENTARY,
            "Speech-driven documentary opening: a strong line, then rushes, speakers carrying one argument (reference: Al Jazeera 'Mohawalat Fahm' intro).",
            50, "16:9",
            List.of("Punch line on a close-up (0-2s) with a full music hit",
                    "White flash into archive or rush footage (about 1s)",
                    "Speakers alternate, each one finishes the other's thought",
                    "B-roll bursts while the speech continues as voice-over",
                    "Escalation: speech ducked, ambience up, then a riser back to the speaker",
                    "Calm wide hold (breathing room)",
                    "Last punch line, light-leak streak reveals the title, drone then silence"),
            "Cut only at sentence ends; 0.3-0.5s near-silence before each punch line; b-roll 0.5-1s per shot in bursts",
            "Only key words appear, word by word, big white bold Arabic beside the speaker, about 1s each; 1-frame invert glitch on one key word",
            "Loud opening hit, speech about -10 dB, risers into every return, final drone then silence; SFX hit on every flash",
            "Dark red/maroon grade, lifted blacks, warm skin, B&W or desaturated b-roll with heavy vignette; red brand colour for every flash",
            List.of("What is the one message the viewer must remember?",
                    "What is the title that appears at the end?"),
            List.of("Interviews / speeches", "Rushes and archive", "Logo"),
            List.of("Transcribe all interviews (Whisper turbo) and mark sentence boundaries",
                    "Choose the strongest opening sentence and the closing punch line",
                    "Build one continuous argument across the speakers",
                    "Pick the key words that appear as text"),
            List.of("First 2 seconds carry a complete strong sentence",
                    "No cut inside a sentence",
                    "Speaker-to-speaker transitions use the red defocus (5-6 frames)",
                    "Title reveal happens on the last punch line"));

        // 3) Event reels (Imprint 'Play to Learn' + Diriyah seminar)
        upsert("COMMERCIAL-EVENT-REEL", "Event / Promo Reel", "ريل فعالية وترويج", Genre.COMMERCIAL,
            "Energetic promotional reel with speed ramps, motivated transitions and AI-generated bridges (references: Imprint 'Play to Learn' reel, Diriyah seminar reel).",
            50, "9:16",
            List.of("Hook: fast burst of the best moments",
                    "Location / brand reveal with a light-streak logo draw",
                    "Main moments on the beat with speed ramps (fast-slow-fast)",
                    "AI-generated bridge shots connecting places without a cut",
                    "Burst of 2-3 frame shots, then one long held wide shot",
                    "Ending: white wash, logo line animation, sponsors"),
            "Cuts on the beat (about every 18 frames at 24fps); speed ramp peak on the cut; bursts of 4-6 frames for energy",
            "Minimal text: brand and event name only, clean sans-serif, inside the safe zone",
            "One music bed with a clear beat; a whoosh or riser on every transition",
            "Teal-orange slightly faded by day, warm-gold at night; light leaks motivated by light sources",
            List.of("What is the brand or event name?",
                    "Which platform: Instagram, TikTok or Snapchat?",
                    "Which moments must not be missed?"),
            List.of("Event footage", "Logo and sponsor logos"),
            List.of("Find the beat grid of the chosen music and cut on it",
                    "Generate AI bridge shots between locations (Kling / Veo)"),
            List.of("Hook in the first 2 seconds",
                    "Every transition is motivated by motion or light (no stock dissolves)",
                    "Cuts land on the beat",
                    "Logo and sponsors appear in the ending",
                    "Text stays inside the platform safe zone"));

        // 4) UGC product ad (reference: VELURE serum UGC, 9:16, 23s)
        upsert("COMMERCIAL-UGC-AD", "UGC Product Ad", "إعلان منتج UGC", Genre.COMMERCIAL,
            "Creator-style product ad: a person talks to the camera holding the product (reference: VELURE serum UGC, 23s).",
            23, "9:16",
            List.of("Hook (0-5s): direct to camera, holding the product, bold claim (e.g. 'I stopped buying three products because of this one')",
                    "Problem (5-9s): relatable pain in a different setting",
                    "Product reveal (9-11s): close-up / macro of the product",
                    "How to use (11-15s): simple dose or step on camera",
                    "Result (15-19s): proof, 'no filter'",
                    "CTA (19-23s): product toward the camera, link in bio"),
            "One shot per section (3-5s); slight handheld feel; cut on the end of each spoken line",
            "Word-by-word white bold captions in the middle-lower third + one big glowing keyword per section at the top (e.g. STOP, DULL, 2 DROPS, GLOW, LINK IN BIO)",
            "First-person creator voice-over (natural, conversational), soft trending music low under the voice",
            "Bright natural daylight, warm beige interiors, clean skin tones",
            List.of("What is the product name?",
                    "What problem does it solve for the customer?",
                    "How is it used (dose or steps)?",
                    "What result can we honestly promise?",
                    "Which platform and what is the call to action?",
                    "Who should talk: a woman or a man, and which language or dialect?"),
            List.of("Product photos and videos", "Logo", "Creator footage (optional)"),
            List.of("Write the 5-line UGC script from the answers (hook, problem, solution, result, CTA)",
                    "If there is no creator footage: generate the creator shots with the product reference (Kling / Veo / Nano Banana)",
                    "Generate the voice-over (ElevenLabs) and time the word-by-word captions"),
            List.of("Hook claim is spoken in the first 2 seconds with the product visible",
                    "Each section has one big keyword at the top",
                    "The product label is readable in the reveal and the CTA",
                    "Captions are synced word by word",
                    "Total duration 25 seconds or less"));

        // 4b) AI product video built from the client's reference video
        upsert("AI-PRODUCT-FROM-REFERENCE", "AI Product Video from a Reference", "فيديو منتج بالذكاء الاصطناعي من فيديو مرجعي", Genre.AI_VIDEO,
            "The client sends a video he likes; it is analysed shot by shot and a new video of his product is generated with AI in the same style.",
            30, "same as the reference",
            List.of("Extracted from the client's reference video by shot-by-shot analysis"),
            "Same as the reference video",
            "Same as the reference video",
            "Same as the reference video",
            "Same as the reference video",
            List.of("What is the product name?",
                    "What is the one message the viewer must remember?",
                    "Which platform and what is the call to action?"),
            List.of("Product photos and videos", "Logo"),
            List.of("Analyse the reference video shot by shot (camera, light, pacing, text, music)",
                    "Write one AI generation prompt per shot from the analysis",
                    "Generate the shots with the product photos as reference (Kling / Veo / Nano Banana)"),
            List.of("The shots follow the reference's structure and pacing",
                    "The product looks exactly like the client's photos in every shot",
                    "The message and the call to action are clear",
                    "Duration and aspect ratio match the reference"));

        // 5) style.md template B (poetic text word by word, vertical reel)
        upsert("HUMANITARIAN-VERSE-REEL", "Verse Word-by-Word Reel", "ريل الكلام الشعري كلمة كلمة", Genre.HUMANITARIAN,
            "Vertical emotional reel: a recited verse shown word by word over symbolic shots (style.md template B).",
            40, "9:16",
            List.of("One long symbolic shot per verse line (5-10s)",
                    "Words appear one by one on the rhythm of the recitation",
                    "Warm red/orange flash or glitch between shots",
                    "Final line + organization logo"),
            "One shot per verse line, 5-10s; word timing follows the voice",
            "Broad Naskh/Thuluth white text with diacritics, 110-140px, lower third (55-68% height); one key word per line on a red box #B3121F",
            "The recitation itself is the soundtrack, soft pad under it",
            "Heavy black shadows, black gradient from the bottom (0-80%) so the text reads",
            List.of("Which organization logo closes the reel?"),
            List.of("Recitation audio", "Symbolic shots", "Logo"),
            List.of("Transcribe the recitation with word timestamps (Whisper turbo)",
                    "Choose the key word of each line for the red box"),
            List.of("Each word appears exactly on its spoken moment",
                    "One red-box key word per line",
                    "Text is readable on every shot (gradient present)",
                    "Duration 40 seconds or less"));

        // 6) The client brings his own reference video
        upsert("CUSTOM-REFERENCE", "My Own Reference Video", "عندي فيديو مرجعي خاص", Genre.CUSTOM,
            "The client sends a video he likes; the AI agent analyses it frame by frame and edits his footage in the same style.",
            60, "same as the reference",
            List.of("Extracted from the client's reference video by frame-by-frame analysis"),
            "Same as the reference video",
            "Same as the reference video",
            "Same as the reference video",
            "Same as the reference video",
            List.of("What is the video about, in one sentence?"),
            List.of("Footage", "Appeals / interviews (if any)", "Logo"),
            List.of("Analyse the primary reference frame by frame and write its structure (shots, timing, text, transitions, music)",
                    "Transcribe any speech files (Whisper turbo) and choose the lines",
                    "Map the client's footage onto the extracted structure"),
            List.of("The structure matches the reference section by section",
                    "Only the client's own footage, logo and text are used",
                    "Duration and aspect ratio match the reference"));
    }

    private void upsert(String code, String name, String nameAr, Genre genre, String description,
                        int duration, String aspect, List<String> sections, String pacing,
                        String captions, String music, String color, List<String> questions,
                        List<String> footageGroups, List<String> preparationTasks, List<String> criteria) {
        Template t = repository.findByCode(code).orElseGet(Template::new);
        t.setCode(code); t.setName(name); t.setNameAr(nameAr); t.setGenre(genre);
        t.setDescription(description); t.setTargetDurationSeconds(duration); t.setAspectRatio(aspect);
        t.setSections(sections); t.setPacing(pacing); t.setCaptionStyle(captions);
        t.setMusicStyle(music); t.setColorLook(color);
        t.setQuestions(questions); t.setFootageGroups(footageGroups);
        t.setPreparationTasks(preparationTasks); t.setEvaluationCriteria(criteria);
        repository.save(t);
    }
}
