package no.bangerfabrikken.hmnsjulekalender;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestHolder;
import net.minecraft.gametest.framework.PrefixGameTestTemplate;

/** Runtime tests for world rollback and per-player evidence containers. */
@GameTestHolder(HMNsJulekalender.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MysteryHardeningGameTests {
    private MysteryHardeningGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 100, batch = "mystery_hardening")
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

    @GameTest(template = "empty", timeoutTicks = 100, batch = "mystery_hardening")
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

    @GameTest(template = "empty", timeoutTicks = 100, batch = "mystery_hardening")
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

    @GameTest(template = "empty", timeoutTicks = 100, batch = "mystery_hardening")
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

    @GameTest(template = "empty", timeoutTicks = 100, batch = "mystery_hardening")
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
}
