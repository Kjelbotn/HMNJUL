package no.bangerfabrikken.hmnsjulekalender;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@Mod(HMNsJulekalender.MOD_ID)
public final class HMNsJulekalender {
    public static final String MOD_ID = "hmns_julekalender";
    public static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    public HMNsJulekalender(IEventBus modBus) {
        EasyNpcIntegration.register();
    }

    @EventBusSubscriber(modid = MOD_ID)
    public static final class Events {
        @SubscribeEvent
        public static void registerCommands(RegisterCommandsEvent event) {
            JulCommands.register(event.getDispatcher());
        }

        @SubscribeEvent
        public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                ClaimAccessService.recoverTemporaryBypass(player);
                JulModeService.recoverTemporaryWorldChanges(player.getServer());
                JulModeService.recoverInventory(player);
                MysteryService.grantFinalReward(player);
                VirtualEvidenceService.sync(player, true);
                MysteryPropService.sync(player, true);
            }
        }

        @SubscribeEvent
        public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                JulModeService.onRespawn(player);
            }
        }

        @SubscribeEvent
        public static void recoverPendingWorldChanges(PlayerTickEvent.Post event) {
            if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
            // Also retry entries left in chunks that were unloaded when the previous
            // session ended. JulModeService skips doors already touched this session.
            JulModeService.recoverTemporaryWorldChanges(player.getServer());
        }

        @SubscribeEvent
        public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                JulModeService.disconnect(player);
                VirtualEvidenceService.forget(player);
                MysteryPropService.forget(player);
            }
        }
    }
}
