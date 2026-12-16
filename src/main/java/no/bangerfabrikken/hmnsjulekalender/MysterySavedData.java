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
    private static final int STORY_VERSION = 2;
    private static final Factory<MysterySavedData> FACTORY =
        new Factory<>(MysterySavedData::new, MysterySavedData::load);

    /** The anchor is the real block the admin looks at; the virtual clue appears one block above it. */
    public record EvidencePlacement(String dimension, long anchorPosition, String mode) {
        public BlockPos anchor() { return BlockPos.of(anchorPosition); }
        public BlockPos displayPosition() { return isBuried() ? anchor() : anchor().above(); }
        public boolean isBuried() { return "buried".equalsIgnoreCase(mode); }
    }

    private static final class PlayerFile {
        private final Set<String> evidence = new LinkedHashSet<>();
        private final Set<String> interviews = new LinkedHashSet<>();
        private final Set<String> evidenceDeliveries = new LinkedHashSet<>();
        private final Map<String, Set<Long>> buriedSearches = new HashMap<>();
        private final Set<String> revealedBuriedCaches = new LinkedHashSet<>();
        private final Set<String> evidenceConnections = new LinkedHashSet<>();
        private final List<String> chatTranscript = new ArrayList<>();
        private String theory = "";
        private String theoryExplanation = "";
        private boolean finalRewardClaimed;
        private boolean ftbBypassRestorePending;
        private ListTag originalInventory;
        private int originalSelectedSlot = -1;
    }

    private final Map<String, EvidencePlacement> placements = new HashMap<>();
    private final Map<String, UUID> evidenceFrames = new HashMap<>();
    private final Set<String> mysteryDoorPositions = new LinkedHashSet<>();
    // Legacy props keep their original world block and use the old air/real-state overlay.
    private final Set<String> mysteryPropPositions = new LinkedHashSet<>();
    // New props store their complete block state and remove the real block from the shared world.
    private final Map<String, StoredMysteryProp> physicalMysteryProps = new HashMap<>();
    private final Map<String, SceneWaypoint> sceneWaypoints = new HashMap<>();
    private final Map<String, List<ScenePathNode>> scenePaths = new HashMap<>();
    private final Map<String, TemporaryDoorState> temporaryDoorStates = new HashMap<>();

    public record SceneWaypoint(String dimension, long position) {
        public BlockPos blockPos() { return BlockPos.of(position); }
    }
    public record ScenePathNode(String dimension, long position, String instruction) {
        public BlockPos blockPos() { return BlockPos.of(position); }
    }

    /** Original open state for a mystery door modified during the current investigation. */
    public record TemporaryDoorState(String dimension, long position, String blockId, boolean wasOpen) {
        public BlockPos blockPos() { return BlockPos.of(position); }
    }

    /** A complete saved block state for a physical-looking, player-scoped prop. */
    public record StoredMysteryProp(String blockId, Map<String, String> properties, boolean restoring) {
        public StoredMysteryProp {
            properties = Map.copyOf(properties);
        }
        public StoredMysteryProp withRestoring(boolean value) {
            return new StoredMysteryProp(blockId, properties, value);
        }
    }

    private static String mysteryPropKey(String dimension, BlockPos position) {
        return dimension + "|" + position.asLong();
    }

    /** Registers a physical-looking prop while retaining its exact block state for restoration. */
    public boolean addMysteryProp(
        String dimension, BlockPos position, String blockId, Map<String, String> properties) {
        String key = mysteryPropKey(dimension, position);
        if (mysteryPropPositions.contains(key) || physicalMysteryProps.containsKey(key)
            || blockId == null || blockId.isBlank()) return false;
        physicalMysteryProps.put(key, new StoredMysteryProp(blockId, properties, false));
        setDirty();
        return true;
    }

    public StoredMysteryProp mysteryPropState(String dimension, BlockPos position) {
        return physicalMysteryProps.get(mysteryPropKey(dimension, position));
    }

    public Map<BlockPos, StoredMysteryProp> mysteryPropStatesIn(String dimension) {
        Map<BlockPos, StoredMysteryProp> result = new HashMap<>();
        String prefix = dimension + "|";
        physicalMysteryProps.forEach((key, value) -> {
            if (!key.startsWith(prefix)) return;
            try { result.put(BlockPos.of(Long.parseLong(key.substring(prefix.length()))), value); }
            catch (NumberFormatException ignored) { }
        });
        return Map.copyOf(result);
    }

    public boolean setMysteryPropRestoring(String dimension, BlockPos position, boolean restoring) {
        String key = mysteryPropKey(dimension, position);
        StoredMysteryProp current = physicalMysteryProps.get(key);
        if (current == null || current.restoring() == restoring) return false;
        physicalMysteryProps.put(key, current.withRestoring(restoring));
        setDirty();
        return true;
    }

    public boolean removeMysteryProp(String dimension, BlockPos position) {
        String key = mysteryPropKey(dimension, position);
        boolean changed = mysteryPropPositions.remove(key) | (physicalMysteryProps.remove(key) != null);
        if (changed) setDirty();
        return changed;
    }

    public Set<BlockPos> mysteryPropsIn(String dimension) {
        Set<BlockPos> result = new LinkedHashSet<>();
        String prefix = dimension + "|";
        for (String key : mysteryPropPositions) {
            if (!key.startsWith(prefix)) continue;
            try { result.add(BlockPos.of(Long.parseLong(key.substring(prefix.length())))); }
            catch (NumberFormatException ignored) { }
        }
        physicalMysteryProps.keySet().forEach(key -> {
            if (!key.startsWith(prefix)) return;
            try { result.add(BlockPos.of(Long.parseLong(key.substring(prefix.length())))); }
            catch (NumberFormatException ignored) { }
        });
        return Set.copyOf(result);
    }

    public int mysteryPropCount() { return mysteryPropPositions.size() + physicalMysteryProps.size(); }

    public boolean clearScenePath(String sceneId) {
        boolean changed = scenePaths.remove(sceneId) != null;
        if (changed) setDirty();
        return changed;
    }

    public boolean addScenePathPoint(String sceneId, String dimension, BlockPos position) {
        List<ScenePathNode> current = new ArrayList<>(scenePaths.getOrDefault(sceneId, List.of()));
        if (current.size() >= 10) return false;
        current.add(new ScenePathNode(dimension, position.asLong(), ""));
        scenePaths.put(sceneId, current);
        setDirty();
        return true;
    }

    public boolean setScenePathInstruction(String sceneId, int oneBasedIndex, String instruction) {
        List<ScenePathNode> current = new ArrayList<>(scenePaths.getOrDefault(sceneId, List.of()));
        if (oneBasedIndex < 1 || oneBasedIndex > current.size()) return false;
        ScenePathNode old = current.get(oneBasedIndex - 1);
        current.set(oneBasedIndex - 1, new ScenePathNode(
            old.dimension(), old.position(), instruction == null ? "" : instruction));
        scenePaths.put(sceneId, current);
        setDirty();
        return true;
    }

    public boolean removeScenePathPoint(String sceneId, int oneBasedIndex) {
        List<ScenePathNode> current = new ArrayList<>(scenePaths.getOrDefault(sceneId, List.of()));
        if (oneBasedIndex < 1 || oneBasedIndex > current.size()) return false;
        current.remove(oneBasedIndex - 1);
        if (current.isEmpty()) scenePaths.remove(sceneId);
        else scenePaths.put(sceneId, current);
        setDirty();
        return true;
    }

    public List<ScenePathNode> scenePath(String sceneId) {
        return List.copyOf(scenePaths.getOrDefault(sceneId, List.of()));
    }

    public Map<String, List<ScenePathNode>> scenePaths() {
        Map<String, List<ScenePathNode>> copy = new HashMap<>();
        scenePaths.forEach((id, nodes) -> copy.put(id, List.copyOf(nodes)));
        return Map.copyOf(copy);
    }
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

    /**
     * Legacy-compatible progress mirror. Chapters are evidence-driven and can all be
     * completed in one session. There is no calendar-date gate for the finale.
     */












    public boolean setEvidenceFrame(String evidenceId, UUID frameId) {
        if (EvidenceCatalog.get(evidenceId).isEmpty() || frameId == null) return false;
        UUID previous = evidenceFrames.put(evidenceId, frameId);
        if (frameId.equals(previous)) return false;
        setDirty();
        return true;
    }

    public UUID evidenceFrame(String evidenceId) { return evidenceFrames.get(evidenceId); }

    public Set<String> evidenceFrameIds() { return Set.copyOf(evidenceFrames.keySet()); }

    public boolean clearEvidenceFrame(String evidenceId) {
        boolean changed = evidenceFrames.remove(evidenceId) != null;
        if (changed) setDirty();
        return changed;
    }

    public String evidenceForFrame(UUID frameId) {
        if (frameId == null) return null;
        for (Map.Entry<String, UUID> entry : evidenceFrames.entrySet()) {
            if (frameId.equals(entry.getValue())) return entry.getKey();
        }
        return null;
    }

    /** Stores a named NPC scene destination selected by an administrator. */
    public boolean setSceneWaypoint(String sceneId, String dimension, BlockPos position) {
        if (sceneId == null || !sceneId.matches("[a-z0-9_]{3,48}")) return false;
        SceneWaypoint next = new SceneWaypoint(dimension, position.asLong());
        if (next.equals(sceneWaypoints.put(sceneId, next))) return false;
        setDirty();
        return true;
    }

    public SceneWaypoint sceneWaypoint(String sceneId) {
        return sceneWaypoints.get(sceneId);
    }

    public boolean removeSceneWaypoint(String sceneId) {
        boolean changed = sceneWaypoints.remove(sceneId) != null;
        if (changed) setDirty();
        return changed;
    }

    public Map<String, SceneWaypoint> sceneWaypoints() {
        return Map.copyOf(sceneWaypoints);
    }

    /** Remember a block's original open state once, before mystery-mode interaction changes it. */
    public boolean rememberTemporaryDoorState(String dimension, BlockPos position, String blockId, boolean wasOpen) {
        if (dimension == null || dimension.isBlank() || position == null
            || blockId == null || blockId.isBlank()) return false;
        String key = dimension + "|" + position.asLong();
        if (temporaryDoorStates.containsKey(key)) return false;
        temporaryDoorStates.put(key, new TemporaryDoorState(dimension, position.asLong(), blockId, wasOpen));
        setDirty();
        return true;
    }

    public Map<String, TemporaryDoorState> temporaryDoorStates() {
        return Map.copyOf(temporaryDoorStates);
    }

    public void removeTemporaryDoorState(String dimension, BlockPos position) {
        if (dimension == null || position == null) return;
        if (temporaryDoorStates.remove(dimension + "|" + position.asLong()) != null) setDirty();
    }

    /** Returns the registered door positions in a dimension for NPC scene routing. */
    public Set<BlockPos> mysteryDoorsIn(String dimension) {
        Set<BlockPos> result = new LinkedHashSet<>();
        for (String key : mysteryDoorPositions) {
            int split = key.lastIndexOf("|");
            if (split > 0 && key.substring(0, split).equals(dimension)) {
                try { result.add(BlockPos.of(Long.parseLong(key.substring(split + 1)))); }
                catch (NumberFormatException ignored) { }
            }
        }
        return Set.copyOf(result);
    }

    /** Registers a world door position as part of the mystery route. */
    public boolean addMysteryDoor(String dimension, BlockPos position) {
        boolean changed = mysteryDoorPositions.add(dimension + "|" + position.asLong());
        if (changed) setDirty();
        return changed;
    }

    public boolean isMysteryDoor(String dimension, BlockPos position) {
        return mysteryDoorPositions.contains(dimension + "|" + position.asLong());
    }

    public int mysteryDoorCount() { return mysteryDoorPositions.size(); }

    public boolean removeMysteryDoor(String dimension, BlockPos position) {
        boolean changed = mysteryDoorPositions.remove(dimension + "|" + position.asLong());
        if (changed) setDirty();
        return changed;
    }

    public boolean placeEvidence(String id, String dimension, BlockPos anchor) {
        return placeEvidence(id, dimension, anchor, "surface");
    }

    public boolean placeEvidence(String id, String dimension, BlockPos anchor, String mode) {
        if (EvidenceCatalog.get(id).isEmpty()) return false;
        String normalizedMode = "buried".equalsIgnoreCase(mode) ? "buried" : "surface";
        EvidencePlacement next = new EvidencePlacement(dimension, anchor.asLong(), normalizedMode);
        if (next.equals(placements.get(id))) return false;
        placements.put(id, next);
        if (normalizedMode.equals("buried")) evidenceFrames.remove(id);
        clearBuriedProgress(id);
        setDirty();
        return true;
    }

    private void clearBuriedProgress(String evidenceId) {
        for (PlayerFile playerFile : players.values()) {
            playerFile.buriedSearches.remove(evidenceId);
            playerFile.revealedBuriedCaches.remove(evidenceId);
        }
    }

    public EvidencePlacement evidencePlacement(String id) {
        return placements.get(id);
    }

    /** Prevents two hidden cache search areas from competing for the same ground blocks. */
    public boolean hasOverlappingBuriedSearchArea(String exceptId, String dimension, BlockPos centre) {
        return placements.entrySet().stream().anyMatch(entry -> {
            if (entry.getKey().equals(exceptId)) return false;
            EvidencePlacement other = entry.getValue();
            if (!other.isBuried() || !other.dimension().equals(dimension)) return false;
            BlockPos otherCentre = other.anchor();
            return Math.abs(centre.getX() - otherCentre.getX()) <= 6
                && Math.abs(centre.getZ() - otherCentre.getZ()) <= 6
                && Math.abs(centre.getY() - otherCentre.getY()) <= 2;
        });
    }

    /** Records one unique shovel-search position for this player's buried cache hunt. */
    public boolean recordBuriedSearch(ServerPlayer player, String evidenceId, BlockPos searchedBlock) {
        if (player == null || EvidenceCatalog.get(evidenceId).isEmpty()) return false;
        EvidencePlacement placement = placements.get(evidenceId);
        if (placement == null || !placement.isBuried()) return false;
        Set<Long> searched = file(player.getUUID()).buriedSearches
            .computeIfAbsent(evidenceId, ignored -> new LinkedHashSet<>());
        boolean added = searched.add(searchedBlock.asLong());
        if (added) setDirty();
        return added;
    }

    public int buriedSearchCount(ServerPlayer player, String evidenceId) {
        if (player == null) return 0;
        return file(player.getUUID()).buriedSearches
            .getOrDefault(evidenceId, Set.of()).size();
    }

    public boolean revealBuriedCache(ServerPlayer player, String evidenceId) {
        if (player == null || EvidenceCatalog.get(evidenceId).isEmpty()) return false;
        EvidencePlacement placement = placements.get(evidenceId);
        if (placement == null || !placement.isBuried()) return false;
        boolean added = file(player.getUUID()).revealedBuriedCaches.add(evidenceId);
        if (added) setDirty();
        return added;
    }

    public boolean isBuriedCacheRevealed(ServerPlayer player, String evidenceId) {
        return player != null && file(player.getUUID()).revealedBuriedCaches.contains(evidenceId);
    }

    /** Records a deduction connecting two clues the player has personally collected. */
    public boolean recordEvidenceConnection(ServerPlayer player, String firstId, String secondId) {
        if (player == null || EvidenceCatalog.get(firstId).isEmpty() || EvidenceCatalog.get(secondId).isEmpty()
            || firstId.equals(secondId)) return false;
        PlayerFile playerFile = file(player.getUUID());
        if (!playerFile.evidence.contains(firstId) || !playerFile.evidence.contains(secondId)) return false;
        String key = connectionKey(firstId, secondId);
        boolean added = playerFile.evidenceConnections.add(key);
        if (added) setDirty();
        return added;
    }

    public boolean hasEvidenceConnection(ServerPlayer player, String firstId, String secondId) {
        return player != null && file(player.getUUID()).evidenceConnections.contains(connectionKey(firstId, secondId));
    }

    public Set<String> evidenceConnectionsFor(ServerPlayer player) {
        return player == null ? Set.of() : Set.copyOf(file(player.getUUID()).evidenceConnections);
    }

    private static String connectionKey(String firstId, String secondId) {
        return firstId.compareTo(secondId) < 0
            ? firstId + ":" + secondId
            : secondId + ":" + firstId;
    }

    public boolean removeEvidencePlacement(String id) {
        if (placements.remove(id) == null) return false;
        evidenceFrames.remove(id);
        clearBuriedProgress(id);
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
        if (player == null || EvidenceCatalog.get(id).isEmpty()) return false;
        PlayerFile playerFile = file(player.getUUID());
        boolean added = playerFile.evidence.add(id);
        if (added) {
            playerFile.buriedSearches.remove(id);
            playerFile.revealedBuriedCaches.remove(id);
            setDirty();
        }
        return added;
    }

    public boolean hasEvidence(ServerPlayer player, String id) {
        return file(player.getUUID()).evidence.contains(id);
    }

    public Set<String> evidenceFor(ServerPlayer player) {
        return Set.copyOf(file(player.getUUID()).evidence);
    }

    /** Stores a player's recent story dialogue so it can be reread after a scene ends. */
    public void recordChatLine(ServerPlayer player, String line) {
        if (player == null || line == null || line.isBlank()) return;
        PlayerFile playerFile = file(player.getUUID());
        playerFile.chatTranscript.add(line);
        while (playerFile.chatTranscript.size() > 160) playerFile.chatTranscript.remove(0);
        setDirty();
    }

    public List<String> chatTranscriptFor(ServerPlayer player) {
        return player == null ? List.of() : List.copyOf(file(player.getUUID()).chatTranscript);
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
        if (player == null || !isKnownNpc(npcId) || EvidenceCatalog.get(evidenceId).isEmpty()) return false;
        String expectedRecipient = EvidenceCatalog.recipientNpcId(evidenceId).orElse(null);
        if (!npcId.equals(expectedRecipient)) return false;
        boolean added = file(player.getUUID()).evidenceDeliveries.add(deliveryKey(npcId, evidenceId));
        if (added) setDirty();
        return added;
    }

    public boolean hasEvidenceDelivery(ServerPlayer player, String npcId, String evidenceId) {
        if (!isKnownNpc(npcId) || EvidenceCatalog.get(evidenceId).isEmpty()) return false;
        return file(player.getUUID()).evidenceDeliveries.contains(deliveryKey(npcId, evidenceId));
    }

    public Set<String> evidenceDeliveriesFor(ServerPlayer player) {
        return Set.copyOf(file(player.getUUID()).evidenceDeliveries);
    }

    private static String deliveryKey(String npcId, String evidenceId) {
        return npcId + ":" + evidenceId;
    }

    private static boolean isKnownNpc(String npcId) {
        return List.of("proximozz", "nerdomega", "lfpsas", "xapham", "hms").contains(npcId);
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
        boolean ftbBypassRestorePending = existing.ftbBypassRestorePending;
        ListTag originalInventory = existing.originalInventory == null ? null : existing.originalInventory.copy();
        int originalSelectedSlot = existing.originalSelectedSlot;
        PlayerFile reset = new PlayerFile();
        reset.finalRewardClaimed = rewardClaimed;
        reset.ftbBypassRestorePending = ftbBypassRestorePending;
        // An investigation reset must never erase an unfinished inventory-recovery backup.
        reset.originalInventory = originalInventory;
        reset.originalSelectedSlot = originalSelectedSlot;
        players.put(player.getUUID(), reset);
        setDirty();
    }

    public boolean storeOriginalInventory(ServerPlayer player, ListTag inventory) {
        if (player == null || inventory == null) return false;
        PlayerFile playerFile = file(player.getUUID());
        if (playerFile.originalInventory != null) return false;
        playerFile.originalInventory = inventory.copy();
        playerFile.originalSelectedSlot = player.getInventory().selected;
        setDirty();
        return true;
    }

    public ListTag originalInventory(ServerPlayer player) {
        if (player == null) return null;
        ListTag snapshot = file(player.getUUID()).originalInventory;
        return snapshot == null ? null : snapshot.copy();
    }

    public int originalSelectedSlot(ServerPlayer player) {
        return player == null ? -1 : file(player.getUUID()).originalSelectedSlot;
    }

    public void clearOriginalInventory(ServerPlayer player) {
        if (player == null) return;
        PlayerFile playerFile = file(player.getUUID());
        if (playerFile.originalInventory != null || playerFile.originalSelectedSlot != -1) {
            playerFile.originalInventory = null;
            playerFile.originalSelectedSlot = -1;
            setDirty();
        }
    }

    /** Persist that FTB's team-level bypass flag must be restored to false after a crash. */
    public boolean markFtbBypassRestorePending(ServerPlayer player) {
        if (player == null) return false;
        PlayerFile playerFile = file(player.getUUID());
        if (playerFile.ftbBypassRestorePending) return false;
        playerFile.ftbBypassRestorePending = true;
        setDirty();
        return true;
    }

    public boolean hasFtbBypassRestorePending(ServerPlayer player) {
        return player != null && file(player.getUUID()).ftbBypassRestorePending;
    }

    public void clearFtbBypassRestorePending(ServerPlayer player) {
        if (player == null) return;
        PlayerFile playerFile = file(player.getUUID());
        if (playerFile.ftbBypassRestorePending) {
            playerFile.ftbBypassRestorePending = false;
            setDirty();
        }
    }

    public boolean hasOriginalInventory(ServerPlayer player) {
        return player != null && file(player.getUUID()).originalInventory != null;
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
        int storedStoryVersion = tag.getInt("StoryVersion");
        boolean migrateStory = storedStoryVersion < STORY_VERSION;

        ListTag placements = tag.getList("EvidencePlacements", Tag.TAG_COMPOUND);
        for (int i = 0; i < placements.size(); i++) {
            CompoundTag entry = placements.getCompound(i);
            String id = entry.getString("Id");
            if (!migrateStory && EvidenceCatalog.get(id).isPresent()) {
                String mode = entry.getString("Mode");
                data.placements.put(id, new EvidencePlacement(
                    entry.getString("Dimension"), entry.getLong("Position"),
                    mode.isBlank() ? "surface" : mode));
            }
        }

        ListTag evidenceFrameList = tag.getList("EvidenceFrames", Tag.TAG_COMPOUND);
        for (int i = 0; i < evidenceFrameList.size(); i++) {
            CompoundTag entry = evidenceFrameList.getCompound(i);
            String evidenceId = entry.getString("Id");
            try {
                if (!entry.getString("Frame").isBlank()) {
                    data.evidenceFrames.put(evidenceId, UUID.fromString(entry.getString("Frame")));
                }
            } catch (IllegalArgumentException ignored) { }
        }

        ListTag sceneWaypointList = tag.getList("SceneWaypoints", Tag.TAG_COMPOUND);
        for (int i = 0; i < sceneWaypointList.size(); i++) {
            CompoundTag entry = sceneWaypointList.getCompound(i);
            String sceneId = entry.getString("Id");
            if (!migrateStory && sceneId.matches("[a-z0-9_]{3,48}")) {
                data.sceneWaypoints.put(sceneId, new SceneWaypoint(
                    entry.getString("Dimension"), entry.getLong("Position")));
            }
        }

        ListTag scenePathList = tag.getList("ScenePaths", Tag.TAG_COMPOUND);
        for (int i = 0; i < scenePathList.size(); i++) {
            CompoundTag entry = scenePathList.getCompound(i);
            String sceneId = entry.getString("Id");
            if (migrateStory || !sceneId.matches("[a-z0-9_]{3,48}")) continue;
            ListTag nodes = entry.getList("Nodes", Tag.TAG_COMPOUND);
            List<ScenePathNode> path = new ArrayList<>();
            for (int n = 0; n < nodes.size() && n < 10; n++) {
                CompoundTag node = nodes.getCompound(n);
                path.add(new ScenePathNode(
                    node.getString("Dimension"), node.getLong("Position"), node.getString("Instruction")));
            }
            if (!path.isEmpty()) data.scenePaths.put(sceneId, path);
        }

        ListTag mysteryDoors = tag.getList("MysteryDoors", Tag.TAG_COMPOUND);
        for (int i = 0; i < mysteryDoors.size(); i++) {
            CompoundTag entry = mysteryDoors.getCompound(i);
            data.mysteryDoorPositions.add(entry.getString("Dimension") + "|" + entry.getLong("Position"));
        }

        ListTag temporaryDoorStates = tag.getList("TemporaryDoorStates", Tag.TAG_COMPOUND);
        for (int i = 0; i < temporaryDoorStates.size(); i++) {
            CompoundTag entry = temporaryDoorStates.getCompound(i);
            String dimension = entry.getString("Dimension");
            String blockId = entry.getString("Block");
            if (!dimension.isBlank() && !blockId.isBlank()) {
                TemporaryDoorState state = new TemporaryDoorState(
                    dimension, entry.getLong("Position"), blockId, entry.getBoolean("WasOpen"));
                data.temporaryDoorStates.put(dimension + "|" + state.position(), state);
            }
        }

        ListTag mysteryProps = tag.getList("MysteryProps", Tag.TAG_COMPOUND);
        for (int i = 0; i < mysteryProps.size(); i++) {
            CompoundTag entry = mysteryProps.getCompound(i);
            data.mysteryPropPositions.add(entry.getString("Dimension") + "|" + entry.getLong("Position"));
        }

        ListTag physicalProps = tag.getList("MysteryPropBlocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < physicalProps.size(); i++) {
            CompoundTag entry = physicalProps.getCompound(i);
            String dimension = entry.getString("Dimension");
            String blockId = entry.getString("Block");
            if (dimension.isBlank() || blockId.isBlank()) continue;
            Map<String, String> properties = new HashMap<>();
            CompoundTag propertyTag = entry.getCompound("Properties");
            for (String property : propertyTag.getAllKeys()) {
                properties.put(property, propertyTag.getString(property));
            }
            String key = dimension + "|" + entry.getLong("Position");
            data.physicalMysteryProps.put(key,
                new StoredMysteryProp(blockId, properties, entry.getBoolean("Restoring")));
        }

        data.finaleRevealed = !migrateStory && tag.getBoolean("FinaleRevealed");
        data.solutionName = migrateStory ? "" : tag.getString("SolutionName");
        data.finaleText = migrateStory ? "" : tag.getString("FinaleText");
        ListTag playerFiles = tag.getList("PlayerFiles", Tag.TAG_COMPOUND);
        for (int i = 0; i < playerFiles.size(); i++) {
            CompoundTag entry = playerFiles.getCompound(i);
            try {
                UUID id = UUID.fromString(entry.getString("Player"));
                PlayerFile file = new PlayerFile();
                readStringSet(entry.getList("Evidence", Tag.TAG_STRING), file.evidence);
                readStringSet(entry.getList("Interviews", Tag.TAG_STRING), file.interviews);
                readStringSet(entry.getList("EvidenceDeliveries", Tag.TAG_STRING), file.evidenceDeliveries);
                readStringSet(entry.getList("RevealedBuriedCaches", Tag.TAG_STRING), file.revealedBuriedCaches);
                readStringSet(entry.getList("EvidenceConnections", Tag.TAG_STRING), file.evidenceConnections);
                ListTag chatTranscript = entry.getList("ChatTranscript", Tag.TAG_STRING);
                for (int lineIndex = 0; lineIndex < chatTranscript.size(); lineIndex++) {
                    file.chatTranscript.add(chatTranscript.getString(lineIndex));
                }
                while (file.chatTranscript.size() > 160) file.chatTranscript.remove(0);

                // Strip retired story progress when loading a world from an older build.
                file.evidence.removeIf(clueId -> EvidenceCatalog.get(clueId).isEmpty());
                file.evidenceDeliveries.removeIf(key -> {
                    String[] parts = key.split(":", 2);
                    return parts.length != 2 || !isKnownNpc(parts[0])
                        || EvidenceCatalog.get(parts[1]).isEmpty();
                });
                file.revealedBuriedCaches.removeIf(clueId -> EvidenceCatalog.get(clueId).isEmpty());
                file.evidenceConnections.removeIf(key -> {
                    String[] parts = key.split(":", 2);
                    return parts.length != 2 || EvidenceCatalog.get(parts[0]).isEmpty()
                        || EvidenceCatalog.get(parts[1]).isEmpty();
                });

                ListTag buriedSearches = entry.getList("BuriedSearches", Tag.TAG_COMPOUND);
                for (int searchIndex = 0; searchIndex < buriedSearches.size(); searchIndex++) {
                    CompoundTag search = buriedSearches.getCompound(searchIndex);
                    String evidenceId = search.getString("Id");
                    if (EvidenceCatalog.get(evidenceId).isEmpty()) continue;
                    ListTag positions = search.getList("Positions", Tag.TAG_LONG);
                    Set<Long> searched = new LinkedHashSet<>();
                    for (int positionIndex = 0; positionIndex < positions.size(); positionIndex++) {
                        searched.add(((net.minecraft.nbt.LongTag) positions.get(positionIndex)).getAsLong());
                    }
                    file.buriedSearches.put(evidenceId, searched);
                }
                file.theory = entry.getString("Theory");
                file.theoryExplanation = entry.getString("TheoryExplanation");
                file.finalRewardClaimed = entry.getBoolean("FinalRewardClaimed");
                file.ftbBypassRestorePending = entry.getBoolean("FtbBypassRestorePending");
                if (entry.contains("OriginalInventory", Tag.TAG_LIST)) {
                    file.originalInventory = entry.getList("OriginalInventory", Tag.TAG_COMPOUND).copy();
                    if (entry.contains("OriginalSelectedSlot", Tag.TAG_INT)) {
                        int selectedSlot = entry.getInt("OriginalSelectedSlot");
                        file.originalSelectedSlot = selectedSlot >= 0 && selectedSlot < 9 ? selectedSlot : -1;
                    }
                }
                if (migrateStory) {
                    // Existing worlds start a clean investigation. Keep only inventory
                    // recovery data so a mid-session upgrade cannot eat a player's items.
                    file.evidence.clear();
                    file.interviews.clear();
                    file.evidenceDeliveries.clear();
                    file.buriedSearches.clear();
                    file.revealedBuriedCaches.clear();
                    file.evidenceConnections.clear();
                    file.chatTranscript.clear();
                    file.theory = "";
                    file.theoryExplanation = "";
                    file.finalRewardClaimed = false;
                }
                data.players.put(id, file);
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed player records rather than preventing the world from loading.
            }
        }
        if (migrateStory) data.setDirty();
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
            entry.putString("Mode", placement.mode());
            placementList.add(entry);
        });
        tag.put("EvidencePlacements", placementList);

        ListTag mysteryDoorList = new ListTag();
        for (String key : mysteryDoorPositions) {
            int split = key.lastIndexOf("|");
            if (split <= 0) continue;
            CompoundTag entry = new CompoundTag();
            entry.putString("Dimension", key.substring(0, split));
            entry.putLong("Position", Long.parseLong(key.substring(split + 1)));
            mysteryDoorList.add(entry);
        }
        tag.put("MysteryDoors", mysteryDoorList);

        ListTag temporaryDoorStateList = new ListTag();
        temporaryDoorStates.values().forEach(state -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Dimension", state.dimension());
            entry.putLong("Position", state.position());
            entry.putString("Block", state.blockId());
            entry.putBoolean("WasOpen", state.wasOpen());
            temporaryDoorStateList.add(entry);
        });
        tag.put("TemporaryDoorStates", temporaryDoorStateList);

        ListTag mysteryPropList = new ListTag();
        for (String key : mysteryPropPositions) {
            int split = key.lastIndexOf("|");
            if (split <= 0) continue;
            CompoundTag entry = new CompoundTag();
            entry.putString("Dimension", key.substring(0, split));
            entry.putLong("Position", Long.parseLong(key.substring(split + 1)));
            mysteryPropList.add(entry);
        }
        tag.put("MysteryProps", mysteryPropList);

        ListTag physicalPropList = new ListTag();
        physicalMysteryProps.forEach((key, prop) -> {
            int split = key.lastIndexOf("|");
            if (split <= 0) return;
            CompoundTag entry = new CompoundTag();
            entry.putString("Dimension", key.substring(0, split));
            entry.putLong("Position", Long.parseLong(key.substring(split + 1)));
            entry.putString("Block", prop.blockId());
            entry.putBoolean("Restoring", prop.restoring());
            CompoundTag propertyTag = new CompoundTag();
            prop.properties().forEach(propertyTag::putString);
            entry.put("Properties", propertyTag);
            physicalPropList.add(entry);
        });
        tag.put("MysteryPropBlocks", physicalPropList);

        ListTag evidenceFrameList = new ListTag();
        evidenceFrames.forEach((id, frameId) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", id);
            entry.putString("Frame", frameId.toString());
            evidenceFrameList.add(entry);
        });
        tag.put("EvidenceFrames", evidenceFrameList);

        ListTag sceneWaypointList = new ListTag();
        sceneWaypoints.forEach((id, waypoint) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", id);
            entry.putString("Dimension", waypoint.dimension());
            entry.putLong("Position", waypoint.position());
            sceneWaypointList.add(entry);
        });
        tag.put("SceneWaypoints", sceneWaypointList);

        ListTag scenePathList = new ListTag();
        scenePaths.forEach((id, path) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", id);
            ListTag nodes = new ListTag();
            for (ScenePathNode node : path) {
                CompoundTag savedNode = new CompoundTag();
                savedNode.putString("Dimension", node.dimension());
                savedNode.putLong("Position", node.position());
                savedNode.putString("Instruction", node.instruction());
                nodes.add(savedNode);
            }
            entry.put("Nodes", nodes);
            scenePathList.add(entry);
        });
        tag.put("ScenePaths", scenePathList);

        ListTag playerList = new ListTag();
        players.forEach((id, file) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Player", id.toString());
            entry.put("Evidence", stringList(file.evidence));
            entry.put("Interviews", stringList(file.interviews));
            entry.put("EvidenceDeliveries", stringList(file.evidenceDeliveries));
            entry.put("RevealedBuriedCaches", stringList(file.revealedBuriedCaches));
            entry.put("EvidenceConnections", stringList(file.evidenceConnections));
            ListTag chatTranscript = new ListTag();
            file.chatTranscript.forEach(line -> chatTranscript.add(net.minecraft.nbt.StringTag.valueOf(line)));
            entry.put("ChatTranscript", chatTranscript);
            ListTag buriedSearches = new ListTag();
            file.buriedSearches.forEach((evidenceId, searchedPositions) -> {
                CompoundTag search = new CompoundTag();
                search.putString("Id", evidenceId);
                ListTag positions = new ListTag();
                searchedPositions.stream().sorted()
                    .forEach(position -> positions.add(net.minecraft.nbt.LongTag.valueOf(position)));
                search.put("Positions", positions);
                buriedSearches.add(search);
            });
            entry.put("BuriedSearches", buriedSearches);
            if (!file.theory.isBlank()) entry.putString("Theory", file.theory);
            if (!file.theoryExplanation.isBlank()) entry.putString("TheoryExplanation", file.theoryExplanation);
            if (file.finalRewardClaimed) entry.putBoolean("FinalRewardClaimed", true);
            if (file.ftbBypassRestorePending) entry.putBoolean("FtbBypassRestorePending", true);
            if (file.originalInventory != null) {
                entry.put("OriginalInventory", file.originalInventory.copy());
                if (file.originalSelectedSlot >= 0 && file.originalSelectedSlot < 9) {
                    entry.putInt("OriginalSelectedSlot", file.originalSelectedSlot);
                }
            }
            playerList.add(entry);
        });
        tag.put("PlayerFiles", playerList);
        tag.putInt("StoryVersion", STORY_VERSION);
        tag.putBoolean("FinaleRevealed", finaleRevealed);
        if (!solutionName.isBlank()) tag.putString("SolutionName", solutionName);
        if (!finaleText.isBlank()) tag.putString("FinaleText", finaleText);
        return tag;
    }
}
