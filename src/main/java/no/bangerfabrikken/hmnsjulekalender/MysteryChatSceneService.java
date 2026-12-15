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
 * Per-player, non-blocking chat scenes for NPC questions, evidence reactions, and the finale.
 * One line is emitted every 90 server ticks (4.5 seconds). Only a completed finale reveals the solution.
 */
@EventBusSubscriber(modid = HMNsJulekalender.MOD_ID)
public final class MysteryChatSceneService {
    private static final int TICKS_BETWEEN_LINES = 90;
    private static final double MAX_DISTANCE_SQR = 32.0D * 32.0D;
    enum SceneKind {
        EVIDENCE_REACTION, QUESTION, FINALE;

        boolean revealsSolutionOnCompletion() {
            return this == FINALE;
        }

        boolean recordsInterviewOnCompletion(String interviewId) {
            return this == QUESTION && interviewId != null && !interviewId.isBlank();
        }
    }

    record Scene(List<String> lines, int nextLine, int ticks,
                 String dimension, BlockPos origin, SceneKind kind, String interviewId) {
        boolean revealsSolutionOnCompletion() {
            return kind.revealsSolutionOnCompletion();
        }

        boolean recordsInterviewOnCompletion() {
            return kind.recordsInterviewOnCompletion(interviewId);
        }
    }

    private static final Map<UUID, Scene> ACTIVE = new HashMap<>();

    private MysteryChatSceneService() {}

