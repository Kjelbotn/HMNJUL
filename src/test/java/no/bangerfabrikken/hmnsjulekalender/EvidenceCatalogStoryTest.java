package no.bangerfabrikken.hmnsjulekalender;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.List;
import net.minecraft.core.BlockPos;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

final class EvidenceCatalogStoryTest {
    private static final Set<String> REQUIRED_STORY_IDS = Set.of(
        "hms_logg",
        "cell_report",
        "vitne_notat",
        "skisse",
        "leveranse",
        "sjopiratskip_manifest",
        "casino_regnskap",
        "clockwork_note",
        "operator_ledger",
        "melding"
    );

    @Test
    void exposesExactlyTheTenRequiredStoryClues() {
        var storyEvidence = EvidenceCatalog.storyEvidence();
        Set<String> actualIds = storyEvidence.stream()
            .map(EvidenceCatalog.Evidence::id)
            .collect(Collectors.toSet());

        assertEquals(10, storyEvidence.size(), "The main story must contain exactly ten clues.");
        assertEquals(REQUIRED_STORY_IDS, actualIds);
        assertFalse(actualIds.contains("julebjelle_1"),
            "Optional seasonal collectibles must not block the main story.");
    }

    @Test
    void onlyTheFinaleCanRevealTheSolution() {
        var evidence = scene(MysteryChatSceneService.SceneKind.EVIDENCE_REACTION, "");
        var question = scene(MysteryChatSceneService.SceneKind.QUESTION, "nerdomega_topic_0");
        var finale = scene(MysteryChatSceneService.SceneKind.FINALE, "");

        assertFalse(evidence.revealsSolutionOnCompletion());
        assertFalse(question.revealsSolutionOnCompletion());
        assertTrue(finale.revealsSolutionOnCompletion());
    }

    @Test
    void questionIsRecordedOnlyAfterItsSceneCompletes() {
        var evidence = scene(MysteryChatSceneService.SceneKind.EVIDENCE_REACTION, "");
        var question = scene(MysteryChatSceneService.SceneKind.QUESTION, "nerdomega_topic_0");
        var finale = scene(MysteryChatSceneService.SceneKind.FINALE, "");

        assertFalse(evidence.recordsInterviewOnCompletion());
        assertTrue(question.recordsInterviewOnCompletion());
        assertFalse(finale.recordsInterviewOnCompletion());
        assertFalse(scene(MysteryChatSceneService.SceneKind.QUESTION, "").recordsInterviewOnCompletion());
    }

    private static MysteryChatSceneService.Scene scene(
        MysteryChatSceneService.SceneKind kind, String interviewId) {
        return new MysteryChatSceneService.Scene(
            List.of("line"), 0, 0, "minecraft:overworld", BlockPos.ZERO, kind, interviewId);
    }

    @Test
    void everyRequiredClueHasPlayerFacingInvestigationGuidance() {
        for (EvidenceCatalog.Evidence evidence : EvidenceCatalog.storyEvidence()) {
            assertFalse(evidence.title().isBlank(), evidence.id() + " has no title");
            assertFalse(evidence.location().isBlank(), evidence.id() + " has no location");
            assertFalse(evidence.recipients().isBlank(), evidence.id() + " has no recipient");
            assertFalse(evidence.description().isBlank(), evidence.id() + " has no description");
            assertFalse(evidence.finding().isBlank(), evidence.id() + " has no finding");
            assertFalse(evidence.limitation().isBlank(), evidence.id() + " has no limitation");
            assertFalse(evidence.crossCheck().isBlank(), evidence.id() + " has no cross-check");
            assertFalse(evidence.nextStep().isBlank(), evidence.id() + " has no next step");
        }
    }

    @Test
    void retiredLegacyCluesAndSeasonalCollectiblesAreRemovedEntirely() {
        assertTrue(EvidenceCatalog.get("vaktliste").isEmpty());
        assertTrue(EvidenceCatalog.get("lab_samples").isEmpty());
        assertTrue(EvidenceCatalog.get("reactor_report").isEmpty());
        assertTrue(EvidenceCatalog.get("classic_token").isEmpty());
        assertTrue(EvidenceCatalog.get("julebjelle_1").isEmpty());
        assertEquals(REQUIRED_STORY_IDS, EvidenceCatalog.all().stream()
            .map(EvidenceCatalog.Evidence::id)
            .collect(Collectors.toSet()));
    }
}
