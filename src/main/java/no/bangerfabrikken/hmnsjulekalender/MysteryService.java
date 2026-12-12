package no.bangerfabrikken.hmnsjulekalender;

import java.time.LocalDate;
import java.time.ZoneId;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Player-facing entry points for the HMN Christmas murder mystery.
 *
 * The final solution is date-gated to Christmas Eve in Norway. No player-facing
 * command in this service returns the killer or the solution before that date.
 */
public final class MysteryService {
    private static final ZoneId NORWAY = ZoneId.of("Europe/Oslo");
    private static final LocalDate REVEAL_DATE = LocalDate.of(2026, 12, 24);

    private MysteryService() {}

    public static int open(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }

        boolean newlyOpened = JulModeService.enter(player);
        if (newlyOpened) {
            source.sendSuccess(() -> Component.literal(
                "§c§l✦ JULEMYSTERIET: HVEM DREPTE HMS? ✦\n"
                    + "§fEtterforskningen er åpnet for deg. Start ved HMS HQ og snakk med Proximozz.\n"
                    + "§7Finn spor, avhør de mistenkte og sammenlign forklaringene deres. "
                    + "Den endelige fasiten holdes tilbake til julaften."),
                false);
        } else {
            source.sendSuccess(() -> Component.literal(
                "§7Etterforskningen er allerede aktiv. Snakk med NPC-ene for å fortsette."),
                false);
        }
        return 1;
    }

    public static int leave(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }
        JulModeService.leave(player);
        source.sendSuccess(() -> Component.literal(
            "§7Du har avsluttet mysterimodusen. Fremdriften din skal ikke nullstilles."),
            false);
        return 1;
    }

    public static int status(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }

        boolean active = JulModeService.isActive(player);
        source.sendSuccess(() -> Component.literal(
            "§c§lJULEMYSTERIET §8» §f" + (active ? "Aktivt" : "Ikke aktivt")
                + "\n§7Start etterforskningen med §f/jul§7. Gå til HMS HQ og snakk med Proximozz."
                + "\n§7Endelig fasit: §eLåst til 24. desember."),
            false);
        return 1;
    }

    public static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(
            "§c§lJulemysteriet §8| §f/jul §7| §f/jul status §7| §f/jul leave §7| §f/jul hjelp"),
            false);
        return 1;
    }

    public static int adminRevealStatus(CommandSourceStack source) {
        if (!isRevealDate()) {
            source.sendFailure(Component.literal(
                "§cDen endelige fasiten er låst. Den kan først åpnes 24. desember 2026 (Europe/Oslo)."));
            return 0;
        }

        source.sendSuccess(() -> Component.literal(
            "§aJulaften er her. Datolåsen er åpnet. Den faktiske fasiten må fortsatt legges inn i administratorens avsløringssekvens."),
            false);
        return 1;
    }

    public static boolean isRevealDate() {
        return !LocalDate.now(NORWAY).isBefore(REVEAL_DATE);
    }

    public static boolean isFinaleAvailable(MinecraftServer server) {
        return isRevealDate();
    }
}
