package no.bangerfabrikken.hmnsjulekalender;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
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
        assertFalse(MysteryChatSceneService.SceneKind.EVIDENCE_REACTION.revealsSolutionOnCompletion());
        assertFalse(MysteryChatSceneService.SceneKind.QUESTION.revealsSolutionOnCompletion());
        assertTrue(MysteryChatSceneService.SceneKind.FINALE.revealsSolutionOnCompletion());
    }

    @Test
    void onlyCompletedQuestionScenesAreEligibleToRecordAnInterview() {
        assertFalse(MysteryChatSceneService.SceneKind.EVIDENCE_REACTION
            .recordsInterviewOnCompletion("nerdomega_topic_0"));
        assertTrue(MysteryChatSceneService.SceneKind.QUESTION
            .recordsInterviewOnCompletion("nerdomega_topic_0"));
        assertFalse(MysteryChatSceneService.SceneKind.QUESTION
            .recordsInterviewOnCompletion(""));
        assertFalse(MysteryChatSceneService.SceneKind.QUESTION
            .recordsInterviewOnCompletion(null));
        assertFalse(MysteryChatSceneService.SceneKind.FINALE
            .recordsInterviewOnCompletion("nerdomega_topic_0"));
    }

    @Test
    void objectiveHudTextStaysShortAndSingleLine() {
        String longObjective = "Finn den svært lange og detaljerte forklaringen i arkivrommet bak politistasjonen";
        String fitted = ObjectiveHudService.fit(longObjective);

        assertTrue(fitted.length() <= 56);
        assertFalse(fitted.contains("\\n"));
        assertEquals("", ObjectiveHudService.fit(null));
        assertEquals("", ObjectiveHudService.fit("   "));
    }

    @Test
    void objectiveHudTextRemainsShortAndSingleLine() {
        String fitted = ObjectiveHudService.fit("Finn vedlikeholdsloggen · HMS HQ, 4. etg.");
        assertTrue(fitted.length() <= 56);
        assertFalse(fitted.contains("\\n"));
        assertEquals("", ObjectiveHudService.fit(null));
        assertEquals("", ObjectiveHudService.fit("   "));
    }

    @Test
    void everyRequiredDocumentHasOneCanonicalNpcRecipient() {
        assertEquals("nerdomega", EvidenceCatalog.recipientNpcId("hms_logg").orElseThrow());
        assertEquals("proximozz", EvidenceCatalog.recipientNpcId("cell_report").orElseThrow());
        assertEquals("lfpsas", EvidenceCatalog.recipientNpcId("vitne_notat").orElseThrow());
        assertEquals("xapham", EvidenceCatalog.recipientNpcId("skisse").orElseThrow());
        assertEquals("xapham", EvidenceCatalog.recipientNpcId("leveranse").orElseThrow());
        assertEquals("proximozz", EvidenceCatalog.recipientNpcId("sjopiratskip_manifest").orElseThrow());
        assertEquals("nerdomega", EvidenceCatalog.recipientNpcId("casino_regnskap").orElseThrow());
        assertEquals("nerdomega", EvidenceCatalog.recipientNpcId("clockwork_note").orElseThrow());
        assertEquals("hms", EvidenceCatalog.recipientNpcId("operator_ledger").orElseThrow());
        assertEquals("hms", EvidenceCatalog.recipientNpcId("melding").orElseThrow());
        assertTrue(EvidenceCatalog.recipientNpcId("unknown").isEmpty());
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
