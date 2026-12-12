package no.bangerfabrikken.hmnsjulekalender;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@Mod(HMNsJulekalender.MOD_ID)
public final class HMNsJulekalender {
    public static final String MOD_ID = "hmns_julekalender";
    public HMNsJulekalender(IEventBus modBus) {}

    @EventBusSubscriber(modid = MOD_ID)
    public static final class Events {
        @SubscribeEvent
        public static void registerCommands(RegisterCommandsEvent event) {
            JulCommands.register(event.getDispatcher());
        }
    }
}
