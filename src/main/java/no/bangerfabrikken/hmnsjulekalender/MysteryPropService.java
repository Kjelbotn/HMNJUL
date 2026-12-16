package no.bangerfabrikken.hmnsjulekalender;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Player-specific visibility for registered mystery scenery.
 *
 * <p>New physical-looking props store their complete block state, then remove the real
 * block from the shared server world. Active investigators receive a client-only block
 * overlay; everyone else receives air. This avoids invisible server-side walls for
 * players who are not in the mystery. Block entities and fluid blocks are not supported.
 *
 * <p>Older non-colliding props remain readable from the legacy SavedData list.
 */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class MysteryPropService {
    private static final double SHOW_DISTANCE_SQR = 256.0D * 256.0D;
    private static final double MAX_REMOVE_DISTANCE_SQR = 8.0D * 8.0D;
    private static final Map<UUID, Map<String, BlockState>> LAST_SENT = new HashMap<>();

    private MysteryPropService() {}

    public static int add(net.minecraft.commands.CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Stå i spillet og marker et område med prop-wanden."));
            return 0;
        }
        BlockPos[] selection = MysteryPropWandEvents.selection(player);
        if (selection != null) {
            return addRegion(source, player, selection[0], selection[1]);
        }

            source.sendFailure(Component.literal("Stå i spillet og se direkte på blokken du vil bruke som prop."));
            return 0;
        }

        var hit = player.pick(8.0D, 0.0F, false);
        if (!(hit instanceof net.minecraft.world.phys.BlockHitResult blockHit)
            || hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            source.sendFailure(Component.literal("Se direkte på en eksisterende blokk innen åtte blokker."));
            return 0;
        }

        ServerLevel level = player.serverLevel();
        BlockPos pos = blockHit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || level.getBlockEntity(pos) != null || !state.getFluidState().isEmpty()) {
            source.sendFailure(Component.literal(
                "Denne blokken kan ikke brukes som prop. Velg en vanlig blokk uten block entity eller væske, "
                    + "for eksempel stein, murstein, treverk eller bokhylle."));
            return 0;
        }

        String dimension = level.dimension().location().toString();
        MysterySavedData data = MysterySavedData.get(level);
        if (data.mysteryPropsIn(dimension).contains(pos)) {
            source.sendFailure(Component.literal("Denne posisjonen er allerede registrert som mysteriprop."));
            return 0;
        }
        if (data.evidencePlacements().values().stream().anyMatch(p ->
            p.dimension().equals(dimension)
                && (p.anchor().equals(pos) || p.displayPosition().equals(pos)))) {
            source.sendFailure(Component.literal("Denne blokken er allerede brukt av et bevis. Velg en annen posisjon."));
            return 0;
        }

        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        Map<String, String> properties = serializeProperties(state);
        if (!data.addMysteryProp(dimension, pos, blockId, properties)) {
            source.sendFailure(Component.literal("Kunne ikke registrere denne blokken som mysteriprop."));
            return 0;
        }

        // Save the original block state before removing the shared-world block. If the
        // server stops between these operations, sync() completes the removal safely.
        savePersistentData(level);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        level.getChunkSource().save(true);
        refreshAll(source.getServer().getPlayerList().getPlayers());

        source.sendSuccess(() -> Component.literal(
            "§aRegistrerte " + state.getBlock().getName().getString()
                + " som fysisk utseende prop ved " + pos.getX() + " " + pos.getY() + " " + pos.getZ()
                + ". Blokkmodellen vises bare for spillere med aktiv /jul."), false);
        source.sendSuccess(() -> Component.literal(
            "§7Props er scenografi: de har lokal klientkollisjon, men ingen serverkollisjon, block entity, "
                + "inventar eller redstone-funksjon. Ikke bruk dem som gulv eller nødvendige spillmekanismer."), false);
        return 1;
    }

    private static final int MAX_REGION_BLOCKS = 8192;

    private static int addRegion(net.minecraft.commands.CommandSourceStack source, ServerPlayer player,
                                 BlockPos first, BlockPos second) {
        ServerLevel level = player.serverLevel();
        int minX = Math.min(first.getX(), second.getX());
        int minY = Math.min(first.getY(), second.getY());
        int minZ = Math.min(first.getZ(), second.getZ());
        int maxX = Math.max(first.getX(), second.getX());
        int maxY = Math.max(first.getY(), second.getY());
        int maxZ = Math.max(first.getZ(), second.getZ());
        long volume = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        if (volume > MAX_REGION_BLOCKS) {
            source.sendFailure(Component.literal("Området er for stort (" + volume
                + " blokker). Maksgrensen er " + MAX_REGION_BLOCKS + ". Marker et mindre område."));
            return 0;
        }

        String dimension = level.dimension().location().toString();
        MysterySavedData data = MysterySavedData.get(level);
        java.util.Map<BlockPos, BlockState> accepted = new java.util.LinkedHashMap<>();
        int skippedAir = 0, skippedProtected = 0, skippedExisting = 0;
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!level.hasChunkAt(pos)) {
                        skippedProtected++;
                        continue;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) {
                        skippedAir++;
                        continue;
                    }
                    if (level.getBlockEntity(pos) != null || !state.getFluidState().isEmpty()
                        || data.evidencePlacements().values().stream().anyMatch(p ->
                            p.dimension().equals(dimension)
                                && (p.anchor().equals(pos) || p.displayPosition().equals(pos)))) {
                        skippedProtected++;
                        continue;
                    }
                    if (data.mysteryPropsIn(dimension).contains(pos)) {
                        skippedExisting++;
                        continue;
                    }
                    accepted.put(pos.immutable(), state);
                }
            }
        }
        if (accepted.isEmpty()) {
            source.sendFailure(Component.literal("Fant ingen gyldige blokker i markeringen. Ingen endringer ble gjort."));
            return 0;
        }

        // Persist every original state before touching the shared world. The existing
        // recovery journal can then safely finish the operation after an unexpected stop.
        int recorded = 0;
        for (var entry : accepted.entrySet()) {
            BlockState state = entry.getValue();
            String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
            if (data.addMysteryProp(dimension, entry.getKey(), blockId, serializeProperties(state))) {
                recorded++;
            }
        }
        if (recorded == 0) {
            source.sendFailure(Component.literal("Ingen blokker kunne registreres."));
            return 0;
        }
        savePersistentData(level);
        for (BlockPos pos : accepted.keySet()) {
            if (data.mysteryPropsIn(dimension).contains(pos)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        level.getChunkSource().save(true);
        refreshAll(source.getServer().getPlayerList().getPlayers());
        MysteryPropWandEvents.clear(player);

        final int added = recorded;
        final int air = skippedAir, protectedCount = skippedProtected, existing = skippedExisting;
        source.sendSuccess(() -> Component.literal("§aRegistrerte §f" + added
            + " §ablokker som props i området " + minX + " " + minY + " " + minZ
            + " → " + maxX + " " + maxY + " " + maxZ + "."), false);
        source.sendSuccess(() -> Component.literal("§7Hoppet over: " + air + " luft, "
            + protectedCount + " beskyttede/ugyldige og " + existing + " allerede registrerte blokker."), false);
        source.sendSuccess(() -> Component.literal("§7Props er scenografi uten serverkollisjon, block entities, inventar eller redstone-funksjon."), false);
        return added;
    }

    public static int remove(net.minecraft.commands.CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Stå i spillet og se på prop-blokken du vil fjerne."));
            return 0;
        }
        String dimension = player.serverLevel().dimension().location().toString();
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        BlockPos pos = findLookedAtProp(player, data, dimension);
        if (pos == null) {
            source.sendFailure(Component.literal(
                "Se direkte på en registrert prop innen åtte blokker. Props kan velges selv om den delte verdenen har luft på stedet."));
            return 0;
        }

        ServerLevel level = player.serverLevel();
        MysterySavedData.StoredMysteryProp stored = data.mysteryPropState(dimension, pos);
        if (stored != null) {
            BlockState restoreState = resolve(stored);
            if (restoreState == null) {
                source.sendFailure(Component.literal(
                    "Den opprinnelige blokktypen finnes ikke lenger. Prop-registreringen er beholdt for å unngå tap av data."));
                return 0;
            }
            BlockState actual = level.getBlockState(pos);
            if (!actual.isAir() && !actual.equals(restoreState)) {
                source.sendFailure(Component.literal(
                    "Det står allerede en annen blokk på denne posisjonen. Prop-en ble ikke fjernet, og den nye blokken ble ikke overskrevet."));
                return 0;
            }

            data.setMysteryPropRestoring(dimension, pos, true);
            savePersistentData(level);
            if (actual.isAir()) {
                level.setBlock(pos, restoreState, 3);
                level.getChunkSource().save(true);
            }
        }

        if (!data.removeMysteryProp(dimension, pos)) {
            source.sendFailure(Component.literal("Denne blokken er ikke lenger registrert som mysteriprop."));
            return 0;
        }
        savePersistentData(level);
        refreshAll(source.getServer().getPlayerList().getPlayers());
        source.sendSuccess(() -> Component.literal(
            "§aFjernet prop-registreringen ved " + pos.getX() + " " + pos.getY() + " " + pos.getZ()
                + ". Den opprinnelige blokken er gjenopprettet i den delte verdenen."), false);
        return 1;
    }

    /** Finds the nearest registered prop intersected by the administrator's look ray. */
    private static BlockPos findLookedAtProp(
        ServerPlayer player, MysterySavedData data, String dimension) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(8.0D));
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;

        for (BlockPos pos : data.mysteryPropsIn(dimension)) {
            if (!player.serverLevel().hasChunkAt(pos)) continue;
            AABB box = new AABB(
                pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1.0D, pos.getY() + 1.0D, pos.getZ() + 1.0D);
            Optional<Vec3> intersection = box.clip(start, end);
            if (intersection.isEmpty()) continue;
            double distance = start.distanceToSqr(intersection.get());
            if (distance <= MAX_REMOVE_DISTANCE_SQR && distance < bestDistance) {
                best = pos.immutable();
                bestDistance = distance;
            }
        }
        return best;
    }

    private static Map<String, String> serializeProperties(BlockState state) {
        Map<String, String> properties = new HashMap<>();
        for (Map.Entry<Property<?>, Comparable<?>> entry : state.getValues().entrySet()) {
            properties.put(entry.getKey().getName(), propertyValue(entry.getKey(), entry.getValue()));
        }
        return Map.copyOf(properties);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static String propertyValue(Property property, Comparable value) {
        return property.getName(value);
    }

    private static BlockState resolve(MysterySavedData.StoredMysteryProp stored) {
        ResourceLocation id = ResourceLocation.tryParse(stored.blockId());
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) return null;
        BlockState state = BuiltInRegistries.BLOCK.get(id).defaultBlockState();
        for (Map.Entry<String, String> entry : stored.properties().entrySet()) {
            Property<?> property = state.getBlock().getStateDefinition().getProperty(entry.getKey());
            if (property != null) state = applyProperty(state, property, entry.getValue());
        }
        return state;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static BlockState applyProperty(BlockState state, Property property, String encodedValue) {
        Optional value = property.getValue(encodedValue);
        return value.isPresent()
            ? state.setValue(property, (Comparable) value.get())
            : state;
    }

    private static void savePersistentData(ServerLevel level) {
        level.getServer().overworld().getDataStorage().save();
    }

    public static int list(net.minecraft.commands.CommandSourceStack source) {
        MysterySavedData data = MysterySavedData.get(source.getLevel());
        int count = 0;
        source.sendSuccess(() -> Component.literal("§6§lREGISTRERTE MYSTERIPROPS"), false);
        for (ServerLevel level : source.getServer().getAllLevels()) {
            String dimension = level.dimension().location().toString();
            for (BlockPos pos : data.mysteryPropsIn(dimension)) {
                count++;
                BlockPos shown = pos.immutable();
                MysterySavedData.StoredMysteryProp stored = data.mysteryPropState(dimension, shown);
                String block = stored == null
                    ? level.getBlockState(shown).getBlock().getName().getString()
                    : stored.blockId();
                String kind = stored == null ? "§8[LEGACY]" : "§6[FYSISK PROP]";
                source.sendSuccess(() -> Component.literal(kind + " §f" + block + " §8— §7"
                    + dimension + " " + shown.getX() + " " + shown.getY() + " " + shown.getZ()), false);
            }
        }
        final int total = count;
        source.sendSuccess(() -> Component.literal("§7Totalt: §f" + total
            + " §7props. De vises bare for spillere med aktiv /jul. Fjern med §f/jul admin prop remove§7 mens du ser på prop-en."), false);
        return 1;
    }

    public static void sync(ServerPlayer player, boolean force) {
        if (player == null) return;
        ServerLevel level = player.serverLevel();
        String dimension = level.dimension().location().toString();
        MysterySavedData data = MysterySavedData.get(level);
        boolean active = JulModeService.isActive(player);
        Map<String, BlockState> desired = new HashMap<>();
        boolean worldChanged = false;
        boolean dataChanged = false;

        for (BlockPos pos : data.mysteryPropsIn(dimension)) {
            if (!level.hasChunkAt(pos)
                || player.blockPosition().distSqr(pos) > SHOW_DISTANCE_SQR) continue;

            MysterySavedData.StoredMysteryProp stored = data.mysteryPropState(dimension, pos);
            BlockState propState;
            if (stored != null) {
                propState = resolve(stored);
                if (propState == null) continue;

                BlockState actual = level.getBlockState(pos);
                if (stored.restoring()) {
                    // Finish a prop removal interrupted by a server stop.
                    if (actual.isAir()) {
                        level.setBlock(pos, propState, 3);
                        worldChanged = true;
                    }
                    data.removeMysteryProp(dimension, pos);
                    dataChanged = true;
                    continue;
                }

                if (!actual.isAir()) {
                    if (actual.equals(propState) && level.getBlockEntity(pos) == null) {
                        // Finish an add interrupted after SavedData was committed but before
                        // the shared-world block was cleared.
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                        worldChanged = true;
                    } else {
                        // An administrator or another mod placed a different block here.
                        // Preserve it and stop hiding that location.
                        continue;
                    }
                }
            } else {
                // Compatibility path for legacy props from versions 1.0.02 and earlier.
                propState = level.getBlockState(pos);
                if (propState.isAir() || level.getBlockEntity(pos) != null) continue;
            }

            desired.put(key(dimension, pos), active ? propState : Blocks.AIR.defaultBlockState());
        }

        if (worldChanged) level.getChunkSource().save(true);
        if (dataChanged) savePersistentData(level);

        Map<String, BlockState> sent = LAST_SENT.computeIfAbsent(player.getUUID(), ignored -> new HashMap<>());
        for (String oldKey : Set.copyOf(sent.keySet())) {
            if (desired.containsKey(oldKey)) continue;
            sendActualIfLoaded(player, oldKey);
            sent.remove(oldKey);
        }

        // Chunk data can overwrite a client-only prop overlay when a chunk is reloaded.
        // Reassert the correct state periodically, even when LAST_SENT still matches.
        boolean refresh = force || player.tickCount % 40 == 0;
        for (Map.Entry<String, BlockState> entry : desired.entrySet()) {
            BlockState previous = sent.get(entry.getKey());
            if (refresh || previous == null || !previous.equals(entry.getValue())) {
                BlockPos pos = positionFromKey(entry.getKey());
                player.connection.send(new ClientboundBlockUpdatePacket(pos, entry.getValue()));
                sent.put(entry.getKey(), entry.getValue());
            }
        }
        if (sent.isEmpty()) LAST_SENT.remove(player.getUUID());
    }

    private static String key(String dimension, BlockPos pos) {
        return dimension + "|" + pos.asLong();
    }

    private static BlockPos positionFromKey(String key) {
        int split = key.lastIndexOf('|');
        return BlockPos.of(Long.parseLong(key.substring(split + 1)));
    }

    private static void sendActualIfLoaded(ServerPlayer player, String key) {
        int split = key.lastIndexOf('|');
        String dimension = key.substring(0, split);
        if (!player.serverLevel().dimension().location().toString().equals(dimension)) return;
        BlockPos pos = BlockPos.of(Long.parseLong(key.substring(split + 1)));
        ServerLevel level = player.serverLevel();
        if (level.hasChunkAt(pos)) {
            player.connection.send(new ClientboundBlockUpdatePacket(pos, level.getBlockState(pos)));
        }
    }

    public static void refreshAll(Iterable<ServerPlayer> players) {
        for (ServerPlayer player : players) sync(player, true);
    }

    public static void forget(ServerPlayer player) {
        if (player != null) LAST_SENT.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 5 != 0) return;
        sync(player, false);
    }
}