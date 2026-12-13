package no.bangerfabrikken.hmnsjulekalender;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/** Persistent world-level state for clue placements and each player's investigation file. */
public final class MysterySavedData extends SavedData {
    private static final String DATA_NAME = "hmn_julemysteriet";
    private static final Factory<MysterySavedData> FACTORY =
        new Factory<>(MysterySavedData::new, MysterySavedData::load);

    /** The anchor is the real block the admin looks at; the virtual clue appears one block above it. */
    public record EvidencePlacement(String dimension, long anchorPosition) {
        public BlockPos anchor() { return BlockPos.of(anchorPosition); }
        public BlockPos displayPosition() { return anchor().above(); }
    }

    private static final class PlayerFile {
        private final Set<String> evidence = new LinkedHashSet<>();
        private final Set<String> interviews = new LinkedHashSet<>();
        private final Set<String> evidenceDeliveries = new LinkedHashSet<>();
        private String theory = "";
        private String theoryExplanation = "";
        private boolean finalRewardClaimed;
    }

    private final Map<String, EvidencePlacement> placements = new HashMap<>();
    private final Map<UUID, PlayerFile> players = new HashMap<>();
    private boolean finaleRevealed;
    private String solutionName = "";
    private String finaleText = "";

    public static MysterySavedData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    private PlayerFile file(UUID playerId) {
        return players.computeIfAbsent(playerId, ignored -> new PlayerFile());
    }

    public boolean placeEvidence(String id, String dimension, BlockPos anchor) {
        if (EvidenceCatalog.get(id).isEmpty()) return false;
        EvidencePlacement next = new EvidencePlacement(dimension, anchor.asLong());
        if (next.equals(placements.put(id, next))) return false;
        setDirty();
        return true;
    }

    public boolean removeEvidencePlacement(String id) {
        if (placements.remove(id) == null) return false;
        setDirty();
        return true;
    }

    public Set<String> placedEvidenceIds() {
        return Set.copyOf(placements.keySet());
    }

    public Map<String, EvidencePlacement> evidencePlacements() {
        return Map.copyOf(placements);
    }

    public boolean hasOtherEvidenceAtMarker(String exceptId, String dimension, BlockPos markerPosition) {
        return placements.entrySet().stream().anyMatch(entry ->
            !entry.getKey().equals(exceptId)
                && entry.getValue().dimension().equals(dimension)
                && entry.getValue().displayPosition().equals(markerPosition));
    }

    /** Resolves a click on the player-only lectern marker to its registered clue. */
    public String findEvidenceAtMarker(String dimension, BlockPos markerPosition) {
        for (Map.Entry<String, EvidencePlacement> entry : placements.entrySet()) {
            EvidencePlacement placement = entry.getValue();
            if (placement.dimension().equals(dimension)
                && placement.displayPosition().equals(markerPosition)) {
                return entry.getKey();
            }
        }
        return null;
    }

    public boolean collectEvidence(ServerPlayer player, String id) {
        if (EvidenceCatalog.get(id).isEmpty()) return false;
        boolean added = file(player.getUUID()).evidence.add(id);
        if (added) setDirty();
        return added;
    }

    public boolean hasEvidence(ServerPlayer player, String id) {
        return file(player.getUUID()).evidence.contains(id);
    }

    public Set<String> evidenceFor(ServerPlayer player) {
        return Set.copyOf(file(player.getUUID()).evidence);
    }

    public boolean recordInterview(ServerPlayer player, String interviewId) {
        if (interviewId == null || interviewId.isBlank()) return false;
        boolean added = file(player.getUUID()).interviews.add(interviewId);
        if (added) setDirty();
        return added;
    }

    public boolean hasInterview(ServerPlayer player, String interviewId) {
        return file(player.getUUID()).interviews.contains(interviewId);
    }

    public Set<String> interviewsFor(ServerPlayer player) {
        return Set.copyOf(file(player.getUUID()).interviews);
    }

