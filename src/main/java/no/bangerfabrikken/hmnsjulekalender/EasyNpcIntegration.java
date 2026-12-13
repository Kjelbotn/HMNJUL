package no.bangerfabrikken.hmnsjulekalender;

import de.markusbordihn.easynpc.api.action.ActionRegistry;
import de.markusbordihn.easynpc.api.condition.ConditionRegistry;
import de.markusbordihn.easynpc.api.event.EasyNPCEventRegistry;
import de.markusbordihn.easynpc.api.event.EntityLifecycleListener;
import de.markusbordihn.easynpc.api.handler.EasyNPCAttributeHandler;
import de.markusbordihn.easynpc.data.attribute.CombatAttributeType;
import de.markusbordihn.easynpc.data.attribute.InteractionAttributeType;
import de.markusbordihn.easynpc.data.condition.ConditionDataEntry;
import de.markusbordihn.easynpc.data.display.DisplayAttributeEntry;
import de.markusbordihn.easynpc.data.display.DisplayAttributeType;
import de.markusbordihn.easynpc.data.action.ActionDataEntry;
import de.markusbordihn.easynpc.data.action.ActionDataSet;
import de.markusbordihn.easynpc.data.action.ActionDataType;
import de.markusbordihn.easynpc.data.dialog.DialogButtonEntry;
import de.markusbordihn.easynpc.data.dialog.DialogButtonType;
import de.markusbordihn.easynpc.data.dialog.DialogButtonConditionMode;
import de.markusbordihn.easynpc.data.dialog.DialogOptionsData;
import de.markusbordihn.easynpc.data.dialog.DialogDataEntry;
import de.markusbordihn.easynpc.data.dialog.DialogDataSet;
import de.markusbordihn.easynpc.data.npc.NPCRemovalReason;
import de.markusbordihn.easynpc.data.visibility.VisibilityConditionSet;
import de.markusbordihn.easynpc.entity.easynpc.EasyNPC;
import de.markusbordihn.easynpc.entity.easynpc.data.DialogDataCapable;
import de.markusbordihn.easynpc.entity.easynpc.data.DisplayAttributeDataCapable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Connects the mystery's player sessions to Easy NPC's own visibility and dialog systems.
 *
 * <p>NPCs are explicitly opted in by an administrator using /jul admin npc bind. Other Easy NPC
 * characters on the server are never modified.
 */
