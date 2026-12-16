package no.bangerfabrikken.hmnsjulekalender;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Tracks mystery sessions and protects player inventory and temporary world changes. */
public final class JulModeService {
    private static final Set<UUID> ACTIVE_PLAYERS = ConcurrentHashMap.newKeySet();
    private static final Set<String> SESSION_DOOR_KEYS = ConcurrentHashMap.newKeySet();

    private JulModeService() {}

    public static boolean enter(ServerPlayer player) {
        if (player == null || ACTIVE_PLAYERS.contains(player.getUUID())) return false;

        if (ACTIVE_PLAYERS.isEmpty()) {
            SESSION_DOOR_KEYS.clear();
            recoverTemporaryWorldChanges(player.getServer());
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());

        // Recover a leftover snapshot before starting a new session. Never clear an
        // inventory unless a fresh, durable snapshot has been stored successfully.
        if (data.hasOriginalInventory(player)) {
            restoreInventory(player);
            if (data.hasOriginalInventory(player)) return false;
        }

        ListTag snapshot = player.getInventory().save(new ListTag());
        if (!data.storeOriginalInventory(player, snapshot)) return false;
        // Flush the recovery record before replacing the live inventory.
        player.getServer().overworld().getDataStorage().save();

        ACTIVE_PLAYERS.add(player.getUUID());
        player.getInventory().clearContent();
        ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
        shovel.set(DataComponents.CUSTOM_NAME, Component.literal("§6Etterforskerens spade"));
        player.getInventory().add(shovel);

        // Evidence progress is durable, but the temporary investigation inventory is
        // intentionally discarded on /jul leave. Re-create every collected document
        // from the saved case file whenever the player starts a new session.
        int restoredDocuments = 0;
        for (EvidenceCatalog.Evidence evidence : EvidenceCatalog.storyEvidence()) {
            if (!data.hasEvidence(player, evidence.id())) continue;
            ItemStack document = EvidenceBookService.createBook(evidence.id());
            if (document.isEmpty()) continue;
            if (!player.getInventory().add(document)) player.drop(document, false);
            restoredDocuments++;
        }
        if (restoredDocuments > 0) {
            final int documentCount = restoredDocuments;
            player.displayClientMessage(Component.literal(
                "§6§lSAKSMAPPEN §8» §f" + documentCount
                    + " tidligere funnet(e) dokument(er) er lagt tilbake i inventaret ditt."),
                false);
        }

        MysteryPropService.sync(player, true);
        return true;
    }

    public static boolean leave(ServerPlayer player) {
        if (player == null) return false;
        boolean wasActive = ACTIVE_PLAYERS.remove(player.getUUID());
        NPCSceneService.cancel(player);
        MysteryChatSceneService.cancel(player);
        ClaimAccessService.leave(player);
        restoreInventory(player);
        MysteryPropService.sync(player, true);
        ObjectiveHudService.clear(player);

        // Mystery doors are the only registered world objects whose real block state
        // changes during play. Restore their original open/closed state after the last
        // investigator leaves; the journal survives a crash and is retried on login.
        if (ACTIVE_PLAYERS.isEmpty()) {
            SESSION_DOOR_KEYS.clear();
            recoverTemporaryWorldChanges(player.getServer());
        }
        return wasActive;
    }

    /**
     * Disconnect is different from an in-game leave: PlayerLoggedOutEvent can run
     * after the player has been removed from PlayerList. Keep the durable inventory
     * snapshot intact and restore it on the next login, when saveAll() includes them.
     */
    public static void disconnect(ServerPlayer player) {
        if (player == null) return;
        ACTIVE_PLAYERS.remove(player.getUUID());
        NPCSceneService.cancel(player);
        MysteryChatSceneService.cancel(player);
        ClaimAccessService.onDisconnect(player);
        if (ACTIVE_PLAYERS.isEmpty()) {
            SESSION_DOOR_KEYS.clear();
            recoverTemporaryWorldChanges(player.getServer());
        }
    }