    /**
     * Records that a player has explicitly presented a collected clue to a particular
     * story NPC. A clue remains in the player's investigation file after presentation.
     */
    public boolean recordEvidenceDelivery(ServerPlayer player, String npcId, String evidenceId) {
        if (!isKnownNpc(npcId) || EvidenceCatalog.get(evidenceId).isEmpty()) return false;
        boolean added = file(player.getUUID()).evidenceDeliveries.add(deliveryKey(npcId, evidenceId));
        if (added) setDirty();
        return added;
    }

    public boolean hasEvidenceDelivery(ServerPlayer player, String npcId, String evidenceId) {
        if (!isKnownNpc(npcId) || EvidenceCatalog.get(evidenceId).isEmpty()) return false;
        PlayerFile playerFile = file(player.getUUID());
        if (playerFile.evidenceDeliveries.contains(deliveryKey(npcId, evidenceId))) return true;

        // Older builds only saved the conversation/interview ID. Recognize those IDs
        // so existing player files do not lose already completed chapter progress.
        String legacyInterview = legacyDeliveryInterview(npcId, evidenceId);
        return legacyInterview != null && playerFile.interviews.contains(legacyInterview);
    }

    public Set<String> evidenceDeliveriesFor(ServerPlayer player) {
        PlayerFile playerFile = file(player.getUUID());
        Set<String> result = new LinkedHashSet<>(playerFile.evidenceDeliveries);
        for (String npcId : List.of("proximozz", "nerdomega", "lfpsas", "xapham", "hms")) {
            for (EvidenceCatalog.Evidence evidence : EvidenceCatalog.all()) {
                String legacyInterview = legacyDeliveryInterview(npcId, evidence.id());
                if (legacyInterview != null && playerFile.interviews.contains(legacyInterview)) {
                    result.add(deliveryKey(npcId, evidence.id()));
                }
            }
        }
        return Set.copyOf(result);
    }

    private static boolean isKnownNpc(String npcId) {
        return List.of("proximozz", "nerdomega", "lfpsas", "xapham", "hms").contains(npcId);
    }

    private static String deliveryKey(String npcId, String evidenceId) {
        return npcId + ":" + evidenceId;
    }

    private static String legacyDeliveryInterview(String npcId, String evidenceId) {
        return switch (deliveryKey(npcId, evidenceId)) {
            case "proximozz:vaktliste" -> "proximozz_konfronter_vaktliste";
            case "proximozz:leveranse" -> "proximozz_konfronter_leveranse";
            case "nerdomega:hms_logg" -> "nerdomega_konfronter_logg";
            case "nerdomega:analyse" -> "nerdomega_konfronter_analyse";
            case "lfpsas:vitne_notat" -> "lfpsas_konfronter_notat";
            case "lfpsas:inventar" -> "lfpsas_konfronter_inventar";
            case "xapham:skisse" -> "xapham_konfronter_skisse";
            case "xapham:leveranse" -> "xapham_konfronter_leveranse";
            case "hms:melding" -> "hms_konfronter_melding";
            case "hms:hms_logg" -> "hms_konfronter_logg";
            default -> null;
        };
    }

    /**
     * Clears only this player's investigation; clue placements and the global finale remain intact.
     * A finale keepsake already earned is preserved so an admin reset cannot be used to claim it twice.
     */
    public void resetPlayerProgress(ServerPlayer player) {
        if (player == null) return;
        PlayerFile existing = players.get(player.getUUID());
        if (existing == null) return;
        boolean rewardClaimed = existing.finalRewardClaimed;
        PlayerFile reset = new PlayerFile();
        reset.finalRewardClaimed = rewardClaimed;
        players.put(player.getUUID(), reset);
        setDirty();
    }

    public boolean hasFinalRewardClaimed(ServerPlayer player) {
        return player != null && file(player.getUUID()).finalRewardClaimed;
    }

    public void markFinalRewardClaimed(ServerPlayer player) {
        if (player == null) return;
        PlayerFile playerFile = file(player.getUUID());
        if (!playerFile.finalRewardClaimed) {
            playerFile.finalRewardClaimed = true;
            setDirty();
        }
    }

    public void setTheory(ServerPlayer player, String theory, String explanation) {
        PlayerFile playerFile = file(player.getUUID());
        playerFile.theory = theory;
        playerFile.theoryExplanation = explanation == null ? "" : explanation.trim();
        setDirty();
    }