public final class EasyNpcIntegration {
    public static final String NPC_TAG = "hmns_julekalender_npc";
    private static final ResourceLocation JUL_ACTIVE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "jul_active");
    private static final ResourceLocation EVIDENCE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "has_evidence");
    private static final ResourceLocation INTERVIEW_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "has_interview");
    private static final ResourceLocation CHAPTER_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "chapter_unlocked");
    private static final ResourceLocation PRESENTABLE_EVIDENCE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_can_be_presented");
    private static final ResourceLocation PRESENTED_EVIDENCE_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_already_presented");
    private static final ResourceLocation COORDINATE_HINT_CONDITION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "evidence_coordinates_available");
    private static final ResourceLocation RECORD_INTERVIEW_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "record_interview");
    private static final ResourceLocation RECORD_EVIDENCE_DELIVERY_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "record_evidence_delivery");
    private static final ResourceLocation SEND_CLUE_COORDINATES_ACTION =
        ResourceLocation.fromNamespaceAndPath(HMNsJulekalender.MOD_ID, "send_clue_coordinates");

    private EasyNpcIntegration() {}

    public static void register() {
        ConditionRegistry.register(JUL_ACTIVE_CONDITION,
            (condition, player, npcContext) -> JulModeService.isActive(player));
        ConditionRegistry.register(EVIDENCE_CONDITION, (condition, player, npcContext) ->
            player != null && condition.hasCustomData()
                && MysterySavedData.get(player.serverLevel()).hasEvidence(player, condition.customData()));
        ConditionRegistry.register(INTERVIEW_CONDITION, (condition, player, npcContext) ->
            player != null && condition.hasCustomData()
                && MysterySavedData.get(player.serverLevel()).hasInterview(player, condition.customData()));
        ConditionRegistry.register(CHAPTER_CONDITION, (condition, player, npcContext) ->
            player != null && condition.hasCustomData()
                && isNpcUnlocked(player, condition.customData()));
        ConditionRegistry.register(PRESENTABLE_EVIDENCE_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData()) return false;
            String[] pair = condition.customData().split(":", 2);
            if (pair.length != 2) return false;
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            return data.hasEvidence(player, pair[1])
                && !data.hasEvidenceDelivery(player, pair[0], pair[1]);
        });
        ConditionRegistry.register(PRESENTED_EVIDENCE_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData()) return false;
            String[] pair = condition.customData().split(":", 2);
            return pair.length == 2
                && MysterySavedData.get(player.serverLevel()).hasEvidenceDelivery(player, pair[0], pair[1]);
        });
        ConditionRegistry.register(COORDINATE_HINT_CONDITION, (condition, player, npcContext) -> {
            if (player == null || !condition.hasCustomData() || !JulModeService.isActive(player)) return false;
            String evidenceId = condition.customData();
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            return !data.hasEvidence(player, evidenceId)
                && data.evidencePlacement(evidenceId) != null
                && VirtualEvidenceService.isAvailableFor(player, evidenceId);
        });
        ActionRegistry.register(SEND_CLUE_COORDINATES_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player == null || arguments.isEmpty() || !JulModeService.isActive(player)) return;
            String evidenceId = arguments.get(0);
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            MysterySavedData.EvidencePlacement placement = data.evidencePlacement(evidenceId);
            if (data.hasEvidence(player, evidenceId)
                || placement == null
                || !VirtualEvidenceService.isAvailableFor(player, evidenceId)) {
                player.displayClientMessage(Component.literal(
                    "§7Det sporet er ikke tilgjengelig for deg akkurat nå."), false);
                return;
            }

            net.minecraft.core.BlockPos coordinates = placement.isBuried()
                ? placement.anchor() : placement.displayPosition();
            String title = EvidenceCatalog.get(evidenceId)
                .map(EvidenceCatalog.Evidence::title).orElse("sporet");
            String location = EvidenceCatalog.get(evidenceId)
                .map(EvidenceCatalog.Evidence::location).orElse("området");
            String searchNote = placement.isBuried()
                ? "§7Dette er søkesenteret. Hold spaden og undersøk tre ulike blokker i et område på omtrent 7×7 blokker rundt punktet."
                : "§7Se etter den virtuelle bokmarkøren ved koordinatene.";
            player.displayClientMessage(Component.literal(
                "§6§lKOORDINATER §8» §f" + title + " – " + location + "\n"
                    + "§eX: " + coordinates.getX() + "  Y: " + coordinates.getY()
                    + "  Z: " + coordinates.getZ() + "\n"
                    + "§7Dimensjon: " + placement.dimension() + "\n"
                    + searchNote), false);
        });
        ActionRegistry.register(RECORD_EVIDENCE_DELIVERY_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player == null || arguments.size() < 3) return;
            String npcId = arguments.get(0);
            String evidenceId = arguments.get(1);
            String interviewId = arguments.get(2);
            MysterySavedData data = MysterySavedData.get(player.serverLevel());
            if (!data.hasEvidence(player, evidenceId)) return;
            int previousChapter = chapterFor(player);
            boolean firstPresentation = data.recordEvidenceDelivery(player, npcId, evidenceId);
            data.recordInterview(player, interviewId);
            if (firstPresentation) {
                player.displayClientMessage(Component.literal(
                    "§aBeviset er lagt fram for §f" + npcDisplayName(npcId)
                        + "§a. Reaksjonen er lagret i etterforskningsmappen."),
                    false);
            }
            notifyChapterAdvance(player, previousChapter);
            VirtualEvidenceService.sync(player, true);
            if (firstPresentation) {
                notifyNextObjective(player);
            }
        });
        ActionRegistry.register(RECORD_INTERVIEW_ACTION, (entry, easyNPC, player, arguments) -> {
            if (player != null && !arguments.isEmpty()) {
                int previousChapter = chapterFor(player);
                MysterySavedData.get(player.serverLevel()).recordInterview(player, arguments.get(0));
                notifyChapterAdvance(player, previousChapter);
                VirtualEvidenceService.sync(player, true);
            }
        });

        EasyNPCEventRegistry.registerEntityLifecycleListener(new EntityLifecycleListener() {
            @Override
            public void onNPCSpawned(EasyNPC<?> easyNPC) {
                if (easyNPC.getEntity().getTags().contains(NPC_TAG)) {
                    configure(easyNPC);
                }
            }

            @Override
            public void onNPCRemoved(EasyNPC<?> easyNPC, NPCRemovalReason removalReason) {
                // The tag and visibility condition are saved with the NPC and restored on reload.
            }
        });
    }

    public static int bind(CommandSourceStack source, Collection<? extends Entity> targets) {
        if (!(source.getEntity() instanceof ServerPlayer)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }

        int bound = 0;
        int skipped = 0;
        for (Entity entity : targets) {
            if (entity instanceof EasyNPC<?> easyNPC) {
                easyNPC.getEntity().addTag(NPC_TAG);
                configure(easyNPC);
                bound++;
            } else {
                skipped++;
            }
        }

        final int configured = bound;
        final int ignored = skipped;
        if (configured > 0) {
            source.sendSuccess(() -> Component.literal(
                "§aKoblet " + configured + " Easy NPC-karakter(er) til Julemysteriet. "
                    + "De er nå skjult for spillere uten aktiv /jul-modus, og har fått en startdialog dersom de manglet dialog."), false);
        }
        if (ignored > 0 || configured == 0) {
            source.sendFailure(Component.literal(
                "§e" + ignored + " valgt(e) entitet(er) ble hoppet over. Velg Easy NPC-figurer, ikke vanlige mobs."));
        }
        return configured;
    }

    private static void configure(EasyNPC<?> easyNPC) {
        // These characters must never damage, attack, or physically shove normal players.
        EasyNPCAttributeHandler.setCombatAttribute(
            easyNPC, CombatAttributeType.IS_INVULNERABLE, true);
        EasyNPCAttributeHandler.setCombatAttribute(
            easyNPC, CombatAttributeType.IS_ATTACKABLE_BY_PLAYERS, false);
        EasyNPCAttributeHandler.setCombatAttribute(
            easyNPC, CombatAttributeType.IS_ATTACKABLE_BY_MONSTERS, false);
        EasyNPCAttributeHandler.setCombatAttribute(
            easyNPC, CombatAttributeType.IS_ATTACKABLE_BY_FACTIONS, false);
        EasyNPCAttributeHandler.setInteractionAttribute(
            easyNPC, InteractionAttributeType.IS_PUSHABLE, false);
        EasyNPCAttributeHandler.setInteractionAttribute(
            easyNPC, InteractionAttributeType.PUSH_ENTITIES, false);
        EasyNPCAttributeHandler.setInteractionAttribute(
            easyNPC, InteractionAttributeType.CAN_BE_HIT_BY_PROJECTILE, false);

        DisplayAttributeDataCapable<?> displayData = easyNPC.getEasyNPCDisplayAttributeData();
        if (displayData != null) {
            displayData.setDisplayAttributeData(
                displayData.getDisplayAttributeData().withAttribute(
                    DisplayAttributeType.INTERACTION_WHEN_INVISIBLE,
                    new DisplayAttributeEntry(false)));

            VisibilityConditionSet current = displayData.getVisibilityConditionSet();
            List<ConditionDataEntry> conditions = new ArrayList<>(current.conditions());
            boolean alreadyAdded = conditions.stream()
                .anyMatch(entry -> JUL_ACTIVE_CONDITION.equals(entry.customConditionId()));
            if (!alreadyAdded) {
                conditions.add(new ConditionDataEntry(JUL_ACTIVE_CONDITION));
            }
            String npcKey = npcKey(easyNPC.getEntity().getName().getString());
            if (npcKey != null && conditions.stream().noneMatch(entry ->
                CHAPTER_CONDITION.equals(entry.customConditionId())
                    && entry.hasCustomData() && npcKey.equals(entry.customData()))) {
                conditions.add(new ConditionDataEntry(CHAPTER_CONDITION).withCustomData(npcKey));
            }
            displayData.setVisibilityConditionSet(new VisibilityConditionSet(conditions));
        }

        ensureOpeningDialog(easyNPC);
    }

    /** Returns the highest chapter currently unlocked by this player's own evidence and interviews. */
    public static int chapterFor(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return 0;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!data.hasInterview(player, "proximozz_topic_2")
            || !data.hasEvidence(player, "vaktliste")
            || !data.hasEvidenceDelivery(player, "proximozz", "vaktliste")
            || !data.hasEvidence(player, "hms_logg")
            || !data.hasEvidenceConnection(player, "vaktliste", "hms_logg")) return 1;
        if (!data.hasEvidenceDelivery(player, "nerdomega", "hms_logg")
            || !data.hasEvidence(player, "analyse")
            || !data.hasEvidenceDelivery(player, "nerdomega", "analyse")
            || !data.hasEvidence(player, "vitne_notat")
            || !data.hasEvidenceConnection(player, "hms_logg", "vitne_notat")) return 2;
        if (!data.hasEvidenceDelivery(player, "lfpsas", "vitne_notat")
            || !data.hasEvidence(player, "inventar")
            || !data.hasEvidenceDelivery(player, "lfpsas", "inventar")
            || !data.hasEvidence(player, "skisse")
            || !data.hasEvidenceConnection(player, "inventar", "skisse")) return 3;
        if (!data.hasEvidenceDelivery(player, "xapham", "skisse")
            || !data.hasEvidence(player, "leveranse")
            || !data.hasEvidenceConnection(player, "skisse", "leveranse")
            || !data.hasEvidenceDelivery(player, "xapham", "leveranse")
            || !data.hasEvidence(player, "melding")
            || !data.hasEvidenceConnection(player, "hms_logg", "melding")) return 4;
        return 5;
    }

    /**
     * The accusation is unlocked only when the player has collected every clue and
     * presented the required documents to the people who can interpret them.
     */
    public static boolean isInvestigationComplete(ServerPlayer player) {
        if (player == null) return false;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        return data.hasInterview(player, "proximozz_topic_2")
            && data.hasEvidence(player, "vaktliste")
            && data.hasEvidenceDelivery(player, "proximozz", "vaktliste")
            && data.hasEvidence(player, "hms_logg")
            && data.hasEvidenceDelivery(player, "nerdomega", "hms_logg")
            && data.hasEvidence(player, "analyse")
            && data.hasEvidenceDelivery(player, "nerdomega", "analyse")
            && data.hasEvidence(player, "vitne_notat")
            && data.hasEvidenceDelivery(player, "lfpsas", "vitne_notat")
            && data.hasEvidence(player, "inventar")
            && data.hasEvidenceDelivery(player, "lfpsas", "inventar")
            && data.hasEvidence(player, "skisse")
            && data.hasEvidenceDelivery(player, "xapham", "skisse")
            && data.hasEvidence(player, "leveranse")
            && data.hasEvidenceDelivery(player, "xapham", "leveranse")
            && data.hasEvidence(player, "melding")
            && data.hasEvidenceDelivery(player, "hms", "melding")
            && data.hasEvidenceDelivery(player, "hms", "hms_logg")
            && data.hasEvidenceConnection(player, "vaktliste", "hms_logg")
            && data.hasEvidenceConnection(player, "hms_logg", "vitne_notat")
            && data.hasEvidenceConnection(player, "inventar", "skisse")
            && data.hasEvidenceConnection(player, "skisse", "leveranse")
            && data.hasEvidenceConnection(player, "hms_logg", "melding");
    }

    /**
     * Gives placement-aware instructions without revealing coordinates. The administrator
     * chooses the anchor; players receive only the story location and the search mechanic.
     */
    private static String clueSearchObjective(ServerPlayer player, String evidenceId, String surfaceObjective) {
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        MysterySavedData.EvidencePlacement placement = data.evidencePlacement(evidenceId);
        if (placement == null || !placement.isBuried()) return surfaceObjective;

        String location = EvidenceCatalog.get(evidenceId)
            .map(EvidenceCatalog.Evidence::location)
            .orElse("området");
        int searched = data.buriedSearchCount(player, evidenceId);
        return surfaceObjective + " §6Beviset er gjemt under bakken ved " + location
            + ". Hold en spade og høyreklikk på toppen av tre forskjellige jord-, sand-, grus- eller snøblokker "
            + "innen omtrent 7×7 blokker. Du skal undersøke bakken – ikke ødelegge terrenget. "
            + "§eSøkefremdrift: " + searched + "/" + VirtualEvidenceService.BURIED_SEARCH_BLOCKS_REQUIRED + " blokker.";
    }

    /** A single concrete next step for the player's own investigation. */
    public static String objectiveFor(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) {
            return "Start etterforskningen med /jul, og oppsøk Proxmiozz på politistasjonen.";
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!data.hasInterview(player, "proximozz_topic_2")) {
            return "Oppsøk Proxmiozz på politistasjonen og spør hvordan etterforskningen bør starte.";
        }
        if (!data.hasEvidence(player, "vaktliste")) {
            return clueSearchObjective(player, "vaktliste", "Let etter vaktlisten på politistasjonen. Den skal ligge i eller ved vaktkontoret.");
        }
        if (!data.hasEvidenceDelivery(player, "proximozz", "vaktliste")) {
            return "Gå tilbake til Proxmiozz og legg fram vaktlisten.";
        }
        if (!data.hasEvidence(player, "hms_logg")) {
            return clueSearchObjective(player, "hms_logg", "Undersøk HMS HQ og finn vedlikeholdsloggen.");
        }
        if (!data.hasEvidenceConnection(player, "vaktliste", "hms_logg")) {
            return "Sammenlign vaktlisten med vedlikeholdsloggen. Bruk /jul koble vaktliste hms_logg.";
        }
        if (!data.hasEvidenceDelivery(player, "nerdomega", "hms_logg")) {
            return "Oppsøk NerdOmega utenfor fjøset og legg fram vedlikeholdsloggen.";
        }
        if (!data.hasEvidence(player, "analyse")) {
            return clueSearchObjective(player, "analyse", "Let etter NerdOmegas uferdige analyse på arbeidsbordet i låven.");
        }
        if (!data.hasEvidenceDelivery(player, "nerdomega", "analyse")) {
            return "Legg den uferdige analysen fram for NerdOmega.";
        }
        if (!data.hasEvidence(player, "vitne_notat")) {
            return clueSearchObjective(player, "vitne_notat", "Søk etter det håndskrevne vitnenotatet mellom LFPSAS sitt hus og NerdOmegas bygg.");
        }
        if (!data.hasEvidenceConnection(player, "hms_logg", "vitne_notat")) {
            return "Sammenlign vitnenotatet med vedlikeholdsloggen. Bruk /jul koble hms_logg vitne_notat.";
        }
        if (!data.hasEvidenceDelivery(player, "lfpsas", "vitne_notat")) {
            return "Oppsøk LFPSAS utenfor huset hennes og legg fram vitnenotatet.";
        }
        if (!data.hasEvidence(player, "inventar")) {
            return clueSearchObjective(player, "inventar", "Undersøk lager-/inventarområdet på HMS HQ og finn inventarlisten.");
        }
        if (!data.hasEvidenceDelivery(player, "lfpsas", "inventar")) {
            return "Vis inventarlisten til LFPSAS utenfor huset hennes.";
        }
        if (!data.hasEvidence(player, "skisse")) {
            return clueSearchObjective(player, "skisse", "Let etter Xaphams skisse av HMS HQ på planleggingsbordet i basen hans.");
        }
        if (!data.hasEvidenceConnection(player, "inventar", "skisse")) {
            return "Sammenlign inventarlisten med skissen. Bruk /jul koble inventar skisse.";
        }
        if (!data.hasEvidenceDelivery(player, "xapham", "skisse")) {
            return "Oppsøk Xapham utenfor basen hans og legg fram skissen.";
        }
        if (!data.hasEvidence(player, "leveranse")) {
            return clueSearchObjective(player, "leveranse", "Undersøk varemottaket ved HMS HQ og finn leveringskvitteringen.");
        }
        if (!data.hasEvidenceConnection(player, "skisse", "leveranse")) {
            return "Sammenlign leveringskvitteringen med skissen. Bruk /jul koble skisse leveranse.";
        }
        if (!data.hasEvidenceDelivery(player, "xapham", "leveranse")) {
            return "Vis leveringskvitteringen til Xapham og spør hvem som ba ham flytte pakken.";
        }
        if (!data.hasEvidence(player, "melding")) {
            return clueSearchObjective(player, "melding", "Gå tilbake til politistasjonen og let etter den avbrutte meldingen i arkivet.");
        }
        if (!data.hasEvidenceConnection(player, "hms_logg", "melding")) {
            return "Sammenlign meldingen med vedlikeholdsloggen. Bruk /jul koble hms_logg melding.";
        }
        if (!data.hasEvidenceDelivery(player, "hms", "melding")) {
            return "Gå til fjerde etasje i HMS HQ og vis meldingen til RockThatClock.";
        }
        if (!data.hasEvidenceDelivery(player, "hms", "hms_logg")) {
            return "Vis også vedlikeholdsloggen til RockThatClock i fjerde etasje.";
        }
        return isInvestigationComplete(player)
            ? "Etterforskningen er komplett. Les /jul sak og lever en begrunnet teori med /jul teori <navn> <begrunnelse>."
            : "Gå gjennom etterforskningsmappen med /jul bevis og saksoversikten med /jul sak.";
    }

    public static String displayNameForCommand(String npcId) {
        return npcDisplayName(npcId);
    }

    private static String npcDisplayName(String npcId) {
        return switch (npcId) {
            case "proximozz" -> "Proxmiozz";
            case "nerdomega" -> "NerdOmega";
            case "lfpsas" -> "LFPSAS";
            case "xapham" -> "Xapham";
            case "hms" -> "RockThatClock";
            default -> "etterforskeren";
        };
    }

    private static String npcKey(String name) {
        String normalized = name.replaceAll("§.", "").toLowerCase(Locale.ROOT);
        if (normalized.contains("proxmiozz")) return "proximozz";
        if (normalized.contains("nerdomega")) return "nerdomega";
        if (normalized.contains("lfpsas")) return "lfpsas";
        if (normalized.contains("xapham")) return "xapham";
        if (normalized.contains("rockthatclock") || normalized.equals("hms")) return "hms";
        return null;
    }

    private static boolean isNpcUnlocked(ServerPlayer player, String npcId) {
        int chapter = chapterFor(player);
        return switch (npcId) {
            case "proximozz" -> chapter >= 1;
            case "nerdomega" -> chapter >= 2;
            case "lfpsas" -> chapter >= 3;
            case "xapham" -> chapter >= 4;
            case "hms" -> chapter >= 5;
            default -> true;
        };
    }

    /**
     * Tells the player the next concrete action after an evidence hand-in, even when
     * the hand-in does not itself advance the chapter number.
     */
    public static void notifyNextObjective(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return;
        player.displayClientMessage(Component.literal(
            "§6§lNESTE STEG §8» §f" + objectiveFor(player)
                + " §8(Bruk /jul status for å se dette igjen.)"),
            false);
    }

    public static void notifyChapterAdvance(ServerPlayer player, int previousChapter) {
        int currentChapter = chapterFor(player);
        if (currentChapter <= previousChapter) return;
        String message = switch (currentChapter) {
            case 2 -> "§aKAPITTEL 2 – TIDSLINJEN §8» §fNerdOmega er tilgjengelig utenfor fjøset. Vaktlisten og vedlikeholdsloggen stemmer ikke. Legg loggen fram for ham, og finn analysen hans.";
            case 3 -> "§aKAPITTEL 3 – VITNET §8» §fLFPSAS venter utenfor huset. NerdOmegas tidslinjer trenger en uavhengig observasjon. Legg fram vitnenotatet, og undersøk inventarlisten.";
            case 4 -> "§aKAPITTEL 4 – RUTEN §8» §fXapham står utenfor basen. Nå må dere finne ut hvordan noen kunne bevege seg i HMS HQ. Legg fram skissen og leveringskvitteringen.";
            case 5 -> "§aKAPITTEL 5 – KLOKKEN §8» §fRockThatClock er tilgjengelig i fjerde etasje. Legg fram meldingen og vedlikeholdsloggen. Sammenlign tilgang, tidslinje og bevegelse før du anklager noen.";
            default -> "§aDu har kommet videre i etterforskningen.";
        };
        player.displayClientMessage(Component.literal(message), false);
    }

    private static void ensureOpeningDialog(EasyNPC<?> easyNPC) {
        DialogDataCapable<?> dialogData = easyNPC.getEasyNPCDialogData();
        if (dialogData == null) {
            return;
        }

        DialogDataSet dialogs = dialogData.getDialogDataSet();
        if (dialogs == null) {
            return;
        }

        String name = easyNPC.getEntity().getName().getString();
        DialogDataEntry openingDialog = dialogs.getDialog("default");
        boolean generatedByMystery = openingDialog != null
            && (openingDialog.hasDialogButton("topic_0_button")
                || openingDialog.hasDialogButton("jul_questions_1_button"));

        // Refresh dialogs created by earlier HMN Julekalender versions, but never overwrite
        // an administrator-authored Easy NPC conversation.
        if (!dialogs.hasDialog() || generatedByMystery) {
            dialogData.setDialogDataSet(createConversation(name));
        }
    }

    /**
     * Creates a small, genuinely clickable conversation tree using Easy NPC's native
     * named-dialog actions. Existing administrator-authored dialog trees are never replaced.
     */
    private static DialogDataSet createConversation(String displayName) {
        String normalized = displayName.replaceAll("§.", "").toLowerCase(Locale.ROOT);
        String npcId;
        String greeting;
        String[][] topics;
        Map<Integer, String> coordinateHintTopics = Map.of();

        if (normalized.contains("proxmiozz")) {
            npcId = "proximozz";
            greeting = "Det lukter kaffe og pepperkaker her inne, og snøen legger seg mot vinduene. Det skulle vært en rolig juleavslutning. I stedet ble HMS funnet død i hovedkvarteret. Fire personer må avhøres. Jeg vil ha fakta, ikke magefølelse. Og ja – jeg har telt dem fire ganger.";
            topics = new String[][] {
                {"Hva vet politiet sikkert om dødsfallet?", "HMS ble funnet død i hovedkvarteret. Vi vet ikke sikkert når hendelsen fant sted. Fire personer hadde grunn til å være i eller rundt bygget, men registreringene våre har hull. Ingen skal pekes ut før sporene kan kontrolleres."},
                {"Hva kan vaktlisten fortelle om adgang?", "Den viser hvem som skulle ha tilgang, ikke nødvendigvis hvem som faktisk var der. Kopien vår har en endring som mangler initialer. Vi må finne ut om den endringen passer med andre registreringer."},
                {"Hvordan bør jeg starte etterforskningen?", "Begynn her på politistasjonen. Finn kopien av vaktlisten og legg den fram for meg. Jeg sammenligner den med originalen. Først da sender jeg deg videre til HMS HQ for å lete etter vedlikeholdsloggen."},
                {"Hva slags bevis trenger du for å gå videre?", "Et faktum som kan bekreftes fra to uavhengige kilder. En signatur kan kopieres. Et klokkeslett kan være feil. En person kan huske feil. Selv julelysene kan få et rom til å se annerledes ut enn det var. Men når flere spor peker samme vei, begynner vi å få en sak."},
                {"Hva synes du egentlig om NerdOmega?", "Han er irriterende smart, og han har aldri møtt en flekk i kaffekoppen han ikke kunne lage en teori om. Men han ser detaljer andre overser. Bare ikke si at jeg sa det – sist jeg ga ham et kompliment, begynte han å føre statistikk over det."},
                {"Hvor finner jeg vaktlisten helt konkret?", "Den siste kopien ble lagt til side her på stasjonen før juleavslutningen. Jeg har et ganske nøyaktig punkt, men jeg vil at du skal undersøke selv. Be meg sende koordinatene, så får du dem rett i chatten."}
            };
            coordinateHintTopics = Map.of(5, "vaktliste");
        } else if (normalized.contains("nerdomega")) {
            npcId = "nerdomega";
            greeting = "Kom inn fra kulda! Jeg har satt på litt julemusikk og latt arbeidslampa stå på. Jeg prøver å sette opp tidslinjen, men dokumentene gir to forskjellige svar. Det betyr ikke at ett av dem er løgn. Det betyr at vi må finne ut hva klokkene faktisk målte.";
            topics = new String[][] {
                {"Hva er det ved vedlikeholdsloggen som skurrer?", "Den automatiske tidslinjen sier når systemet registrerte en oppføring. Den sier ikke nødvendigvis når personen utførte handlingen. I tillegg er et notat ført med en annen type blekk. Vi må skille mellom hendelsen og tidspunktet den ble skrevet inn."},
                {"Hva skiller de to mulige tidslinjene?", "Den første stoler på systemtiden i vedlikeholdsloggen. Den andre tar utgangspunkt i observasjonen fra området utenfor bygget. Begge kan passe med deler av materialet. Ingen av dem er gode nok alene."},
                {"Hvilken uavhengig opplysning mangler vi?", "En uavhengig observasjon. Noen som så noe uten å lese loggen først. Vitnenotatet kan være den kilden, men vi må høre med personen som skrev det. Etterpå må vi se om skissen og adgangsregistreringene passer med tidslinjen."},
                {"Hvordan vurderer du forklaringene til de andre?", "Jeg vil ikke rangere folk etter personlighet. Jeg vet hvem som hadde tilgang, men tilgang er ikke det samme som skyld. Se etter hvem sin forklaring som passer med dokumentene – også når dokumentene motsier hverandre."},
                {"Hva synes du egentlig om Proxmiozz?", "Han er som en levende arkivskuff med puls. Hvis du flytter på én rapport, merker han det før du rekker å si god jul. Men han er grundig, og det er faktisk ganske nyttig når resten av oss prøver å tenke litt større enn en papirbunke. Ikke si at jeg sa det."},
                {"Tror du HMS skjulte noe før han døde?", "HMS var jo jævlig glad i å ha kontroll på alt. Jeg skal ikke kalle ham korrupt uten bevis – da får Proxmiozz utslett – men det var ikke alltid rent mel i posen. Jeg tror det finnes et papirspor som noen helst ville latt bli liggende i snøen. Jeg husker omtrent hvor det ble observert. Be meg sende deg punktet, så får du koordinatene i chatten."}
            };
            coordinateHintTopics = Map.of(5, "vitne_notat");
        } else if (normalized.contains("lfpsas")) {
            npcId = "lfpsas";
            greeting = "Det er godt å få litt ro fra vinden. Jeg har satt fram kakao, men den får vente til vi er ferdige. Jeg kan fortelle hva jeg så, men jeg vil ikke at noen skal gjøre det om til et sikkert klokkeslett eller et navn. Det var mørkt, og klokken i gangen oppførte seg ikke normalt.";
            topics = new String[][] {
                {"Hva observerte du utenfor HMS HQ den kvelden?", "Jeg så et varmt lys i fjerde etasje etter at HMS HQ skulle være tomt. Julestjerna i vinduet lyste fremdeles. Jeg så også en skikkelse ved servicegangen, men kunne ikke se ansiktet. Jeg skrev det ned fordi det virket viktig, ikke fordi jeg visste hvem det var."},
                {"Hvorfor kan vi ikke stole på klokkeslettet?", "Det var et strømblink, og klokken i gangen viste ikke det samme etterpå. Jeg vet ikke hvor mye den gikk feil. Jeg kan stå inne for at jeg så lyset, men ikke for at klokkeslettet på notatet er nøyaktig."},
                {"Kunne du kjenne igjen personen ved trappen?", "Nei. Jeg vil ikke gjette. Høyde og klær er ikke nok til å identifisere noen, særlig ikke på avstand. Notatet mitt sier bare at det var en skikkelse ved trappen."},
                {"Hva kan inventarlisten fortelle om adgangsbrikkene?", "Den kan vise om adgangsbrikkene ble ført riktig. Men hvis en brikke er ført tilbake uten signatur, vet vi ikke hvem som faktisk leverte den. Det er et hull i registreringen, ikke et navn på en mistenkt."}
            };
        } else if (normalized.contains("xapham")) {
            npcId = "xapham";
            greeting = "Verkstedet er fullt av julelys og halvferdig pynt. Jeg visste at noen kom til å spørre om HMS HQ før eller siden. Jeg kan forklare tegningene og det jeg faktisk gjorde. Men jeg kommer ikke til å ta ansvar for noe bare fordi navnet mitt står i nærheten av et dokument.";
            topics = new String[][] {
                {"Hvorfor tegnet du plantegningen av HMS HQ?", "Jeg tegnet grunnskissen for å vise rommene og adkomsten. Den røde ruten er ikke min. Blyantlinjene er fra originalen; den røde markeringen er lagt til etterpå."},
                {"Hva kan du fortelle om pakken ved varemottaket?", "Jeg hjalp til med å flytte en forseglet pakke fra varemottaket og inn i bygget. Det var juleforberedelser overalt, så jeg tenkte ikke at det var noe spesielt. Jeg fikk beskjed om hvor den skulle settes, men åpnet den ikke og skrev ikke under som mottaker. Jeg kan bekrefte at jeg flyttet den – ikke hva den inneholdt."},
                {"Hvor oppholdt du deg mens pakken ble flyttet?", "Jeg var ved varemottaket i forbindelse med pakken. Jeg kan ikke gi deg et nøyaktig klokkeslett. Jeg brukte ikke hovedinngangen videre inn i bygget, men servicegangen."},
                {"Hvorfor er servicegangen markert på skissen?", "Den er en praktisk rute når man flytter utstyr, fordi man slipper å dra det gjennom hovedområdet. Men at ruten er tegnet inn, beviser ikke at noen brukte den den kvelden. Kvitteringen og vitnenotatet må passe med den også."}
            };
        } else if (normalized.contains("rockthatclock") || normalized.equals("hms")) {
            npcId = "hms";
            greeting = "Du har kommet langt. Jeg lot julestjerna i vinduet henge, selv etter at resten av bygget ble stille. Nå har du spor om adgang, klokkeslett og en pakke som ble flyttet inn. Ingen av dem peker alene på en gjerningsperson. Hvis du vil ha en forklaring som holder, må alle tre delene passe sammen.";
            topics = new String[][] {
                {"Hvorfor kan vi ikke stole på klokkeslettene?", "Fordi systemloggen og klokken i gangen ikke nødvendigvis viste det samme etter strømblinket. En automatisk logg lagrer systemets tidspunkt. En person som leser av en veggklokke, registrerer noe annet. Hvis noen kopierte det ene klokkeslettet over i det andre dokumentet, kan hele tidslinjen se mer presis ut enn den er."},
                {"Hvem kunne endre de ulike registreringene?", "Det kommer an på hvilken registrering du mener. Vaktlisten, inventarlisten og vedlikeholdsloggen følger ikke samme rutine. Du må finne ut hvem som hadde tilgang til hvert system, og om en endring kan dokumenteres. Ikke anta at én person kunne gjøre alt."},
                {"Hvem hadde faktisk adgang til HMS HQ?", "Flere hadde legitim tilgang. Vaktlisten viser hvem som skulle være der, mens inventarlisten viser hva som ble gjort med brikkene. Begge har mangler. Skissen viser en mulig rute, men ikke hvem som gikk den."},
                {"Hva vet du om advarselen i den avbrutte meldingen?", "Jeg kjenner igjen advarselen om å kontrollere klokkeslettet, men meldingen mangler avsender. Den kan være skrevet av noen som oppdaget avviket – eller av noen som ville at andre skulle se etter det. Vi må kontrollere den mot loggen og vitneobservasjonen."},
                {"Hva betydde HMS for deg og de andre?", "HMS var et sted folk la ned tid, arbeid og vennskap. Da det tok slutt, var det flere som følte at noe ble tatt fra dem. Det kan forklare sterke reaksjoner, men følelser beviser ikke at noen gjorde noe."},
                {"Er det noe ved din egen forklaring du ikke har fortalt?", "Jeg kommer ikke til å gi deg en ferdig løsning. Se på hvem som kunne komme inn, hvilken rute som faktisk var mulig, og hvilke klokkeslett som kan stoles på. Hvis teorien din ikke forklarer alle tre, er den ikke ferdig."}
            };
        } else {
            npcId = "vitne";
            greeting = "Jeg vet kanskje noe om det som har skjedd. Hva vil du spørre om?";
            topics = new String[][] {
                {"Hva vet du?", "Jeg vil ikke gjette. Du bør snakke med de andre og undersøke dokumentene."},
                {"Kan du hjelpe meg?", "Se etter detaljer som kan bekrefte eller motsi det folk forteller deg."}
            };
        }

        DialogDataSet dialogs = new DialogDataSet();
        DialogDataEntry main = createDialogEntry("default", displayName, greeting);
        DialogDataEntry evidenceMenu = createDialogEntry(
            "jul_evidence", displayName, "Hvilket av dokumentene du har funnet vil du snakke om?");

        main.setDialogButton(openDialogButton(
            "Jeg vil stille flere spørsmål om saken", "jul_questions_1", null, null));
        main.setDialogButton(openDialogButton(
            "Jeg har funnet et dokument jeg vil vise deg", "jul_evidence", null, null));
        main.setDialogButton(new DialogButtonEntry("Jeg har ikke flere spørsmål akkurat nå", DialogButtonType.CLOSE));

        // Easy NPC supports at most six visible buttons in one dialog screen.
        final int questionsPerPage = 4;
        int pageCount = (topics.length + questionsPerPage - 1) / questionsPerPage;
        for (int page = 0; page < pageCount; page++) {
            String pageLabel = "jul_questions_" + (page + 1);
            DialogDataEntry questionMenu = createDialogEntry(
                pageLabel, displayName, page == 0
                    ? "Hva vil du gjerne vite mer om det som skjedde?"
                    : "Det er fortsatt flere sider av saken vi bør undersøke.");

            int firstTopic = page * questionsPerPage;
            int lastTopic = Math.min(topics.length, firstTopic + questionsPerPage);
            for (int i = firstTopic; i < lastTopic; i++) {
                String answerLabel = "jul_topic_" + i;
                String interviewId = npcId + "_topic_" + i;
                String coordinateEvidenceId = coordinateHintTopics.get(i);
                DialogButtonEntry topicButton = coordinateEvidenceId == null
                    ? openDialogButton(topics[i][0], answerLabel, interviewId, null)
                    : openCoordinateHintDialogButton(
                        topics[i][0], answerLabel, interviewId, coordinateEvidenceId);
                questionMenu.setDialogButton(topicButton);

                DialogDataEntry answer = createDialogEntry(
                    answerLabel, displayName, topics[i][1]);
                if (coordinateEvidenceId != null) {
                    addCoordinateRequestButton(answer, answerLabel, coordinateEvidenceId);
                }
                answer.setDialogButton(openDialogButton(
                    "Tilbake til oversikten over spørsmål", pageLabel, null, null));
                answer.setDialogButton(new DialogButtonEntry(
                    "Jeg er ferdig med samtalen", DialogButtonType.CLOSE));
                dialogs.addDialog(answer);
            }

            if (page + 1 < pageCount) {
                questionMenu.setDialogButton(openDialogButton(
                    "Vis flere spørsmål om saken", "jul_questions_" + (page + 2), null, null));
            }
            if (page > 0) {
                questionMenu.setDialogButton(openDialogButton(
                    "Vis spørsmålene på forrige side", "jul_questions_" + page, null, null));
            }
            questionMenu.setDialogButton(openDialogButton(
                "Tilbake til samtalens hovedvalg", "default", null, null));
            dialogs.addDialog(questionMenu);
        }

        evidenceMenu.setDialogButton(openDialogButton(
            "Tilbake til hovedmenyen", "default", null, null));
        evidenceMenu.setDialogButton(new DialogButtonEntry(
            "Jeg er ferdig med samtalen", DialogButtonType.CLOSE));

        switch (npcId) {
            case "proximozz" -> addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "vaktliste",
                "Jeg fant vaktlisten.", "Du hadde rett: kopien er endret etter utskrift. Originalen viser at endringen ikke ble ført inn gjennom den vanlige rutinen. Jeg kan bekrefte avviket, men ikke hvem som ba om det. Nå trenger vi å se om vedlikeholdsloggen viser faktisk aktivitet i samme periode.",
                "konfronter_vaktliste");
            case "nerdomega" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "hms_logg",
                    "Jeg fant vedlikeholdsloggen.", "Dette er avviket jeg lette etter. Loggen registrerer aktivitet i fjerde etasje, men tidsstempelet er systemets tidspunkt. Notatet i margen er skrevet med en annen type blekk. Vi må sammenligne rekkefølgen i loggen med en uavhengig observasjon.",
                    "konfronter_logg");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "analyse",
                    "Jeg fant den uferdige analysen.", "Nå ser du hvorfor jeg ikke ville konkludere. Den ene tidslinjen stoler på systemloggen; den andre på observasjonen utenfor bygget. Vitnenotatet kan bekrefte at det var lys i fjerde etasje, men ikke hvem som var der. Oppsøk LFPSAS og spør hva hun faktisk så.",
                    "konfronter_analyse");
            }
            case "lfpsas" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "vitne_notat",
                    "Jeg fant det håndskrevne notatet.", "Det er mitt notat. Jeg skrev at jeg så lys i fjerde etasje og en skikkelse ved servicegangen. Jeg kunne ikke se ansiktet, og jeg visste at gangklokken kunne gå feil etter strømblinket. Ikke skriv et navn i rapporten min – det var ikke det jeg så.",
                    "konfronter_notat");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "inventar",
                    "Jeg fant inventarlisten.", "Dette er akkurat den typen avvik jeg var bekymret for. En brikke er ført tilbake uten signatur, og en senere kopi dobler et brikkenummer. Det betyr at vi ikke kan bruke listen til å utelukke noen. Men den forteller oss heller ikke hvem som hadde brikken.",
                    "konfronter_inventar");
            }
            case "xapham" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "skisse",
                    "Jeg fant skissen av HMS HQ.", "Grunnskissen er min. Den røde ruten er lagt til etterpå, og den viser servicegangen fra varemottaket opp mot trappen. Det er en mulig rute når man flytter utstyr. Jeg vet ikke hvem som tegnet den inn eller om noen faktisk brukte den.",
                    "konfronter_skisse");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "leveranse",
                    "Jeg fant leveringskvitteringen.", "Jeg kjenner igjen leveransen. Jeg flyttet en forseglet pakke fra varemottaket og inn i bygget, men jeg åpnet den ikke. Jeg fikk beskjed om hvor den skulle settes, ikke hvem som skulle ta imot den. Kvitteringen bekrefter pakken – ikke innholdet eller mottakeren.",
                    "konfronter_leveranse");
            }
            case "hms" -> {
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "melding",
                    "Jeg fant den avbrutte meldingen.", "Advarselen er riktig: klokkeslettet fra en veggklokke og systemets tidsstempel er ikke samme kilde. Jeg kan forklare hvordan systemet registrerer en oppføring, men jeg kan ikke bekrefte hvem som skrev meldingen. Se om vitnenotatet støtter at klokken faktisk gikk feil.",
                    "konfronter_melding");
                addEvidenceTopic(dialogs, evidenceMenu, displayName, npcId, "hms_logg",
                    "Jeg fant vedlikeholdsloggen.", "Jeg kjenner igjen formatet på loggen. En oppføring kan bli skrevet inn etter at arbeidet er utført, og signaturen viser hvem som registrerte den – ikke nødvendigvis hvem som var i rommet. Sammenlign med vaktlisten, vitnet og leveransen før du trekker en slutning.",
                    "konfronter_logg");
            }
            default -> { }
        }

        dialogs.addDialog(evidenceMenu);
        dialogs.addDialog(main);
        return dialogs;
    }

    private static DialogDataEntry createDialogEntry(String label, String displayName, String text) {
        DialogDataEntry dialog = new DialogDataEntry(label, displayName, "<dark_gray>" + text);
        dialog.setDialogOptions(new DialogOptionsData(
            true, true, true, null, null, null, DialogButtonConditionMode.HIDE));
        return dialog;
    }

    private static String nextStepAfterDelivery(String npcId, String evidenceId) {
        return switch (npcId + ":" + evidenceId) {
            case "proximozz:vaktliste" ->
                "Gå til HMS HQ og finn vedlikeholdsloggen. Ta den med til NerdOmega når du har funnet den.";
            case "nerdomega:hms_logg" ->
                "Finn NerdOmegas uferdige analyse på arbeidsbordet i låven, og legg den fram for ham.";
            case "nerdomega:analyse" ->
                "Finn det håndskrevne vitnenotatet mellom LFPSAS sitt hus og NerdOmegas bygg. Ta det med til LFPSAS.";
            case "lfpsas:vitne_notat" ->
                "Finn inventarlisten i lager-/inventarområdet på HMS HQ. Vis den til LFPSAS etterpå.";
            case "lfpsas:inventar" ->
                "Gå til Xapham sin base og finn skissen av HMS HQ på planleggingsbordet. Ta den med til Xapham.";
            case "xapham:skisse" ->
                "Finn leveringskvitteringen ved varemottaket på HMS HQ, og vis den til Xapham.";
            case "xapham:leveranse" ->
                "Gå tilbake til politistasjonen og finn den avbrutte meldingen i arkivet. Den skal vises til RockThatClock.";
            case "hms:melding" ->
                "Vis også vedlikeholdsloggen til RockThatClock i fjerde etasje på HMS HQ.";
            case "hms:hms_logg" ->
                "Etterforskningen er komplett. Bruk /jul sak for å gå gjennom sporene, og lever en begrunnet teori med /jul teori <navn> <begrunnelse>.";
            default ->
                "Bruk /jul status for å se neste oppgave i etterforskningen.";
        };
    }

    private static void addEvidenceTopic(
        DialogDataSet dialogs, DialogDataEntry evidenceMenu, String npcName, String npcId,
        String evidenceId, String question, String answerText, String interviewSuffix) {
        String label = "jul_evidence_" + evidenceId;
        String repeatLabel = "jul_evidence_repeat_" + evidenceId;

        String guidedAnswer = answerText + "\n\n<gold><bold>NESTE STEG</bold></gold>\n<dark_gray>"
            + nextStepAfterDelivery(npcId, evidenceId);
        DialogDataEntry answer = createDialogEntry(label, npcName, guidedAnswer);
        answer.setDialogButton(openDialogButton(
            "Tilbake til listen over funn og dokumenter", "jul_evidence", null, null));
        answer.setDialogButton(new DialogButtonEntry(
            "Avslutt samtalen", DialogButtonType.CLOSE));
        dialogs.addDialog(answer);

        DialogDataEntry repeat = createDialogEntry(
            repeatLabel, npcName,
            "Vi har allerede lagt fram dette dokumentet. " + answerText
                + " Sammenlign dette med forklaringene fra de andre før du trekker en konklusjon."
                + "\n\nFor å se hva du bør gjøre videre nå, bruk /jul status.");
        repeat.setDialogButton(openDialogButton(
            "Tilbake til bevislisten", "jul_evidence", null, null));
        repeat.setDialogButton(new DialogButtonEntry(
            "Avslutt samtalen", DialogButtonType.CLOSE));
        dialogs.addDialog(repeat);

        String pair = npcId + ":" + evidenceId;
        ActionDataSet actions = new ActionDataSet();
        actions.add(new ActionDataEntry(
            ActionDataType.CUSTOM,
            RECORD_EVIDENCE_DELIVERY_ACTION + " " + npcId + " " + evidenceId + " "
                + npcId + "_" + interviewSuffix));
        actions.add(new ActionDataEntry(ActionDataType.OPEN_NAMED_DIALOG, label));
        DialogButtonEntry deliver = new DialogButtonEntry(
            "Legg fram dokument: " + question.replace("Jeg fant ", ""),
            "jul_present_" + evidenceId, actions);
        deliver = deliver.withConditions(Set.of(
            new ConditionDataEntry(PRESENTABLE_EVIDENCE_CONDITION).withCustomData(pair)));
        evidenceMenu.setDialogButton(deliver);

        ActionDataSet repeatActions = new ActionDataSet();
        repeatActions.add(new ActionDataEntry(
            ActionDataType.OPEN_NAMED_DIALOG, repeatLabel));
        DialogButtonEntry revisit = new DialogButtonEntry(
            "Snakk videre om: " + question.replace("Jeg fant ", ""),
            "jul_repeat_" + evidenceId, repeatActions);
        revisit = revisit.withConditions(Set.of(
            new ConditionDataEntry(PRESENTED_EVIDENCE_CONDITION).withCustomData(pair)));
        evidenceMenu.setDialogButton(revisit);
    }

    private static DialogButtonEntry openCoordinateHintDialogButton(
        String buttonText, String targetLabel, String interviewId, String evidenceId) {
        ActionDataSet actions = new ActionDataSet();
        if (interviewId != null) {
            actions.add(new ActionDataEntry(ActionDataType.CUSTOM, RECORD_INTERVIEW_ACTION + " " + interviewId));
        }
        actions.add(new ActionDataEntry(ActionDataType.OPEN_NAMED_DIALOG, targetLabel));
        DialogButtonEntry button = new DialogButtonEntry(
            buttonText, targetLabel + "_button", actions);
        return button.withConditions(Set.of(
            new ConditionDataEntry(COORDINATE_HINT_CONDITION).withCustomData(evidenceId)));
    }

    private static void addCoordinateRequestButton(
        DialogDataEntry answer, String targetLabel, String evidenceId) {
        ActionDataSet actions = new ActionDataSet();
        actions.add(new ActionDataEntry(
            ActionDataType.CUSTOM, SEND_CLUE_COORDINATES_ACTION + " " + evidenceId));
        actions.add(new ActionDataEntry(ActionDataType.OPEN_NAMED_DIALOG, targetLabel));
        DialogButtonEntry button = new DialogButtonEntry(
            "Send meg koordinatene i chatten", "jul_coordinates_" + evidenceId, actions);
        answer.setDialogButton(button.withConditions(Set.of(
            new ConditionDataEntry(COORDINATE_HINT_CONDITION).withCustomData(evidenceId))));
    }

    private static DialogButtonEntry openDialogButton(
        String buttonText, String targetLabel, String interviewId, String requiredEvidence) {
        ActionDataSet actions = new ActionDataSet();
        if (interviewId != null) {
            actions.add(new ActionDataEntry(
                ActionDataType.CUSTOM, RECORD_INTERVIEW_ACTION + " " + interviewId));
        }
        actions.add(new ActionDataEntry(ActionDataType.OPEN_NAMED_DIALOG, targetLabel));
        DialogButtonEntry button = new DialogButtonEntry(buttonText, targetLabel + "_button", actions);
        if (requiredEvidence != null) {
            button = button.withConditions(Set.of(
                new ConditionDataEntry(EVIDENCE_CONDITION).withCustomData(requiredEvidence)));
        }
        return button;
    }

}
