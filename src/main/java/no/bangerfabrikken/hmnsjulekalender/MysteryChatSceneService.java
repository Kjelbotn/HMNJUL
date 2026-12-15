package no.bangerfabrikken.hmnsjulekalender;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Per-player, non-blocking chat scenes for the mystery finale.
 * One line is emitted every 90 server ticks (4.5 seconds).
 */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class MysteryChatSceneService {
    private static final int TICKS_BETWEEN_LINES = 90;
    private static final double MAX_DISTANCE_SQR = 32.0D * 32.0D;
    private record Scene(List<String> lines, int nextLine, int ticks,
                         String dimension, BlockPos origin) {}
    private static final Map<UUID, Scene> ACTIVE = new HashMap<>();

    private MysteryChatSceneService() {}

    public static boolean startFinale(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return false;
        if (!EasyNpcIntegration.isInvestigationComplete(player)) {
            player.displayClientMessage(Component.literal(
                "§7RockThatClock ser på bevisene dine. «Du har fortsatt ikke satt sammen hele tidslinjen.»"), false);
            return false;
        }
        if (ACTIVE.containsKey(player.getUUID())) return false;
        List<String> lines = List.of(
            "§8[ROCKTHATCLOCK] §fDu har samlet papirene. Det betyr ikke at du forstår hva de viser.",
            "§8[ROCKTHATCLOCK] §fHMS holdt denne serveren samlet. Folk likte ikke metodene hans, men de likte resultatene.",
            "§8[ROCKTHATCLOCK] §fInspeksjonene? De var nødvendige. Noen måtte sørge for at reglene betydde noe.",
            "§8[ROCKTHATCLOCK] §fNerdOmega kaller det korrupsjon. Han har rett i at klagene ble begravd. Han tar feil når han tror alle detaljene hans peker på én person.",
            "§8[ROCKTHATCLOCK] §fProxmiozz var feig. Xapham gjorde det han fikk beskjed om. LFPSAS så mindre enn hun tror – og mer enn hun ønsket.",
            "§8[ROCKTHATCLOCK] §fDu fant pakken, betalingen, klokken og nøkkelen. Du fant også overføringen som skulle skjule hvem HMS var.",
            "§8[ROCKTHATCLOCK] §fDu tror du har funnet en mann som tok over et navn. Det er ikke hele sannheten.",
            "§8[ROCKTHATCLOCK] §fJeg var HMS. Jeg bygde systemet. Jeg ga ordre. Jeg bestemte hvem som fikk bli, og hvem som skulle knele.",
            "§8[ROCKTHATCLOCK] §fDa gjennomgangen nærmet seg, visste jeg at alt ville komme fram. Jeg kunne miste makten. Jeg kunne bli avslørt.",
            "§8[ROCKTHATCLOCK] §fSå jeg gjorde det eneste jeg mente ville beskytte det jeg hadde bygget.",
            "§c§l[ROCKTHATCLOCK] §fJeg drepte HMS.",
            "§8[ROCKTHATCLOCK] §fJeg arrangerte åstedet, flyttet sporene og lot tidslinjen peke i feil retning. Jeg brukte NORDLYS-17 til å få det som kunne knytte meg til HMS ut av bygget.",
            "§8[ROCKTHATCLOCK] §fJeg angrer ikke. HMS gikk for langt, kanskje. Men serveren trengte kontroll. Den trenger det fortsatt.",
            "§8[ROCKTHATCLOCK] §fDu kan kalle meg morder. Du kan kalle meg monster. Det forandrer ikke hva jeg mener.",
            "§c§l[ROCKTHATCLOCK] §fHMS er død. Men makten han bygde, døde ikke med ham."
        );
        ACTIVE.put(player.getUUID(), new Scene(lines, 0, 0,
            player.serverLevel().dimension().location().toString(), player.blockPosition()));
        player.displayClientMessage(Component.literal(
            "§8[SAKSMAPPEN] §7Den siste konfrontasjonen begynner. Ikke forlat rommet."), false);
        return true;
    }

    public static void cancel(ServerPlayer player) {
        if (player != null) ACTIVE.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) return;
        var server = event.getServer();
        ACTIVE.entrySet().removeIf(entry -> server.getPlayerList().getPlayer(entry.getKey()) == null);
        for (var entry : new ArrayList<>(ACTIVE.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Scene scene = entry.getValue();
            if (player == null) continue;
            if (!JulModeService.isActive(player)
                || !player.serverLevel().dimension().location().toString().equals(scene.dimension())
                || player.blockPosition().distSqr(scene.origin()) > MAX_DISTANCE_SQR) {
                ACTIVE.remove(entry.getKey());
                player.displayClientMessage(Component.literal(
                    "§7Konfrontasjonen ble avbrutt. Snakk med RockThatClock igjen når du er klar."), false);
                continue;
            }
            if (scene.ticks() > 0) {
                ACTIVE.put(entry.getKey(), new Scene(scene.lines(), scene.nextLine(),
                    scene.ticks() - 1, scene.dimension(), scene.origin()));
                continue;
            }
            if (scene.nextLine() >= scene.lines().size()) {
                ACTIVE.remove(entry.getKey());
                MysterySavedData.get(player.serverLevel()).revealFinale();
                player.displayClientMessage(Component.literal(
                    "§6§lSAKEN ER AVSLUTTET §8» §fRockThatClock har tilstått. Du kan nå levere eller oppdatere teorien din."), false);
                MysteryService.grantFinalReward(player);
                continue;
            }
            player.displayClientMessage(Component.literal(scene.lines().get(scene.nextLine())), false);
            ACTIVE.put(entry.getKey(), new Scene(scene.lines(), scene.nextLine() + 1,
                TICKS_BETWEEN_LINES, scene.dimension(), scene.origin()));
        }
    }
}