    /** Legacy overload retained for data/API compatibility. */
    public void setTheory(ServerPlayer player, String theory) {
        setTheory(player, theory, "");
    }

    public String theoryFor(ServerPlayer player) {
        return file(player.getUUID()).theory;
    }

    public String theoryExplanationFor(ServerPlayer player) {
        return file(player.getUUID()).theoryExplanation;
    }

    public void configureFinale(String solutionName, String finaleText) {
        this.solutionName = solutionName;
        this.finaleText = finaleText;
        setDirty();
    }

    public boolean isFinaleReady() {
        return !solutionName.isBlank() && !finaleText.isBlank();
    }

    public String solutionName() { return solutionName; }

    public String finaleText() { return finaleText; }

    public boolean isFinaleRevealed() {
        return finaleRevealed;
    }

    public void revealFinale() {
        if (!finaleRevealed) {
            finaleRevealed = true;
            setDirty();
        }
    }

    public static MysterySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        MysterySavedData data = new MysterySavedData();

        ListTag placements = tag.getList("EvidencePlacements", Tag.TAG_COMPOUND);
        for (int i = 0; i < placements.size(); i++) {
            CompoundTag entry = placements.getCompound(i);
            String id = entry.getString("Id");
            if (EvidenceCatalog.get(id).isPresent()) {
                data.placements.put(id, new EvidencePlacement(
                    entry.getString("Dimension"), entry.getLong("Position")));
            }
        }

        data.finaleRevealed = tag.getBoolean("FinaleRevealed");
        data.solutionName = tag.getString("SolutionName");
        data.finaleText = tag.getString("FinaleText");
        ListTag playerFiles = tag.getList("PlayerFiles", Tag.TAG_COMPOUND);
        for (int i = 0; i < playerFiles.size(); i++) {
            CompoundTag entry = playerFiles.getCompound(i);
            try {
                UUID id = UUID.fromString(entry.getString("Player"));
                PlayerFile file = new PlayerFile();
                readStringSet(entry.getList("Evidence", Tag.TAG_STRING), file.evidence);
                readStringSet(entry.getList("Interviews", Tag.TAG_STRING), file.interviews);
                readStringSet(entry.getList("EvidenceDeliveries", Tag.TAG_STRING), file.evidenceDeliveries);
                file.theory = entry.getString("Theory");
                file.theoryExplanation = entry.getString("TheoryExplanation");
                file.finalRewardClaimed = entry.getBoolean("FinalRewardClaimed");
                data.players.put(id, file);
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed player records rather than preventing the world from loading.
            }
        }
        return data;
    }

    private static void readStringSet(ListTag list, Set<String> target) {
        for (int i = 0; i < list.size(); i++) target.add(list.getString(i));
    }

    private static ListTag stringList(Set<String> values) {
        ListTag list = new ListTag();
        values.stream().sorted().forEach(value -> list.add(net.minecraft.nbt.StringTag.valueOf(value)));
        return list;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag placementList = new ListTag();
        placements.forEach((id, placement) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", id);
            entry.putString("Dimension", placement.dimension());
            entry.putLong("Position", placement.anchorPosition());
            placementList.add(entry);
        });
        tag.put("EvidencePlacements", placementList);

        ListTag playerList = new ListTag();
        players.forEach((id, file) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Player", id.toString());
            entry.put("Evidence", stringList(file.evidence));
            entry.put("Interviews", stringList(file.interviews));
            entry.put("EvidenceDeliveries", stringList(file.evidenceDeliveries));
            if (!file.theory.isBlank()) entry.putString("Theory", file.theory);
            if (!file.theoryExplanation.isBlank()) entry.putString("TheoryExplanation", file.theoryExplanation);
            if (file.finalRewardClaimed) entry.putBoolean("FinalRewardClaimed", true);
            playerList.add(entry);
        });
        tag.put("PlayerFiles", playerList);
        tag.putBoolean("FinaleRevealed", finaleRevealed);
        if (!solutionName.isBlank()) tag.putString("SolutionName", solutionName);
        if (!finaleText.isBlank()) tag.putString("FinaleText", finaleText);
        return tag;
    }
}