    /** Reissues the temporary investigation tool after vanilla respawn. */
    public static void onRespawn(ServerPlayer player) {
        if (player == null || !isActive(player)) return;

        boolean hasShovel = player.getInventory().items.stream()
            .anyMatch(stack -> stack.is(Items.IRON_SHOVEL));
        if (!hasShovel) {
            ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
            shovel.set(DataComponents.CUSTOM_NAME, Component.literal("§6Etterforskerens spade"));
            if (!player.getInventory().add(shovel)) player.drop(shovel, false);
        }

        player.getInventory().setChanged();
        VirtualEvidenceService.sync(player, true);
        MysteryPropService.sync(player, true);
    }

    public static void recoverInventory(ServerPlayer player) {
        if (player != null && MysterySavedData.get(player.serverLevel()).hasOriginalInventory(player)) {
            restoreInventory(player);
        }
    }

    private static void restoreInventory(ServerPlayer player) {
        if (player == null) return;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        ListTag snapshot = data.originalInventory(player);
        if (snapshot == null) return;

        player.getInventory().clearContent();
        player.getInventory().load(snapshot);
        int selectedSlot = data.originalSelectedSlot(player);
        if (selectedSlot >= 0 && selectedSlot < 9) player.getInventory().selected = selectedSlot;
        player.getInventory().setChanged();
        // Persist the restored player inventory before deleting its recovery snapshot.
        player.getServer().getPlayerList().saveAll();
        data.clearOriginalInventory(player);
        player.getServer().overworld().getDataStorage().save();
    }

    /**
     * Restores saved mystery-door states only in already loaded chunks. Unloaded
     * locations remain journaled and are retried during later idle player ticks.
     */
    public static void markTemporaryDoorTouched(String dimension, net.minecraft.core.BlockPos position) {
        if (dimension != null && position != null) {
            SESSION_DOOR_KEYS.add(dimension + "|" + position.asLong());
        }
    }

    public static int recoverTemporaryWorldChanges(MinecraftServer server) {
        if (server == null) return 0;
        MysterySavedData data = MysterySavedData.get(server.overworld());
        int restored = 0;
        java.util.List<MysterySavedData.TemporaryDoorState> completedJournalEntries = new java.util.ArrayList<>();
        java.util.Set<ServerLevel> changedLevels = new java.util.LinkedHashSet<>();

        for (MysterySavedData.TemporaryDoorState saved : data.temporaryDoorStates().values()) {
            String stateKey = saved.dimension() + "|" + saved.position();
            if (SESSION_DOOR_KEYS.contains(stateKey)) continue;
            ServerLevel matchingLevel = null;
            for (ServerLevel level : server.getAllLevels()) {
                if (level.dimension().location().toString().equals(saved.dimension())) {
                    matchingLevel = level;
                    break;
                }
            }
            if (matchingLevel == null) continue;

            var pos = saved.blockPos();
            if (!matchingLevel.hasChunkAt(pos)) continue;

            BlockState current = matchingLevel.getBlockState(pos);
            String currentBlockId = BuiltInRegistries.BLOCK.getKey(current.getBlock()).toString();
            if (currentBlockId.equals(saved.blockId())
                && current.hasProperty(BlockStateProperties.OPEN)) {
                BlockState original = current.setValue(BlockStateProperties.OPEN, saved.wasOpen());
                if (!original.equals(current)) {
                    matchingLevel.setBlock(pos, original, 3);
                    changedLevels.add(matchingLevel);
                    restored++;
                }
            }

            // Do not overwrite a block an administrator has since replaced. The
            // journal entry is only consumed after its location is safely loaded.
            completedJournalEntries.add(saved);
        }

        // Flush restored chunks before deleting their rollback records. If the server
        // crashes during the save, the original-state journal remains available.
        for (ServerLevel level : changedLevels) level.getChunkSource().save(true);
        for (MysterySavedData.TemporaryDoorState saved : completedJournalEntries) {
            data.removeTemporaryDoorState(saved.dimension(), saved.blockPos());
        }
        if (!completedJournalEntries.isEmpty()) {
            server.overworld().getDataStorage().save();
        }
        return restored;
    }

    public static boolean isActive(ServerPlayer player) {
        return player != null && ACTIVE_PLAYERS.contains(player.getUUID());
    }

    public static void clear() {
        ACTIVE_PLAYERS.clear();
        SESSION_DOOR_KEYS.clear();
    }
}
