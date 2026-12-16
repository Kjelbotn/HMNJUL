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
        if (player == null) return;
        if (!JulModeService.isActive(player)) {
            player.displayClientMessage(Component.literal(
                "§7Start etterforskningen med /jul først."), true);
            return;
        }
        String expectedRecipient = EvidenceCatalog.recipientNpcId(evidenceId).orElse(null);
        if (expectedRecipient == null || !expectedRecipient.equals(npcId)
            || !MysterySavedData.get(player.serverLevel()).hasEvidenceDelivery(player, npcId, evidenceId)) {
            player.displayClientMessage(Component.literal(
                "§7Denne dokumentreaksjonen er ikke tilgjengelig ennå."), true);
            return;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.literal(
                "§7En annen samtale pågår. Vent til den er ferdig."), false);
            return;
        }
        List<String> lines = switch (npcId + ":" + evidenceId) {
            case "nerdomega:hms_logg" -> List.of(
                "§8[NERDOMEGA] §fDer er den. Den jævla logglinja jeg har mast om.",
                "§8[NERDOMEGA] §fSe på feltet for privilegert tilgang. Det er ikke vanlig spilleraktivitet.",
                "§8[NERDOMEGA] §fNORDLYS-17 dukker opp rett før overføringen. Jeg har sett den koden før.",
                "§8[NERDOMEGA] §fHMS sa alltid at loggene var hellige. Morsomt hvor fort de ble uleselige da jeg klagde.",
                "§8[NERDOMEGA] §fSystemtid viser når serveren logget – ikke hvor folk sto.",
                "§8[NERDOMEGA] §fJeg trodde først dette beviste at noen teleporterte inn på kontoret.",
                "§8[NERDOMEGA] §fDet beviser bare at en privilegert handling skjedde. Ikke hvem som gjorde den.",
                "§8[NERDOMEGA] §fTa klagen fra celle to. Proxmiozz må forklare hvorfor den forsvant.");
            case "proximozz:cell_report" -> List.of(
                "§8[PROXMIOZZ] §fFaen. Jeg håpet den mappa hadde blitt borte for godt.",
                "§8[PROXMIOZZ] §fJeg lukket saken på muntlig beskjed. Ingen signerte returen.",
                "§8[PROXMIOZZ] §fNerdOmega kom med klager om teleportering, kister og inspeksjoner.",
                "§8[PROXMIOZZ] §fJeg kalte det intern uro. Det var enklere enn å skrive rapport.",
                "§8[PROXMIOZZ] §fHMS hadde makt. Jeg hadde uniformen. Vi lot som det var det samme som lov.",
                "§8[PROXMIOZZ] §fJeg visste at han gikk for langt. Jeg valgte å ikke lage bråk.",
                "§8[PROXMIOZZ] §fDet er korrupsjon, om du vil ha det ordet. Skriv det gjerne.",
                "§8[PROXMIOZZ] §fMen ikke bland min feighet med et drap. Finn vitnet i snøen.");
            case "lfpsas:vitne_notat" -> List.of(
                "§8[LFPSAS] §fDet er mitt notat. Jeg skrev det ned fordi jeg var redd for å glemme lydene.",
                "§8[LFPSAS] §fFørst kom et kaldt, blåhvitt lys fra servicegangen.",
                "§8[LFPSAS] §fSå hørte jeg et lite metallisk klikk. Ikke et smell. Mer som en lås.",
                "§8[LFPSAS] §fJeg så en skikkelse ved døra, men snøen blåste rett mot meg.",
                "§8[LFPSAS] §fJeg så ikke ansiktet. Ikke spør meg om å gjette.",
                "§8[LFPSAS] §fKlokka ved inngangen viste et annet tidspunkt enn den lille klokka på lageret.",
                "§8[LFPSAS] §fJeg vet ikke hvilken som gikk riktig. Jeg vet bare at de ikke var enige.",
                "§8[LFPSAS] §fXapham kjenner servicegangen. Spør ham hvorfor ruta ble tegnet om.");
            case "xapham:skisse" -> List.of(
                "§8[XAPHAM] §fDen røde ruta finnes ikke i originalfilen. Den kom senere.",
                "§8[XAPHAM] §fJeg burde ha spurt hvem som ba meg flytte den pakken.",
                "§8[XAPHAM] §fFinn kvitteringen. Jeg kan sammenligne vekten med manifestet.");
            case "xapham:leveranse" -> List.of(
                "§8[XAPHAM] §fJa. Det var den pakken. Jeg husker den fordi tralla dro mot venstre.",
                "§8[XAPHAM] §f17,4 kilo, ifølge kvitteringen. Forseglingen var hel da jeg tok imot den.",
                "§8[XAPHAM] §fJeg åpnet den ikke. Jeg vet ikke hva som lå inni, og jeg vil ikke late som.",
                "§8[XAPHAM] §fEn blå tauende hang fast i håndtaket. Jeg klippet den løs og la den i avfallsposen.",
                "§8[XAPHAM] §fDet var en feil. Jeg skulle ha tatt vare på alt.",
                "§8[XAPHAM] §fJeg fikk beskjed om å flytte den gjennom servicegangen, ikke hovedinngangen.",
                "§8[XAPHAM] §fManifestet fra skipet har samme vekt og samme tau.",
                "§8[XAPHAM] §fDet knytter kassene sammen. Det forteller fortsatt ikke hvem som bestilte den.");
            case "proximozz:sjopiratskip_manifest" -> List.of(
                "§8[PROXMIOZZ] §f17,4 kilo. Samme blå tau. Det er neppe tilfeldig.",
                "§8[PROXMIOZZ] §fMottakerfeltet er skrapt bort, men NORDLYS-17 står igjen i margen.",
                "§8[PROXMIOZZ] §fDet var ikke en vanlig vareleveranse. Den gikk utenom mottaksloggen.",
                "§8[PROXMIOZZ] §fJeg kjente til transporten. Jeg fikk beskjed om å ikke stille spørsmål.",
                "§8[PROXMIOZZ] §fJeg stilte heller ingen. Uniformen min var visst mest til pynt.",
                "§8[PROXMIOZZ] §fJeg skjulte transporten, men jeg sier ikke at jeg drepte HMS.",
                "§8[PROXMIOZZ] §fRegnskapet på casinoet viser to delbetalinger med samme referanse.",
                "§8[PROXMIOZZ] §fFinn det. Kanskje pengene forteller hvem som ville holde lasten usynlig.");
            case "nerdomega:casino_regnskap" -> List.of(
                "§8[NERDOMEGA] §fTo delbetalinger. Samme referanse. Begge bokført som vedlikehold.",
                "§8[NERDOMEGA] §fVedlikehold av hva? En kasse på 17,4 kilo?",
                "§8[NERDOMEGA] §fR.K. står ved godkjenningen. Jeg vet hva du tenker – ikke gjør det.",
                "§8[NERDOMEGA] §fDet er en kode, ikke et navn. Det kan være en konto, et prosjekt eller en person.",
                "§8[NERDOMEGA] §fJeg har brukt halve livet på å se mønstre. Noen ganger ser jeg dem der de ikke finnes.",
                "§8[NERDOMEGA] §fMen manifestet og kvitteringen matcher. Det er faktisk dokumentert.",
                "§8[NERDOMEGA] §fHMS skrev NORDLYS-17 i loggen. Han må ha begynt å undersøke dette selv.",
                "§8[NERDOMEGA] §fVi trenger å forstå klokka før vi kan plassere noen i tidslinjen.");
            case "nerdomega:clockwork_note" -> List.of(
                "§8[NERDOMEGA] §fTre streker. Samme merke som i loggen. Jeg kjente det igjen.",
                "§8[NERDOMEGA] §fDette er ikke en klokke som bare går feil. Kretsen kan stoppe viseren.",
                "§8[NERDOMEGA] §fServerloggen fortsatte mens veggklokka sto stille.",
                "§8[NERDOMEGA] §fDet betyr at vitnets klokkeslett kan være riktig selv om veggklokka viser noe annet.",
                "§8[NERDOMEGA] §fEller motsatt. Vi må sammenligne alle tidene, ikke velge den som passer teorien.",
                "§8[NERDOMEGA] §fJeg trodde dette var bevis på at Proxmiozz var der. Det var det ikke.",
                "§8[NERDOMEGA] §fDet forklarer metoden, men ikke hvem som brukte den.",
                "§8[NERDOMEGA] §fFinn operatørprotokollen. Den gamle nøkkelen kan gi oss tilgangssporet.");
            case "hms:operator_ledger" -> List.of(
                "§8[ROCKTHATCLOCK] §f04-17 var en overgangsnøkkel. Ikke et menneske.",
                "§8[ROCKTHATCLOCK] §fOverføringen kom før kontrollen. Det beviser ikke drap.",
                "§8[ROCKTHATCLOCK] §fDu mangler meldingen som advarer om det første klokkeslettet.");
            case "hms:melding" -> List.of(
                "§8[ROCKTHATCLOCK] §fMeldingen ber deg sjekke tidsstempelet. Ikke anklag noen.",
                "§8[ROCKTHATCLOCK] §fJeg vil gjerne se hva du mener at dette beviser.",
                "§8[ROCKTHATCLOCK] §fSett sammen tidslinjen. Så snakker vi uten mellomledd.");
            default -> List.of();
        };
        if (lines.isEmpty()) return;
        ACTIVE.put(player.getUUID(), new Scene(lines, 0, 0,
            player.serverLevel().dimension().location().toString(), player.blockPosition(),
            SceneKind.EVIDENCE_REACTION, ""));
    }

    public static boolean startQuestion(ServerPlayer player, String npcId, int topicIndex, String interviewId) {
        if (player == null) return false;
        if (!JulModeService.isActive(player)) {
            player.displayClientMessage(Component.literal(
                "§7Start etterforskningen med /jul først."), true);
            return false;
        }
        if (!EasyNpcIntegration.isNpcUnlocked(player, npcId)) {
            player.displayClientMessage(Component.literal(
                "§7Du har ikke låst opp denne personen ennå."), true);
            return false;
        }
        if (!EasyNpcIntegration.isQuestionUnlocked(player, npcId, topicIndex)) {
            player.displayClientMessage(Component.literal(
                "§7Dette spørsmålet blir først relevant når du har funnet de tilhørende sporene."), true);
            return false;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.literal(
                "§7En annen samtale pågår. Vent før du spør igjen."), false);
            return false;
        }
        List<String> lines = switch (npcId + ":" + topicIndex) {
            case "proximozz:0" -> List.of(
                "§8[PROXMIOZZ] §fKlagen fra celle to? Jeg fikk en muntlig beskjed om å lukke den.",
                "§8[PROXMIOZZ] §fIkke spør hvem som ga beskjeden. Jeg vet hvordan det høres ut.",
                "§8[PROXMIOZZ] §fNerdOmega hadde dokumentert teleporteringer og inspeksjoner uten samtykke.",
                "§8[PROXMIOZZ] §fJeg sendte ikke noen for å kontrollere loggene. Jeg lot saken ligge.",
                "§8[PROXMIOZZ] §fHMS var nyttig for administrasjonen. Det var slik jeg forsvarte det.",
                "§8[PROXMIOZZ] §fJeg visste at han gikk for langt, men jeg likte å ha ham på min side.",
                "§8[PROXMIOZZ] §fDet var ikke en misforståelse. Jeg begravde klagen.",
                "§8[PROXMIOZZ] §fMen jeg var ikke i stand til å gjøre noe med åstedet. Sjekk tidslinjen.");
            case "proximozz:1" -> List.of(
                "§8[PROXMIOZZ] §fRakettene? Ja. Det var meg. Jeg skjøt mot HMS HQ.",
                "§8[PROXMIOZZ] §fJeg kalte det en demonstrasjon etter en inspeksjon som gikk skeis.",
                "§8[PROXMIOZZ] §fDet var ikke godkjent. Jeg visste det da jeg tente lunten.",
                "§8[PROXMIOZZ] §fJeg skjulte hendelsen fordi jeg ikke ville miste stillingen.",
                "§8[PROXMIOZZ] §fDet var dumt, farlig og fullstendig uprofesjonelt.",
                "§8[PROXMIOZZ] §fMen rakettene forklarer ikke den manipulerte klokka eller nøkkel 04-17.",
                "§8[PROXMIOZZ] §fJeg var feig nok til å dekke over mye. Ikke legg et drap på meg uten bevis.",
                "§8[PROXMIOZZ] §fSammenlign tidspunktet med LFPSAS sitt notat.");
            case "proximozz:2" -> List.of(
                "§8[PROXMIOZZ] §fNøkkel 04-17? Jeg så nummeret i adgangssaken.",
                "§8[PROXMIOZZ] §fDen ble ført tilbake uten signatur. Det skulle aldri ha blitt godkjent.",
                "§8[PROXMIOZZ] §fJeg spurte ikke hvem som hadde den. Jeg ville ikke vite.",
                "§8[PROXMIOZZ] §fDet er en av de tingene jeg angrer mest på.",
                "§8[PROXMIOZZ] §fMen protokollen sier bare at nøkkelen ble overført.",
                "§8[PROXMIOZZ] §fDen sier ikke hvem som bar den gjennom gangen.",
                "§8[PROXMIOZZ] §fDu må koble den til den tekniske profilen, ikke bare til meg.",
                "§8[PROXMIOZZ] §fSnakk med RockThatClock. Han kjenner systemet bedre enn noen.");
            case "nerdomega:0" -> List.of(
                "§8[NERDOMEGA] §fFakta først. Klagen, loggen og pakken er ekte.",
                "§8[NERDOMEGA] §fJeg har brukt altfor lang tid på å bli kalt paranoid.",
                "§8[NERDOMEGA] §fNoen ganger hadde jeg rett. Andre ganger koblet jeg sammen ting som ikke hang sammen.",
                "§8[NERDOMEGA] §fHMS åpnet kistene mine og teleporterte meg til inspeksjoner uten forklaring.",
                "§8[NERDOMEGA] §fJeg klagde. Proxmiozz lukket saken. Det kan vi bevise.",
                "§8[NERDOMEGA] §fDet betyr ikke at Proxmiozz var på kontoret da HMS forsvant.",
                "§8[NERDOMEGA] §fIkke gjør samme feilen som de gjorde med meg: bestem deg før du har sett alt.",
                "§8[NERDOMEGA] §fVi trenger tidslinjen, ikke bare en skurk.");
            case "nerdomega:1" -> List.of(
                "§8[NERDOMEGA] §fHMS teleporterte meg inn på basen og åpnet kistene uten grunn.",
                "§8[NERDOMEGA] §fHan sa det var inspeksjon. Jeg fikk aldri se noen regel som ga ham lov.",
                "§8[NERDOMEGA] §fJeg klagde fordi jeg var forbanna, ikke fordi jeg ville starte en konspirasjon.",
                "§8[NERDOMEGA] §fSå forsvant saken. Proxmiozz sa at alt var håndtert.",
                "§8[NERDOMEGA] §fJeg begynte å lete etter mønstre. For mange mønstre, kanskje.",
                "§8[NERDOMEGA] §fMen NORDLYS-17 står i både loggen og manifestet.",
                "§8[NERDOMEGA] §fDet er en faktisk forbindelse, ikke magefølelse.",
                "§8[NERDOMEGA] §fFinn ut hvem som tjente på at pakken aldri ble registrert.");
            case "nerdomega:2" -> List.of(
                "§8[NERDOMEGA] §fNORDLYS-17 går igjen i loggen, manifestet og betalingssporet.",
                "§8[NERDOMEGA] §fDet betyr at noen brukte samme interne referanse på tre steder.",
                "§8[NERDOMEGA] §fR.K. står ved godkjenningen, men initialer er ikke identitet.",
                "§8[NERDOMEGA] §fJeg har tre teorier. Jeg tror på én av dem, men jeg kan ikke bevise den.",
                "§8[NERDOMEGA] §fIkke la meg overtale deg til å velge den jeg liker best.",
                "§8[NERDOMEGA] §fSammenlign heller klokkemerket med overføringsprotokollen.",
                "§8[NERDOMEGA] §fDet kan vise hvem som hadde tilgang til systemet.",
                "§8[NERDOMEGA] §fTilgang er fortsatt ikke det samme som skyld.");
            case "lfpsas:0" -> List.of(
                "§8[LFPSAS] §fJeg var på vei hjem fra drivhuset da lyset kom fra servicegangen.",
                "§8[LFPSAS] §fDet var blåhvitt, nesten som en lampe som prøvde å starte.",
                "§8[LFPSAS] §fSå hørte jeg et lite metallisk klikk. Jeg stoppet opp.",
                "§8[LFPSAS] §fEn skikkelse sto ved døra. Jeg kunne ikke se ansiktet gjennom snøen.",
                "§8[LFPSAS] §fJeg vil ikke gjette på hvem det var. Det ville ikke være rettferdig.",
                "§8[LFPSAS] §fDet rare var at skyggen ikke beveget seg da lyset blinket.",
                "§8[LFPSAS] §fKanskje jeg så feil. Kanskje det var en figur.",
                "§8[LFPSAS] §fMen klikket var ekte. Sjekk låsen og tidsnotatet.");
            case "lfpsas:1" -> List.of(
                "§8[LFPSAS] §fJeg er ikke sikker på tidspunktet. Jeg så på klokka etterpå.",
                "§8[LFPSAS] §fDen viste 22:14, men lagerklokka viste noe annet.",
                "§8[LFPSAS] §fJeg pleier å stole på den ved inngangen. Den har aldri gått så feil før.",
                "§8[LFPSAS] §fDet var et strømblink tidligere den kvelden.",
                "§8[LFPSAS] §fJeg skrev ned begge tidene fordi jeg ikke ville velge den som passet best.",
                "§8[LFPSAS] §fJeg er redd folk skal bruke notatet mitt til å anklage feil person.",
                "§8[LFPSAS] §fJeg så ikke hvem det var. Jeg kan bare fortelle hva jeg hørte og så.",
                "§8[LFPSAS] §fNerdOmega har funnet noe om klokkekretsen. Sammenlign notatene våre.");
            case "xapham:0" -> List.of(
                "§8[XAPHAM] §fJeg stolte på den interne kontoen. Den hadde riktig tilgangsnivå.",
                "§8[XAPHAM] §fMeldingen ba meg flytte en forseglet pakke gjennom servicegangen.",
                "§8[XAPHAM] §fJeg kontrollerte vekten og kvitterte. Jeg åpnet aldri pakken.",
                "§8[XAPHAM] §fDet var en rutinejobb. Jeg hadde gjort lignende leveranser før.",
                "§8[XAPHAM] §fMen avsenderfeltet var tomt da jeg så på kopien i ettertid.",
                "§8[XAPHAM] §fJeg burde ha stoppet alt og varslet noen.",
                "§8[XAPHAM] §fJeg var redd for å miste jobben hvis jeg innrømmet at jeg hadde gjort en feil.",
                "§8[XAPHAM] §fNå vil jeg heller fortelle sannheten. Sammenlign kvitteringen med manifestet.");
            case "xapham:1" -> List.of(
                "§8[XAPHAM] §fDen røde ruta ble lagt til etter originalskissen.",
                "§8[XAPHAM] §fJeg har sammenlignet filene. Endringen kom fra en intern terminal.",
                "§8[XAPHAM] §fDet betyr ikke at personen som brukte terminalen tegnet den selv.",
                "§8[XAPHAM] §fJeg lot som om det var en vanlig sikkerhetsoppdatering.",
                "§8[XAPHAM] §fDet var enklere enn å spørre hvorfor en rute gikk utenom mottaket.",
                "§8[XAPHAM] §fJeg har fortsatt dårlig samvittighet for at jeg ikke spurte.",
                "§8[XAPHAM] §fJeg kan bekrefte endringen, men ikke hvem som sto bak den.",
                "§8[XAPHAM] §fHvis du finner hvem som godkjente overføringen, kan vi snevre det inn.");
            case "hms:0" -> List.of(
                "§8[ROCKTHATCLOCK] §fDu vil vite hvorfor HMS håndhevet reglene så hardt.",
                "§8[ROCKTHATCLOCK] §fServeren hadde hundrevis av spillere og ingen tålmodighet for kaos.",
                "§8[ROCKTHATCLOCK] §fInspeksjonene var nødvendige. Rettigheter må bety noe.",
                "§8[ROCKTHATCLOCK] §fNerdOmega kalte det maktmisbruk. Han likte aldri å bli kontrollert.",
                "§8[ROCKTHATCLOCK] §fDet fantes klager, ja. Det fantes også folk som brøt reglene.",
                "§8[ROCKTHATCLOCK] §fJeg mener fortsatt at systemet trengte tydelig ledelse.",
                "§8[ROCKTHATCLOCK] §fDu kan kalle det kaldt. Jeg kaller det ansvar.",
                "§8[ROCKTHATCLOCK] §fMen ikke forveksle en dårlig leder med en morder.");
            case "hms:1" -> List.of(
                "§8[ROCKTHATCLOCK] §fGamle nøkler kan overleve en profiloverføring.",
                "§8[ROCKTHATCLOCK] §f04-17 var en teknisk identifikator, ikke en personlig signatur.",
                "§8[ROCKTHATCLOCK] §fJeg ryddet i kontoene etter at HMS-systemet ble lagt om.",
                "§8[ROCKTHATCLOCK] §fDet var flere administratorer med tilgang til samme terminal.",
                "§8[ROCKTHATCLOCK] §fProtokollen viser en overføring, ikke hvem som fysisk var til stede.",
                "§8[ROCKTHATCLOCK] §fDu bør være forsiktig med å gjøre tilgang om til skyld.",
                "§8[ROCKTHATCLOCK] §fJeg har ingenting å skjule, men jeg vil ikke bli dømt på et tall.",
                "§8[ROCKTHATCLOCK] §fLes hele protokollen. Se spesielt på tidspunktet for kontrollen.");
            default -> List.of();
        };
        if (lines.isEmpty()) return false;
        ACTIVE.put(player.getUUID(), new Scene(lines, 0, 0,
            player.serverLevel().dimension().location().toString(), player.blockPosition(),
            SceneKind.QUESTION, interviewId == null ? "" : interviewId));
        return true;
    }

    public static boolean startFinale(ServerPlayer player) {
        if (player == null) return false;
        if (!JulModeService.isActive(player)) {
            player.displayClientMessage(Component.literal(
                "§7Start etterforskningen med /jul først."), true);
            return false;
        }
        if (!EasyNpcIntegration.isInvestigationComplete(player)) {
            player.displayClientMessage(Component.literal(
                "§7RockThatClock: «Du mangler fortsatt deler av tidslinjen.»"), false);
            return false;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.literal(
                "§7En annen samtale pågår. Vent før finalen starter."), false);
            return false;
        }
        List<String> lines = List.of(
            "§8[ROCKTHATCLOCK] §fDu har samlet sporene. Men forstår du dem?",
            "§8[ROCKTHATCLOCK] §fJeg var HMS. Jeg brukte navnet og bygde systemet.",
            "§8[ROCKTHATCLOCK] §fJeg misbrukte rettighetene. Klager ble begravd.",
            "§8[ROCKTHATCLOCK] §fNerdOmega hadde rett om klagene. Proxmiozz skjulte dem.",
            "§8[ROCKTHATCLOCK] §fGjennomgangen ville avslørt alt. Jeg skjulte sporene.",
            "§8[ROCKTHATCLOCK] §fKroppen var en stedfortreder. Ingen annen person døde.",
            "§8[ROCKTHATCLOCK] §fJeg flyttet navneplaten og nøkkelen. Jeg stanset klokken.",
            "§8[ROCKTHATCLOCK] §fNORDLYS-17 skjulte sporet. Xapham visste ikke innholdet.",
            "§c§l[ROCKTHATCLOCK] §fJeg drepte HMS – identiteten jeg selv hadde brukt.",
            "§8[ROCKTHATCLOCK] §fJeg angrer ikke. Serveren trenger kontroll.",
            "§c§l[ROCKTHATCLOCK] §fHMS er borte som navn. Men makten hans lever videre."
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
                    "§7Samtalen avbrutt. Snakk med NPC-en igjen for å starte på nytt."), false);
                continue;
            }
            if (scene.ticks() > 0) {
                ACTIVE.put(entry.getKey(), new Scene(scene.lines(), scene.nextLine(), scene.ticks() - 1,
                    scene.dimension(), scene.origin(), scene.kind(), scene.interviewId()));
                continue;
            }
            if (scene.nextLine() >= scene.lines().size()) {
                completeScene(player, scene);
                continue;
            }
            String line = scene.lines().get(scene.nextLine());
            MysterySavedData.get(player.serverLevel()).recordChatLine(player, line);
            player.displayClientMessage(Component.literal(line), false);

            int nextLine = scene.nextLine() + 1;
            if (nextLine >= scene.lines().size()) {
                // Finish on the final line; do not make the player wait another 4.5 seconds.
                completeScene(player, scene);
            } else {
                ACTIVE.put(entry.getKey(), new Scene(scene.lines(), nextLine, TICKS_BETWEEN_LINES,
                    scene.dimension(), scene.origin(), scene.kind(), scene.interviewId()));
            }
        }
    }

    private static void completeScene(ServerPlayer player, Scene scene) {
        ACTIVE.remove(player.getUUID());
        MysterySavedData data = MysterySavedData.get(player.serverLevel());
        if (scene.recordsInterviewOnCompletion()) {
            // A question is only marked as answered after every line has been delivered.
            data.recordInterview(player, scene.interviewId());
        }
        if (scene.revealsSolutionOnCompletion()) {
            // Only the actual finale may reveal the world's solution or award the keepsake.
            data.revealFinale();
            player.displayClientMessage(Component.literal(
                "§6§lSAKEN ER AVSLUTTET §8» §fRockThatClock har tilstått. Skriv /jul sak."), false);
            MysteryService.grantFinalReward(player);
        }
        ObjectiveHudService.showNow(player);
    }
}
