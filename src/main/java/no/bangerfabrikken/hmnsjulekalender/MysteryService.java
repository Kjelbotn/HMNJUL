package no.bangerfabrikken.hmnsjulekalender;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Player-facing mystery commands and administrator tools. */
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
                    + "§7Undersøk markerte spor, les bevismappen og bruk bevisene i avhørene. "
                    + "Fasiten er låst til julaften."), false);
        } else {
            source.sendSuccess(() -> Component.literal(
                "§7Etterforskningen er allerede aktiv. Skriv §f/jul bevis §7for å åpne mappen din."), false);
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
            "§7Du har avsluttet mysterimodusen. Etterforskningsmappen din er lagret."), false);
        return 1;
    }

    public static int status(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Denne kommandoen må brukes av en spiller."));
            return 0;
        }
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        int found = data.evidenceFor(player).size();
        int interviews = data.interviewsFor(player).size();
        int total = EvidenceCatalog.all().size();
        source.sendSuccess(() -> Component.literal(
            "§c§lJULEMYSTERIET §8» §f" + (JulModeService.isActive(player) ? "Aktivt" : "Ikke aktivt")
                + "\n§7Bevis registrert: §f" + found + "§7/§f" + total
                + "\n§7Avhør/temaer undersøkt: §f" + interviews
                + "\n§7Fasiten: §eLåst til 24. desember."), false);
        return 1;
    }

    public static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(
            "§c§lJulemysteriet §8| §f/jul §7starter etterforskningen"
                + "\n§f/jul bevis §7viser mappen"
                + "\n§f/jul bevis <id> §7leser et funnet bevis"
                + "\n§f/jul status §7viser fremdrift"
                + "\n§f/jul leave §7avslutter modusen (mappen beholdes)"), false);
        return 1;
    }

    public static int listEvidence(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Etterforskningsmappen kan bare åpnes av en spiller."));
            return 0;
        }
        Set<String> found = MysterySavedData.get(player.serverLevel()).evidenceFor(player);
        if (found.isEmpty()) {
            source.sendSuccess(() -> Component.literal(
                "§6§lETTERFORSKNINGSMAPPEN\n§7Du har ikke registrert noen bevis ennå. "
                    + "Start ved HMS HQ og undersøk omgivelsene."), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("§6§lETTERFORSKNINGSMAPPEN §8(" + found.size() + ")"), false);
        for (String id : found) {
            EvidenceCatalog.get(id).ifPresent(evidence -> source.sendSuccess(() ->
                Component.literal("§e• §f" + evidence.title() + " §8— §7/jul bevis " + id), false));
        }
        source.sendSuccess(() -> Component.literal(
            "§7Les hvert bevis med §f/jul bevis <id>§7. Snakk deretter med NPC-ene om det du har funnet."), false);
        return 1;
    }

    public static int showEvidence(CommandSourceStack source, String id) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Etterforskningsmappen kan bare åpnes av en spiller."));
            return 0;
        }
        if (!MysterySavedData.get(player.serverLevel()).hasEvidence(player, id)) {
            source.sendFailure(Component.literal("§cDu har ikke funnet dette beviset."));
            return 0;
        }
        return EvidenceCatalog.get(id).map(evidence -> {
            source.sendSuccess(() -> Component.literal(
                "§6§lBEVIS: " + evidence.title()
                    + "\n§8Funnet ved: §7" + evidence.location()
                    + "\n§f" + evidence.description()
                    + "\n§aNeste steg: §f" + evidence.nextStep()), false);
            return 1;
        }).orElseGet(() -> {
            source.sendFailure(Component.literal("Ukjent bevis-ID."));
            return 0;
        });
    }

    public static int adminEvidenceList(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        MysterySavedData data = MysterySavedData.get(level);
        source.sendSuccess(() -> Component.literal("§6§lBEVISPLASSERINGER"), false);
        for (EvidenceCatalog.Evidence evidence : EvidenceCatalog.all()) {
            boolean placed = data.placedEvidenceIds().contains(evidence.id());
            source.sendSuccess(() -> Component.literal(
                (placed ? "§a[PLASSERT] " : "§c[MANGLER] ") + "§f" + evidence.id()
                    + " §8— §7" + evidence.title()), false);
        }
        source.sendSuccess(() -> Component.literal(
            "§7Se på en blokk og bruk §f/jul admin evidence place <id>§7 for å plassere et spor der."), false);
        return 1;
    }

    public static int adminPlaceEvidence(CommandSourceStack source, String id) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Stå ved blokken og se på den når du bruker kommandoen."));
            return 0;
        }
        if (EvidenceCatalog.get(id).isEmpty()) {
            source.sendFailure(Component.literal("Ukjent bevis-ID. Bruk §f/jul admin evidence list§c."));
            return 0;
        }
        HitResult hit = player.pick(8.0D, 0.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            source.sendFailure(Component.literal("Se direkte på en blokk innen 8 blokker."));
            return 0;
        }
        BlockPos pos = blockHit.getBlockPos();
        boolean changed = MysterySavedData.get(player.serverLevel()).placeEvidence(
            id, player.serverLevel().dimension().location().toString(), pos);
        source.sendSuccess(() -> Component.literal(
            "§aBeviset §f" + id + " §able plassert på §f" + pos.getX() + " " + pos.getY() + " " + pos.getZ()
                + "§a. Spillere med aktiv etterforskning kan høyreklikke blokken for å samle det."
                + (changed ? "" : " §7(Plasseringen var allerede registrert.)")), false);
        return 1;
    }

    public static int adminRemoveEvidence(CommandSourceStack source, String id) {
        boolean removed = MysterySavedData.get(source.getLevel()).removeEvidencePlacement(id);
        if (removed) {
            source.sendSuccess(() -> Component.literal("§aFjernet plasseringen for §f" + id + "§a."), false);
            return 1;
        }
        source.sendFailure(Component.literal("Ingen plassering funnet for §f" + id + "§c."));
        return 0;
    }

    public static int adminRevealStatus(CommandSourceStack source) {
        if (!isRevealDate()) {
            source.sendFailure(Component.literal(
                "§cDen endelige fasiten er låst. Den kan først åpnes 24. desember 2026 (Europe/Oslo)."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(
            "§aJulaften er her. Datolåsen er åpnet. Den fullstendige avsløringen er ennå ikke konfigurert."), false);
        return 1;
    }

    public static boolean isRevealDate() {
        return !LocalDate.now(NORWAY).isBefore(REVEAL_DATE);
    }
}
