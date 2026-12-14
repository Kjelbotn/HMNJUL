package no.bangerfabrikken.hmnsjulekalender;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Player-scoped travel to configured BlockParty arena entrances. */
public final class ArenaTravelService {
    private ArenaTravelService() {}

    private static String returnKey(ServerPlayer player) {
        return "return_" + player.getUUID().toString().replace("-", "");
    }

    public static int setArena(CommandSourceStack source, String arena) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Stå i verden der arena-teleporten skal lande."));
            return 0;
        }
        String id = arenaId(arena);
        if (id == null) {
            source.sendFailure(Component.literal("Arena må være classic eller xmas."));
            return 0;
        }
        MysterySavedData.get(player.serverLevel()).setSceneWaypoint(
            id, player.serverLevel().dimension().location().toString(), player.blockPosition());
        BlockPos pos = player.blockPosition();
        source.sendSuccess(() -> Component.literal(
            "§aLagret /jul bp " + arena + " ved §f" + pos.getX() + " " + pos.getY() + " " + pos.getZ() + "§a."),
            false);
        return 1;
    }

    public static int travel(CommandSourceStack source, String arena) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }
        if (!JulModeService.isActive(player)) {
            source.sendFailure(Component.literal("Start etterforskningen med /jul først."));
            return 0;
        }
        String id = arenaId(arena);
        if (id == null) return 0;
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        MysterySavedData.SceneWaypoint destination = data.sceneWaypoint(id);
        if (destination == null) {
            source.sendFailure(Component.literal("§cArena-posisjonen er ikke satt. Be en administrator bruke /jul admin bp set "
                + arena + "."));
            return 0;
        }
        String currentDimension = player.serverLevel().dimension().location().toString();
        if (!currentDimension.equals(destination.dimension())) {
            source.sendFailure(Component.literal("§cArenaen er i en annen dimensjon. Denne reisen støtter foreløpig bare arenaer i samme dimensjon."));
            return 0;
        }
        BlockPos here = player.blockPosition();
        data.setSceneWaypoint(returnKey(player), currentDimension, here);
        BlockPos target = destination.blockPos();
        player.teleportTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
        source.sendSuccess(() -> Component.literal(
            "§6Du er sendt til BlockParty " + arena.toUpperCase() + ". §7Skriv /jul back for å returnere."),
            false);
        return 1;
    }

    public static int back(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        String key = returnKey(player);
        MysterySavedData.SceneWaypoint destination = data.sceneWaypoint(key);
        if (destination == null) {
            source.sendFailure(Component.literal("§cDu har ingen lagret returposisjon. Bruk /jul bp classic eller /jul bp xmas først."));
            return 0;
        }
        String currentDimension = player.serverLevel().dimension().location().toString();
        if (!currentDimension.equals(destination.dimension())) {
            source.sendFailure(Component.literal("§cReturposisjonen er i en annen dimensjon. Kontakt en administrator."));
            return 0;
        }
        BlockPos target = destination.blockPos();
        data.removeSceneWaypoint(key);
        player.teleportTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
        source.sendSuccess(() -> Component.literal("§aDu er tilbake der du var før BlockParty-turen."), false);
        return 1;
    }

    private static String arenaId(String arena) {
        if ("classic".equalsIgnoreCase(arena)) return "bp_classic";
        if ("xmas".equalsIgnoreCase(arena)) return "bp_xmas";
        return null;
    }
}
