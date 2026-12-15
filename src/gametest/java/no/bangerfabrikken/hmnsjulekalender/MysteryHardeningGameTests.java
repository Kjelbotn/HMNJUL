package no.bangerfabrikken.hmnsjulekalender;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Runtime tests for world rollback and per-player evidence containers. */
@GameTestHolder(HMNsJulekalender.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MysteryHardeningGameTests {
    private MysteryHardeningGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 100, batch = "evidence_marker_render")
    public static void virtualEvidenceMarkerUsesAStaticRenderedBlockModel(GameTestHelper helper) {
        BlockState marker = VirtualEvidenceService.markerBlockState();
        if (marker.getBlock() != Blocks.BARREL) {
            throw new AssertionError("The virtual evidence marker must use the barrel block.");
        }
        if (marker.getRenderShape() != net.minecraft.world.level.block.RenderShape.MODEL) {
            throw new AssertionError("The virtual evidence marker must use a static model, not a block-entity renderer.");
        }
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty", timeoutTicks = 100, batch = "door_allowlist")
    public static void eitherHalfOfRegisteredVanillaDoorCanBeOpened(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos lower = helper.absolutePos(new BlockPos(2, 1, 2));
        String dimension = helper.getLevel().dimension().location().toString();
        MysterySavedData.get(helper.getLevel()).addMysteryDoor(dimension, lower);
        BlockState doorState = Blocks.OAK_DOOR.defaultBlockState();

        if (!ClaimAccessService.isAllowedMysteryDoor(player, lower, doorState)) {
            throw new AssertionError("The registered lower door half was not allowed.");
        }
        if (!ClaimAccessService.isAllowedMysteryDoor(player, lower.above(), doorState)) {
            throw new AssertionError("The upper half of a registered door was not allowed.");
        }
        if (ClaimAccessService.isAllowedMysteryDoor(
            player, lower.above(2), Blocks.AIR.defaultBlockState())) {
            throw new AssertionError("A block above the door was incorrectly allow-listed.");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "rollback_restore")
    public static void restoresTemporaryTrapdoorState(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        String dimension = level.dimension().location().toString();
        BlockState open = Blocks.OAK_TRAPDOOR.defaultBlockState()
            .setValue(TrapDoorBlock.OPEN, true);
        level.setBlock(pos, open, 3);

        MysterySavedData data = MysterySavedData.get(level);
        if (!data.rememberTemporaryDoorState(dimension, pos,
            "minecraft:oak_trapdoor", false)) {
            throw new AssertionError("Could not persist the initial trapdoor state.");
        }

        int restored = JulModeService.recoverTemporaryWorldChanges(level.getServer());
        BlockState actual = level.getBlockState(pos);
        if (actual.getValue(BlockStateProperties.OPEN)) {
            throw new AssertionError("The trapdoor remained open after rollback.");
        }
        if (restored != 1) {
            throw new AssertionError("Expected one restored block, got " + restored + ".");
        }
        if (data.temporaryDoorStates().containsKey(dimension + "|" + pos.asLong())) {
            throw new AssertionError("The completed rollback journal entry was not cleared.");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "rollback_replace")
    public static void doesNotOverwriteAnAdministratorReplacement(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        String dimension = level.dimension().location().toString();
        level.setBlock(pos, Blocks.OAK_TRAPDOOR.defaultBlockState()
            .setValue(TrapDoorBlock.OPEN, true), 3);

        MysterySavedData data = MysterySavedData.get(level);
        data.rememberTemporaryDoorState(dimension, pos, "minecraft:oak_trapdoor", false);
        level.setBlock(pos, Blocks.GOLD_BLOCK.defaultBlockState(), 3);

        JulModeService.recoverTemporaryWorldChanges(level.getServer());
        if (!level.getBlockState(pos).is(Blocks.GOLD_BLOCK)) {
            throw new AssertionError("Rollback overwrote a block replaced after the journal entry.");
        }
        if (data.temporaryDoorStates().containsKey(dimension + "|" + pos.asLong())) {
            throw new AssertionError("Stale journal entry was not safely discarded.");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "rollback_serialization")
    public static void temporaryDoorJournalSurvivesSavedDataRoundTrip(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        String dimension = level.dimension().location().toString();
        MysterySavedData data = MysterySavedData.get(level);
        data.rememberTemporaryDoorState(dimension, pos, "minecraft:oak_trapdoor", true);

        CompoundTag serialized = data.save(new CompoundTag(), level.registryAccess());
        MysterySavedData reloaded = MysterySavedData.load(serialized, level.registryAccess());
        String key = dimension + "|" + pos.asLong();
        MysterySavedData.TemporaryDoorState restored = reloaded.temporaryDoorStates().get(key);
        if (restored == null || !restored.wasOpen()
            || !restored.blockId().equals("minecraft:oak_trapdoor")) {
            throw new AssertionError("Temporary door state did not survive SavedData serialization.");
        }
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty", timeoutTicks = 100, batch = "ftb_bypass_recovery")
    public static void temporaryFtbBypassRecoverySurvivesSavedDataRoundTrip(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        MysterySavedData data = MysterySavedData.get(helper.getLevel());
        if (!data.markFtbBypassRestorePending(player)) {
            throw new AssertionError("Could not mark the temporary FTB bypass for recovery.");
        }

        CompoundTag serialized = data.save(new CompoundTag(), helper.getLevel().registryAccess());
        MysterySavedData reloaded = MysterySavedData.load(serialized, helper.getLevel().registryAccess());
        if (!reloaded.hasFtbBypassRestorePending(player)) {
            throw new AssertionError("Pending FTB bypass recovery did not survive SavedData serialization.");
        }
        reloaded.resetPlayerProgress(player);
        if (!reloaded.hasFtbBypassRestorePending(player)) {
            throw new AssertionError("A progress reset erased pending FTB bypass recovery.");
        }
        reloaded.clearFtbBypassRestorePending(player);
        if (reloaded.hasFtbBypassRestorePending(player)) {
            throw new AssertionError("Pending FTB bypass recovery was not cleared.");
        }
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty", timeoutTicks = 100, batch = "npc_door_rollback")
    public static void npcOpenedRegisteredDoorIsRestoredAfterSession(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        var level = helper.getLevel();
        level.setBlock(pos, Blocks.OAK_TRAPDOOR.defaultBlockState(), 3);
        MysterySavedData data = MysterySavedData.get(level);
        String dimension = level.dimension().location().toString();
        data.addMysteryDoor(dimension, pos);

        if (!JulModeService.enter(player)) {
            throw new AssertionError("Could not enter mystery mode for NPC door rollback test.");
        }
        if (!ClaimAccessService.openRegisteredDoorForNpc(player, pos)) {
            throw new AssertionError("The NPC could not open its registered trapdoor.");
        }
        if (!level.getBlockState(pos).getValue(TrapDoorBlock.OPEN)) {
            throw new AssertionError("The registered trapdoor did not open.");
        }
        if (!data.temporaryDoorStates().containsKey(dimension + "|" + pos.asLong())) {
            throw new AssertionError("The NPC door opening was not journaled.");
        }

        JulModeService.leave(player);
        if (level.getBlockState(pos).getValue(TrapDoorBlock.OPEN)) {
            throw new AssertionError("The NPC-opened trapdoor remained open after the session.");
        }
        if (data.temporaryDoorStates().containsKey(dimension + "|" + pos.asLong())) {
            throw new AssertionError("The NPC door rollback journal was not cleared.");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "evidence_isolation")
    public static void evidenceContainersAreIndependentAndPickupOnly(GameTestHelper helper) {
        AtomicInteger firstPickup = new AtomicInteger();
        AtomicInteger secondPickup = new AtomicInteger();
        ItemStack document = new ItemStack(Items.WRITTEN_BOOK);

        SimpleContainer first = EvidenceChestService.createContents(document, firstPickup::incrementAndGet);
        SimpleContainer second = EvidenceChestService.createContents(document, secondPickup::incrementAndGet);

        if (first == second || first.getItem(4).isEmpty() || second.getItem(4).isEmpty()) {
            throw new AssertionError("Each investigator must receive an independent evidence container.");
        }
        if (first.canPlaceItem(0, document)) {
            throw new AssertionError("Evidence must not be movable between chest slots.");
        }

        first.removeItem(4, 1);
        if (firstPickup.get() != 1 || secondPickup.get() != 0) {
            throw new AssertionError("Taking one player's document affected the wrong pickup callback.");
        }
        if (second.getItem(4).isEmpty()) {
            throw new AssertionError("One player's pickup removed the other player's evidence.");
        }

        first.setItem(4, ItemStack.EMPTY);
        if (firstPickup.get() != 1) {
            throw new AssertionError("A single evidence pickup must be reported at most once.");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "evidence_close")
    public static void closingWithoutTakingDoesNotCollectEvidence(GameTestHelper helper) {
        AtomicInteger pickupCount = new AtomicInteger();
        SimpleContainer contents = EvidenceChestService.createContents(
            new ItemStack(Items.WRITTEN_BOOK), pickupCount::incrementAndGet);

        // Leaving the container untouched is the same state as closing the menu without pickup.
        if (contents.getItem(4).isEmpty() || pickupCount.get() != 0) {
            throw new AssertionError("An untouched evidence chest must not record a discovery.");
        }
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty", timeoutTicks = 100, batch = "inventory_reconnect")
    public static void restoresInventoryAndSelectedSlotAfterReconnect(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        player.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
        player.getInventory().armor.set(0, new ItemStack(Items.DIAMOND_HELMET));
        player.getInventory().offhand.set(0, new ItemStack(Items.SHIELD));
        player.getInventory().selected = 6;

        if (!JulModeService.enter(player)) {
            throw new AssertionError("Could not enter mystery mode for inventory recovery test.");
        }
        if (!player.getInventory().getItem(0).is(Items.IRON_SHOVEL)) {
            throw new AssertionError("Investigation kit was not installed after the inventory snapshot.");
        }
        if (!MysterySavedData.get(player.serverLevel()).hasOriginalInventory(player)) {
            throw new AssertionError("Inventory recovery snapshot was not retained.");
        }

        // Simulate logout while the temporary kit is active. The snapshot must remain until login.
        JulModeService.disconnect(player);
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (!data.hasOriginalInventory(player)) {
            throw new AssertionError("Disconnect deleted the inventory recovery snapshot.");
        }

        // Simulate the login recovery hook using the same server player fixture.
        JulModeService.recoverInventory(player);
        if (!player.getInventory().getItem(0).is(Items.DIAMOND_SWORD)
            || !player.getInventory().armor.get(0).is(Items.DIAMOND_HELMET)
            || !player.getInventory().offhand.get(0).is(Items.SHIELD)) {
            throw new AssertionError("Original main inventory, armor, or offhand was not restored.");
        }
        if (player.getInventory().selected != 6) {
            throw new AssertionError("The selected hotbar slot was not restored.");
        }
        if (data.hasOriginalInventory(player)) {
            throw new AssertionError("Recovered inventory snapshot was not cleared.");
        }
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty", timeoutTicks = 100, batch = "inventory_full")
    public static void fullInventoryCanStillTakeEvidenceFromChest(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().items.set(slot, new ItemStack(Items.DIAMOND_SWORD));
        }

        AtomicInteger pickupCount = new AtomicInteger();
        SimpleContainer contents = EvidenceChestService.createContents(
            new ItemStack(Items.WRITTEN_BOOK), pickupCount::incrementAndGet);
        ChestMenu menu = new ChestMenu(MenuType.GENERIC_9x1, 1, player.getInventory(), contents, 1);

        ItemStack shiftClickResult = menu.quickMoveStack(player, 4);
        if (!shiftClickResult.isEmpty() || contents.getItem(4).isEmpty() || pickupCount.get() != 0) {
            throw new AssertionError("A full inventory must not consume evidence during a failed shift-click.");
        }

        // A normal click can place the document on the cursor even when all inventory slots are occupied.
        menu.clicked(4, 0, ClickType.PICKUP, player);
        if (menu.getCarried().isEmpty() || !menu.getCarried().is(Items.WRITTEN_BOOK)) {
            throw new AssertionError("The evidence document was not transferred to the cursor.");
        }
        if (pickupCount.get() != 1) {
            throw new AssertionError("Taking the evidence from the chest did not trigger exactly one pickup.");
        }
        helper.succeed();
    }


    @SuppressWarnings("removal")
    @GameTest(template = "empty", timeoutTicks = 100, batch = "story_migration")
    public static void legacyStoryMigrationClearsOldProgressButPreservesInventoryRecovery(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        var level = helper.getLevel();
        CompoundTag legacy = new CompoundTag();

        ListTag placements = new ListTag();
        CompoundTag placement = new CompoundTag();
        placement.putString("Id", "hms_logg");
        placement.putString("Dimension", level.dimension().location().toString());
        placement.putLong("Position", new BlockPos(1, 1, 1).asLong());
        placement.putString("Mode", "surface");
        placements.add(placement);
        legacy.put("EvidencePlacements", placements);

        ListTag doors = new ListTag();
        CompoundTag door = new CompoundTag();
        door.putString("Dimension", level.dimension().location().toString());
        door.putLong("Position", new BlockPos(2, 1, 2).asLong());
        doors.add(door);
        legacy.put("MysteryDoors", doors);

        ListTag temporaryDoors = new ListTag();
        CompoundTag temporaryDoor = new CompoundTag();
        temporaryDoor.putString("Dimension", level.dimension().location().toString());
        temporaryDoor.putString("Block", "minecraft:oak_trapdoor");
        temporaryDoor.putLong("Position", new BlockPos(3, 1, 3).asLong());
        temporaryDoor.putBoolean("WasOpen", true);
        temporaryDoors.add(temporaryDoor);
        legacy.put("TemporaryDoorStates", temporaryDoors);

        ListTag props = new ListTag();
        CompoundTag prop = new CompoundTag();
        prop.putString("Dimension", level.dimension().location().toString());
        prop.putLong("Position", new BlockPos(4, 1, 4).asLong());
        props.add(prop);
        legacy.put("MysteryProps", props);

        legacy.putBoolean("FinaleRevealed", true);
        legacy.putString("SolutionName", "OldStoryCulprit");
        legacy.putString("FinaleText", "Old fake-death explanation.");

        ListTag playerFiles = new ListTag();
        CompoundTag playerFile = new CompoundTag();
        playerFile.putString("Player", player.getUUID().toString());
        ListTag evidence = new ListTag();
        evidence.add(net.minecraft.nbt.StringTag.valueOf("hms_logg"));
        evidence.add(net.minecraft.nbt.StringTag.valueOf("vaktliste"));
        playerFile.put("Evidence", evidence);
        ListTag interviews = new ListTag();
        interviews.add(net.minecraft.nbt.StringTag.valueOf("proximozz_topic_0"));
        playerFile.put("Interviews", interviews);
        ListTag deliveries = new ListTag();
        deliveries.add(net.minecraft.nbt.StringTag.valueOf("nerdomega:hms_logg"));
        playerFile.put("EvidenceDeliveries", deliveries);
        ListTag chatTranscript = new ListTag();
        chatTranscript.add(net.minecraft.nbt.StringTag.valueOf("§8[OLD NPC] §fRetired story line"));
        playerFile.put("ChatTranscript", chatTranscript);
        playerFile.put("OriginalInventory", new ListTag());
        playerFile.putInt("OriginalSelectedSlot", 3);
        playerFiles.add(playerFile);
        legacy.put("PlayerFiles", playerFiles);

        MysterySavedData migrated = MysterySavedData.load(legacy, level.registryAccess());
        if (!migrated.evidencePlacements().isEmpty()) {
            throw new AssertionError("Legacy clue placements must be cleared for the new story.");
        }
        if (migrated.isFinaleRevealed() || !migrated.solutionName().isBlank()
            || !migrated.finaleText().isBlank()) {
            throw new AssertionError("The old finale must not remain revealed after story migration.");
        }
        if (migrated.mysteryPropCount() != 1 || migrated.temporaryDoorStates().isEmpty()) {
            throw new AssertionError("World props and in-progress door recovery must survive migration.");
        }
        if (!migrated.evidenceFor(player).isEmpty()
            || !migrated.evidenceDeliveriesFor(player).isEmpty()
            || !migrated.interviewsFor(player).isEmpty()
            || !migrated.chatTranscriptFor(player).isEmpty()) {
            throw new AssertionError("Old player progress and dialogue choices must be reset.");
        }
        if (!migrated.hasOriginalInventory(player)) {
            throw new AssertionError("Inventory recovery data must survive story migration.");
        }
        helper.succeed();
    }



    @SuppressWarnings("removal")
    @GameTest(template = "empty", timeoutTicks = 100, batch = "chat_transcript")
    public static void playerChatTranscriptSurvivesSavedDataRoundTrip(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        var level = helper.getLevel();
        MysterySavedData data = MysterySavedData.get(level);
        data.recordChatLine(player, "§8[NERDOMEGA] §fDette er et lagret samtalespor.");
        CompoundTag serialized = data.save(new CompoundTag(), level.registryAccess());
        MysterySavedData reloaded = MysterySavedData.load(serialized, level.registryAccess());
        if (!reloaded.chatTranscriptFor(player).contains(
            "§8[NERDOMEGA] §fDette er et lagret samtalespor.")) {
            throw new AssertionError("The player's NPC conversation transcript was not saved.");
        }
        helper.succeed();
    }



    @SuppressWarnings("removal")
    @GameTest(template = "empty", timeoutTicks = 100, batch = "story_progression")
    public static void tenClueInvestigationUnlocksInTheIntendedOrder(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        if (!JulModeService.enter(player)) {
            throw new AssertionError("Could not start the mystery for progression test.");
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());

        String[] clues = {
            "hms_logg", "cell_report", "vitne_notat", "skisse", "leveranse",
            "sjopiratskip_manifest", "casino_regnskap", "clockwork_note",
            "operator_ledger", "melding"
        };
        if (!VirtualEvidenceService.isAvailableFor(player, clues[0])) {
            throw new AssertionError("The crime-scene log must be the first available clue.");
        }
        for (int i = 1; i < clues.length; i++) {
            if (VirtualEvidenceService.isAvailableFor(player, clues[i])) {
                throw new AssertionError("Clue unlocked too early: " + clues[i]);
            }
        }

        data.collectEvidence(player, "hms_logg");
        data.recordEvidenceDelivery(player, "nerdomega", "hms_logg");
        assertOnlyNextClueAvailable(player, clues, 1);

        data.collectEvidence(player, "cell_report");
        data.recordEvidenceDelivery(player, "proximozz", "cell_report");
        assertOnlyNextClueAvailable(player, clues, 2);

        data.collectEvidence(player, "vitne_notat");
        data.recordEvidenceDelivery(player, "lfpsas", "vitne_notat");
        if (VirtualEvidenceService.isAvailableFor(player, "skisse")) {
            throw new AssertionError("The service-corridor sketch must wait for the log/witness link.");
        }
        data.recordEvidenceConnection(player, "hms_logg", "vitne_notat");
        assertOnlyNextClueAvailable(player, clues, 3);

        data.collectEvidence(player, "skisse");
        data.recordEvidenceDelivery(player, "xapham", "skisse");
        assertOnlyNextClueAvailable(player, clues, 4);

        data.collectEvidence(player, "leveranse");
        data.recordEvidenceDelivery(player, "xapham", "leveranse");
        assertOnlyNextClueAvailable(player, clues, 5);

        data.collectEvidence(player, "sjopiratskip_manifest");
        data.recordEvidenceDelivery(player, "proximozz", "sjopiratskip_manifest");
        if (VirtualEvidenceService.isAvailableFor(player, "casino_regnskap")) {
            throw new AssertionError("The casino ledger must wait for the package link.");
        }
        data.recordEvidenceConnection(player, "leveranse", "sjopiratskip_manifest");
        assertOnlyNextClueAvailable(player, clues, 6);

        data.collectEvidence(player, "casino_regnskap");
        data.recordEvidenceDelivery(player, "nerdomega", "casino_regnskap");
        if (VirtualEvidenceService.isAvailableFor(player, "clockwork_note")) {
            throw new AssertionError("The clock calibration note must wait for the payment link.");
        }
        data.recordEvidenceConnection(player, "sjopiratskip_manifest", "casino_regnskap");
        assertOnlyNextClueAvailable(player, clues, 7);

        data.collectEvidence(player, "clockwork_note");
        data.recordEvidenceDelivery(player, "nerdomega", "clockwork_note");
        if (VirtualEvidenceService.isAvailableFor(player, "operator_ledger")) {
            throw new AssertionError("The operator ledger must wait for the log/clock link.");
        }
        data.recordEvidenceConnection(player, "hms_logg", "clockwork_note");
        assertOnlyNextClueAvailable(player, clues, 8);

        data.collectEvidence(player, "operator_ledger");
        data.recordEvidenceDelivery(player, "hms", "operator_ledger");
        if (VirtualEvidenceService.isAvailableFor(player, "melding")) {
            throw new AssertionError("The final message must wait for the key/clock link.");
        }
        data.recordEvidenceConnection(player, "clockwork_note", "operator_ledger");
        assertOnlyNextClueAvailable(player, clues, 9);

        data.collectEvidence(player, "melding");
        data.recordEvidenceDelivery(player, "hms", "melding");
        if (!EasyNpcIntegration.isInvestigationComplete(player)) {
            throw new AssertionError("All ten clues, deliveries, and five links should complete the investigation.");
        }
        JulModeService.leave(player);
        helper.succeed();
    }

    private static void assertOnlyNextClueAvailable(ServerPlayer player, String[] clues, int nextIndex) {
        for (int i = 0; i < clues.length; i++) {
            boolean available = !MysterySavedData.get(player.serverLevel()).hasEvidence(player, clues[i])
                && VirtualEvidenceService.isAvailableFor(player, clues[i]);
            if (available != (i == nextIndex)) {
                throw new AssertionError("Unexpected availability for " + clues[i]
                    + " while expecting index " + nextIndex + ".");
            }
        }
    }


}