    public static void startEvidenceReaction(ServerPlayer player, String npcId, String evidenceId) {
        if (player == null || !JulModeService.isActive(player)) return;
        if (ACTIVE.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.literal(
                "§7En annen samtale pågår. Vent til den er ferdig før du starter en bevisreaksjon."), false);
            return;
        }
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
            player.serverLevel().dimension().location().toString(), player.blockPosition(),
            SceneKind.EVIDENCE_REACTION, ""));
    }

    public static boolean startQuestion(ServerPlayer player, String npcId, int topicIndex, String interviewId) {
        if (player == null || !JulModeService.isActive(player)) return false;
        if (ACTIVE.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.literal(
                "§7En annen samtale pågår. Vent til den er ferdig før du stiller et nytt spørsmål."), false);
            return false;
        }
        List<String> lines = switch (npcId + ":" + topicIndex) {
            case "proximozz:0" -> List.of(
                "§8[PROXMIOZZ] §fDu spør hvorfor klagen fra celle to ble lukket.",
                "§8[PROXMIOZZ] §fJeg godtok en muntlig beskjed i stedet for å kreve en signert vurdering. En svært effektiv prosedyre – hvis målet var å gjøre alt feil.",
                "§8[PROXMIOZZ] §fJeg visste at HMS gikk for langt, men lot saken dø. Det var korrupsjon forkledd som effektiv saksbehandling.");
            case "proximozz:1" -> List.of(
                "§8[PROXMIOZZ] §fDu spør om rakettene mot HMS HQ.",
                "§8[PROXMIOZZ] §fJeg skjøt dem mot ytterveggen etter en av inspeksjonene. Jeg kalte det en kontrollert demonstrasjon. Det var en elendig unnskyldning.",
                "§8[PROXMIOZZ] §fJeg rapporterte det ikke og ryddet opp etterpå. Det var mitt ansvar. Men rakettene beviser ikke at jeg var i fjerde etasje da HMS døde.");
            case "proximozz:2" -> List.of(
                "§8[PROXMIOZZ] §fDu spør om nøkkel 04-17.",
                "§8[PROXMIOZZ] §fJeg har sett nummeret i den gamle adgangssaken. Returen ble registrert uten signatur.",
                "§8[PROXMIOZZ] §fDet betyr at vi ikke kan stole på at nøkkelen faktisk var levert tilbake – men det forteller oss ikke hvem som bar den.");
            case "nerdomega:0" -> List.of(
                "§8[NERDOMEGA] §fDu ber ham skille mellom fakta og teorier.",
                "§8[NERDOMEGA] §fFakta er det vi kan kontrollere: klagen, loggen, pakken og betalingene. Faen heller, teorien min er hvem som sto bak.",
                "§8[NERDOMEGA] §fJeg har tatt feil før. Ikke la meg – eller noen andre – hoppe fra et spor til en dom.");
            case "nerdomega:1" -> List.of(
                "§8[NERDOMEGA] §fDu spør hvorfor han ikke stolte på HMS.",
                "§8[NERDOMEGA] §fHan teleporterte meg inn til inspeksjoner, åpnet kistene mine og gikk gjennom inventaret uten å vise til et konkret regelbrudd.",
                "§8[NERDOMEGA] §fJeg klaget. Saken forsvant. Det var faen meg ikke paranoia. Men det betyr ikke at alle mistankene mine om hvem som sto bak, er riktige.");
            case "nerdomega:2" -> List.of(
                "§8[NERDOMEGA] §fDu spør hva NORDLYS-17 betyr.",
                "§8[NERDOMEGA] §fDet går igjen i loggen, manifestet og regnskapet. Det er en dokumentert forbindelse mellom transporten og betalingen.",
                "§8[NERDOMEGA] §fR.K. står i regnskapet, men det er en kode – ikke et navn. Jeg nekter å kalle initialer for en jævla tilståelse.");
            case "lfpsas:0" -> List.of(
                "§8[LFPSAS] §fDu spør hva hun så den kvelden.",
                "§8[LFPSAS] §fJeg så et varmt lys i fjerde etasje, hørte et kort metallisk klikk og så en skikkelse ved servicegangen.",
                "§8[LFPSAS] §fJeg kunne ikke se ansiktet. Jeg vet heller ikke om skikkelsen var en person eller en utstillingsfigur.");
            case "lfpsas:1" -> List.of(
                "§8[LFPSAS] §fDu spør hvor sikker hun er på tidspunktet.",
                "§8[LFPSAS] §fIkke særlig. Gangklokken viste noe som ikke stemte etter et strømblink.",
                "§8[LFPSAS] §fJeg husker lyset og lyden bedre enn klokkeslettet. Notatet mitt er en observasjon, ikke en fasit.");
            case "xapham:0" -> List.of(
                "§8[XAPHAM] §fDu spør hvorfor han flyttet pakken.",
                "§8[XAPHAM] §fBeskjeden så ut til å komme fra en intern konto jeg stolte på. Jeg flyttet pakken dit instruksen sa.",
                "§8[XAPHAM] §fJeg åpnet den aldri. Det var uansvarlig å ikke kontrollere avsenderen, men jeg visste ikke hva jeg fraktet.");
            case "xapham:1" -> List.of(
                "§8[XAPHAM] §fDu spør hvem som endret skissen.",
                "§8[XAPHAM] §fDen røde ruta er ikke i originalfila. Den ble lagt til etter at jeg lagret grunnskissen.",
                "§8[XAPHAM] §fJeg kan vise versjonsforskjellen, men filhistorikken identifiserer ikke sikkert personen som gjorde endringen.");
            case "hms:0" -> List.of(
                "§8[ROCKTHATCLOCK] §fDu spør hvorfor han forsvarer HMS sine inspeksjoner.",
                "§8[ROCKTHATCLOCK] §fServeren trengte kontroll. Folk kaller det maktmisbruk når noen undersøker dem, men reglene måtte håndheves.",
                "§8[ROCKTHATCLOCK] §fHMS kunne være hard. Jeg mener fortsatt at serveren trengte den styringen.");
            case "hms:1" -> List.of(
                "§8[ROCKTHATCLOCK] §fDu spør om nøkkel 04-17.",
                "§8[ROCKTHATCLOCK] §fGamle nøkler og profiler ble flyttet under systemendringer. En nøkkel kan overleve en profil.",
                "§8[ROCKTHATCLOCK] §fDet betyr ikke automatisk at samme person brukte den. Vær sikker på hva protokollen faktisk viser.");
            default -> List.of();
        };
        if (lines.isEmpty()) return false;
        ACTIVE.put(player.getUUID(), new Scene(lines, 0, 0,
            player.serverLevel().dimension().location().toString(), player.blockPosition(),
            SceneKind.QUESTION, interviewId == null ? "" : interviewId));
        return true;
    }

    public static boolean startFinale(ServerPlayer player) {
        if (player == null || !JulModeService.isActive(player)) return false;
        if (!EasyNpcIntegration.isInvestigationComplete(player)) {
            player.displayClientMessage(Component.literal(
                "§7RockThatClock ser på bevisene dine. «Du har fortsatt ikke satt sammen hele tidslinjen.»"), false);
            return false;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.literal(
                "§7En annen samtale pågår. Vent til den er ferdig før du starter finalekonfrontasjonen."), false);
            return false;
        }
        List<String> lines = List.of(
            "§8[ROCKTHATCLOCK] §fDu har samlet papirene. Det betyr ikke at du forstår hva de viser.",
            "§8[ROCKTHATCLOCK] §fHMS holdt denne serveren samlet. Folk likte ikke metodene hans, men de likte resultatene.",
            "§8[ROCKTHATCLOCK] §fInspeksjonene? De var nødvendige. Noen måtte sørge for at reglene betydde noe.",
            "§8[ROCKTHATCLOCK] §fNerdOmega kaller det korrupsjon. Han har rett i at klagene ble begravd. Han tar feil når han tror alle detaljene hans peker på én person.",
            "§8[ROCKTHATCLOCK] §fProxmiozz var feig. Xapham gjorde det han fikk beskjed om. LFPSAS så mindre enn hun tror – og mer enn hun ønsket.",
            "§8[ROCKTHATCLOCK] §fDu fant pakken, betalingen, klokken og nøkkelen. Du fant også overføringen som skulle skjule hvem HMS var.",
            "§8[ROCKTHATCLOCK] §fDu tror du har funnet en mann som tok over et navn. Du har nesten forstått det.",
            "§8[ROCKTHATCLOCK] §fJeg var HMS. Ikke en hjelper, ikke en arvtaker. Det var jeg som brukte navnet, bygde systemet og ga ordrene.",
            "§8[ROCKTHATCLOCK] §fKroppen dere fant på kontoret, var en stedfortrederfigur. Den var der for at dere skulle tro at HMS var blitt drept av noen andre.",
            "§8[ROCKTHATCLOCK] §fDet finnes ingen vanlig dødsregistrering fordi det ikke var en annen person som døde. Jeg avsluttet HMS-identiteten og lot som om den var et drap.",
            "§8[ROCKTHATCLOCK] §fDa gjennomgangen nærmet seg, visste jeg at gamle inspeksjoner ville avsløre hva jeg hadde gjort. Jeg kunne miste makten og bli avslørt.",
            "§8[ROCKTHATCLOCK] §fSå jeg flyttet navneplaten og nøkkelen, manipulerte klokken og bygde et åsted som skulle peke bort fra meg.",
            "§c§l[ROCKTHATCLOCK] §fJeg drepte HMS. Jeg drepte navnet jeg selv hadde brukt – og jeg lot dere lete etter en annen morder.",
            "§8[ROCKTHATCLOCK] §fNORDLYS-17 skjulte forbindelsen mellom den gamle identiteten og navnet dere kjenner nå. Xapham flyttet pakken uten å vite hva han bar.",
            "§8[ROCKTHATCLOCK] §fJeg angrer ikke. HMS gikk for langt, kanskje. Men serveren trengte kontroll. Den trenger det fortsatt.",
            "§8[ROCKTHATCLOCK] §fDu kan kalle meg morder. Du kan kalle meg monster. Det forandrer ikke hva jeg mener.",
            "§c§l[ROCKTHATCLOCK] §fHMS er borte som navn. Men makten han bygde, døde ikke med ham."
        );
        ACTIVE.put(player.getUUID(), new Scene(lines, 0, 0,
            player.serverLevel().dimension().location().toString(), player.blockPosition(),
            SceneKind.FINALE, ""));
        player.displayClientMessage(Component.literal(
            "§8[SAKSMAPPEN] §7Den siste konfrontasjonen begynner. Ikke forlat rommet."), false);
        return true;
    }

    public static boolean isActive(ServerPlayer player) {
        return player != null && ACTIVE.containsKey(player.getUUID());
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
                    "§7Samtalen ble avbrutt før den var ferdig. Gå tilbake til samme NPC for å starte den på nytt. Bevisreaksjoner kan spilles av igjen fra dokumentlisten."), false);
                continue;
            }
            if (scene.ticks() > 0) {
                ACTIVE.put(entry.getKey(), new Scene(scene.lines(), scene.nextLine(), scene.ticks() - 1,
                    scene.dimension(), scene.origin(), scene.kind(), scene.interviewId()));
                continue;
            }
            if (scene.nextLine() >= scene.lines().size()) {
                ACTIVE.remove(entry.getKey());
                MysterySavedData data = MysterySavedData.get(player.serverLevel());
                if (scene.recordsInterviewOnCompletion()) {
                    // A question is only marked as answered after every line has been delivered.
                    // If the player walks away or disconnects, the same topic remains available.
                    data.recordInterview(player, scene.interviewId());
                }
                if (scene.revealsSolutionOnCompletion()) {
                    // Only the actual finale may reveal the world's solution or award the keepsake.
                    data.revealFinale();
                    player.displayClientMessage(Component.literal(
                        "§6§lSAKEN ER AVSLUTTET §8» §fRockThatClock har tilstått. Du kan nå levere eller oppdatere teorien din."), false);
                    MysteryService.grantFinalReward(player);
                }
                continue;
            }
            String line = scene.lines().get(scene.nextLine());
            MysterySavedData.get(player.serverLevel()).recordChatLine(player, line);
            player.displayClientMessage(Component.literal(line), false);
            ACTIVE.put(entry.getKey(), new Scene(scene.lines(), scene.nextLine() + 1, TICKS_BETWEEN_LINES,
                scene.dimension(), scene.origin(), scene.kind(), scene.interviewId()));
        }
    }
}
