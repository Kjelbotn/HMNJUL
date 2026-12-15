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

    public static void startEvidenceReaction(ServerPlayer player, String npcId, String evidenceId) {
        if (player == null || !JulModeService.isActive(player) || ACTIVE.containsKey(player.getUUID())) return;
        List<String> lines = switch (npcId + ":" + evidenceId) {
            case "nerdomega:hms_logg" -> List.of(
                "§8[NERDOMEGA] §fDer er den. Den jævla logglinja jeg har mast om.",
                "§8[NERDOMEGA] §fSystemtid er ikke det samme som når noen faktisk sto der. Ikke la dem lure deg med ett pent klokkeslett.",
                "§8[NERDOMEGA] §fTa klagen fra celle to. Da ser du hva politiet valgte å begrave.");
            case "proximozz:cell_report" -> List.of(
                "§8[PROXMIOZZ] §fFaen. Jeg lukket den saken etter en muntlig beskjed. Ingen signerte at brikka faktisk var levert.",
                "§8[PROXMIOZZ] §fJeg kalte det en administrativ snarvei. Det var en jævla unnlatelse.",
                "§8[PROXMIOZZ] §fFinn vitnet som var ute i snøen. Jeg vil vite om loggens tidspunkt stemmer.");
            case "lfpsas:vitne_notat" -> List.of(
                "§8[LFPSAS] §fDet er mitt notat. Jeg så lyset, hørte et kort metallisk klikk og så en skikkelse ved servicegangen.",
                "§8[LFPSAS] §fJeg så ikke ansiktet. Vær så snill, ikke skriv at jeg gjorde det.",
                "§8[LFPSAS] §fXapham kjenner servicegangen. Han kan forklare den røde ruta.");
            case "xapham:skisse" -> List.of(
                "§8[XAPHAM] §fDen røde ruta finnes ikke i originalfilen. Den ble lagt til etterpå.",
                "§8[XAPHAM] §fJeg burde ha spurt hvem som ba meg flytte den pakken.",
                "§8[XAPHAM] §fFinn kvitteringen i varemottaket. Jeg kan sammenligne vekten med den senere frakten.");
            case "xapham:leveranse" -> List.of(
                "§8[XAPHAM] §fJa. Det var denne pakken jeg flyttet. Forseglingen var hel, og jeg åpnet den aldri.",
                "§8[XAPHAM] §fDen veide 17,4 kilo. Jeg husker den blå tauenden fordi den hang fast i tralla.",
                "§8[XAPHAM] §fManifestet på sjørøverskipet har samme vekt og emballasjespor. Sjekk om det er samme kasse.");
            case "proximozz:sjopiratskip_manifest" -> List.of(
                "§8[PROXMIOZZ] §f17,4 kilo. Samme blå tau. Dette er sannsynligvis den samme jævla kassa.",
                "§8[PROXMIOZZ] §fMottakerfeltet er skåret bort. NORDLYS-17 ble holdt utenfor vanlig protokoll.",
                "§8[PROXMIOZZ] §fRegnskapet på casinoet kan vise hvem som betalte for å skjule transporten.");
            case "nerdomega:casino_regnskap" -> List.of(
                "§8[NERDOMEGA] §fTo delbetalinger, samme referanse. Noen ville at lasten skulle forsvinne fra papirene.",
                "§8[NERDOMEGA] §fR.K. er en kode. Det er ikke et navn, og det er faen ikke en tilståelse.",
                "§8[NERDOMEGA] §fHMS skrev NORDLYS-17 i loggen. Han må ha begynt å undersøke dette.");
            case "nerdomega:clockwork_note" -> List.of(
                "§8[NERDOMEGA] §fTre streker. Samme merke som i loggen. Se på kretsen – den kan stoppe veggklokka uten å stoppe serveren.",
                "§8[NERDOMEGA] §fDet forklarer hvordan tidslinjen kunne manipuleres. Det forteller ikke hvem som sto bak.",
                "§8[NERDOMEGA] §fNå trenger du operatørprotokollen. Den gamle nøkkelen kan fortelle hvem som hadde tilgang.");
            case "hms:operator_ledger" -> List.of(
                "§8[ROCKTHATCLOCK] §f04-17 var en overgangsnøkkel. Ikke forveksle en nøkkel med et menneske.",
                "§8[ROCKTHATCLOCK] §fProtokollen viser en overføring før den varslede gjennomgangen. Det er ikke bevis på drap.",
                "§8[ROCKTHATCLOCK] §fDu har fortsatt ikke sett hele bildet. Finn meldingen som advarer om det første klokkeslettet.");
            case "hms:melding" -> List.of(
                "§8[ROCKTHATCLOCK] §fEn avbrutt melding. Den ber deg kontrollere tidsstempelet, ikke anklage noen.",
                "§8[ROCKTHATCLOCK] §fJeg vil gjerne se hva du mener at dette beviser.",
                "§8[ROCKTHATCLOCK] §fNår du har satt sammen tidslinjen, kan vi snakke uten flere mellomledd.");
            default -> List.of("§8[" + npcId.toUpperCase(java.util.Locale.ROOT) + "] §fJeg har lest dokumentet. Det bekrefter et spor, men ikke hele forklaringen.");
        };
        ACTIVE.put(player.getUUID(), new Scene(lines, 0, 0,
            player.serverLevel().dimension().location().toString(), player.blockPosition()));
    }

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
