package no.bangerfabrikken.hmnsjulekalender;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

/** Supplies the administrator with in-game director and setup books. */
public final class AdminBookService {
    private static final int MAX_PAGE_CHARS = 230;

    private static final String STORY = """
        HVEM DREPTE HMS?
        REGIBOK – KUN FOR ARRANGØREN
        Versjon 1.0.0

        PREMISS
        En melding hevder at HMS ble funnet død i fjerde etasje på HMS HQ natten før juleavslutningen. En kroppslik figur ligger i rommet, men ingen har bekreftet identiteten. Etasjen skulle være tom. Vaktlisten sier én ting, serverloggen noe annet. En forseglet pakke er flyttet uten vanlig kvittering. Et vitne så lys og en urørlig skikkelse i snøværet, men ikke et ansikt.
        Etterforskningen starter som en adgangssak og blir gradvis en rekonstruksjon av en planlagt transport, en skjult betaling, en manipulert tidslinje og en gammel operatørnøkkel.
        Alle tjue bevissteder er én hovedhistorie. Ikke presenter åtte av dem som en ekstra etterforskning.

        SPILLERROLLEN
        Spillerne skal rekonstruere hendelsesforløpet. De må lete i verden, lese dokumenter, levere dem til riktige personer, velge seks avhørsretninger og løse tjue deduksjoner. NPC-ene gir informasjon, men de skal ikke fortelle spillerne hva de skal mene.
        Ikke bekreft eller avkreft teorier før spillerne har levert en fullstendig begrunnet anklage og administratoren har valgt å avsløre fasiten. Ikke la en kode, et serienummer eller et adgangsspor bli omtalt som bevis på en bestemt person.

        KAPITTEL 1 – EN LISTE MED HULL
        Start hos Proxmiozz på politistasjonen. Finn vaktlisten i vaktkontoret og legg den fram for ham. Velg én oppfølging: konfronter ham med at han lot HMS sine inspeksjoner fortsette, eller spør om rakettene han sendte mot HMS sin base.
        Finn deretter avhørsnotatet i celle to. Det viser at adgangsbrikke 04-17 ble meldt tilbake uten fysisk signatur. Lever notatet til Proxmiozz.
        Nå åpnes vedlikeholdsloggen på HMS HQ. Koble den til vaktlisten: loggen viser aktivitet, men ikke hvem som var i rommet. Lever den til NerdOmega ved basen.

        KAPITTEL 2 – LYS I SNØVÆRET
        NerdOmega ber deg velge mellom å kreve rådata eller å få se den eldre backupkopien. Finn den uferdige analysen på arbeidsbordet og lever den til ham. Gå så til labben. Tre teststasjoner sammenligner mørkeblå tråd, tre-strek-merket og to tidskilder. Koble laboratoriearket til HMS-loggen og lever det til NerdOmega.
        Finn LFPSAS sitt vitnenotat ute i snøen mellom huset hennes og NerdOmegas bygg. Hun så lys og en urørlig skikkelse, men ikke ansiktet. Hun kan ikke avgjøre om det var en person eller en utstillingsfigur. Koble notatet til loggen og lever det til henne. Velg om du vil bygge tillit og spørre hva hun hørte, eller spørre hvorfor hun ventet med å fortelle. Hun kan fortelle om en metallport som smalt, men ikke identifisere personen.

        KAPITTEL 3 – DEN GLEMTE BRIKKEN
        Finn inventarlisten ved HMS HQ. Koble den til avhørsnotatet: administrativ lukking er ikke fysisk retur. Lever inventarlisten til LFPSAS.
        Finn den opprinnelige skissen på Xaphams planleggingsbord. Koble den til inventarlisten. Den røde servicegangsruten er lagt til senere; det er en mulig adgangsvei, ikke et navn. Lever skissen til Xapham.
        Velg om du vil kreve originalfilen og versjonshistorikken eller konfrontere Xapham med at han flyttet pakken uten signatur.
        Finn leveringskvitteringen ved HMS HQ. Koble den til skissen og lever den til Xapham. Ta heisen ned til reaktorkontrollrommet. Strøm- og heisrapporten viser et kort spenningsfall og én tur uten registrert bruker. Reaktorsikkerheten ble ikke brutt. Lever rapporten til Xapham.

        KAPITTEL 4 – NORDLYS-17
        Gå tilbake til Proxmiozz og spør hva patruljen så ved sjørøverskipet etter stengetid. Finn manifestet i lasterommet. Vekt og tau knytter det til leveringskvitteringen. Lever manifestet til Proxmiozz.
        Bruk jetpack for å komme ned i Proxmiozz bryggerikjeller. Fraktboken viser en betaling ført som vedlikehold før den offisielle flyttingen, med samme vekt. Koble den til manifestet og lever den til Proxmiozz.
        Finn casinoets regnskapsside. Den viser to delbetalinger med NORDLYS-17 for å holde lasten ute av protokollen. Koble den til manifestet og HMS-loggen. Lever den til NerdOmega. Han understreker at R.K. kan være en kode, ikke et navn.
        Finn katalogen i Proxmiozz Militærmuseum. Den viser at R.K. var en roterende kontrollkode brukt av flere, og at serienummeret fulgte nøkkelbrikken – ikke personen. Koble katalogen til casino-regnskapet og lever den til Proxmiozz.

        KAPITTEL 5 – JULELYS OG GAMLE NAVN
        Finn karbonkopien av NerdOmegas advarsel bak disken i puben. Den advarer HMS mot servicegangen og NORDLYS-17, men beviser ikke at meldingen ble sendt. Koble den til analysen og lever den til NerdOmega. Han innrømmer at han holdt opplysningen tilbake.
        Gå ned i kjelleren på HMS HQ. Bak veggklokken finner du kalibreringslappen og redstone-mekanismen som kan forklare avviket i gangklokken. Redstone-kretsen kunne stoppe veggklokken mens serverloggen fortsatte. Koble den til HMS-loggen, casino-regnskapet og reaktorrapporten. Lever den til NerdOmega.
        Finn arkivkortet bak julegrana i BlockParty XMAS-lobbyen. Tre-strek-merket var arkivert før profiloverføringen. Koble kortet til kalibreringslappen og lever det til NerdOmega.

        KAPITTEL 6 – DEN SISTE GJESTEN
        Finn operatørprotokollen i det låste tekniske rommet på HMS HQ. Nøkkel 04-17 står ved både HMS og R.K. Protokollen viser at profiloverføringen skjedde før en varslet etterkontroll av gamle inspeksjonskommandoer var signert. Koble den til vedlikeholdsloggen og kalibreringslappen. Lever den til RockThatClock.
        Velg én oppfølging: spør rolig hvorfor nøkkelen fortsatt var aktiv, eller konfronter ham med navnefragmentet «Rock…Clock». Han skal være defensiv, særlig hvis han blir beskyldt for korrupsjon eller admin abuse, men ikke avsløre fasiten. Etterkontrollen gir spillerne et mulig motivspor: noen kunne ha ønsket å skjule hvem som sto bak gamle rettigheter før kontrollen startet. Ikke bekreft at dette motivet peker på én bestemt person.
        Finn arkivkortet ved arkivterminalen i BlockParty CLASSIC-lobbyen. Serienummer 04-17 matcher protokollen, men kortet er bare en read-only arkivkopi – ikke den aktive operatørnøkkelen. Koble kortet til protokollen og lever det til NerdOmega. Hvis /bp låser spilleren i en kamp eller hindrer uttak, brukes reservekopien i NerdOmegas lab.
        Siste dokument ligger i politistasjonens arkiv: en avbrutt melding som ber etterforskeren kontrollere det første klokkeslettet. Koble den til HMS-loggen og lever den til RockThatClock. Velg én siste oppfølging: konfronter ham med loggene eller la ham forklare inspeksjonene. Lever også vedlikeholdsloggen til ham.

        AVSLUTNING
        Spilleren åpner /jul sak. Alle tjue hovedbevis må være funnet, tjueen dokumentleveringer gjort, tjue deduksjoner løst og seks avhørsvalg tatt. Deretter leverer spilleren en begrunnet teori med /jul teori <navn> <begrunnelse>.
        Fasiten kan avsløres når etterforskningen er ferdig. Ikke skriv morderens navn i spillerbøker, NPC-dialog, skilt eller props.

        VALGFRITT
        LFPSAS kan be om tre messingbjeller i hagen. De gir en liten belønning, men er ikke del av drapssaken.
        """;

    private static final String SETUP = """
        JULEMYSTERIET – ADMINMANUAL
        FRA TOM VERDEN TIL FERDIG TESTSPILL
        Minecraft 1.21.1 · NeoForge 21.1.265 · Java 21 · Mod 1.0.0

        1. FØR DU STARTER
        Ta backup av verden. Installer Minecraft 1.21.1, NeoForge 21.1.265, Java 21, HMNs Julekalender 1.0.0 og Easy NPC Core 7.22.2 på server og klienter. Easy NPC Config UI 7.22.2 anbefales. FTB Chunks er valgfritt.
        Start serveren én gang og kontroller at den laster uten feil.

        2. FAST BYGG ELLER MIDLERTIDIG PROP?
        Vegger, gulv, tak, trapper, dører, fengselsceller, reaktorrom, skip, casino, museum, bryggeri og pub er permanent verdensbygg. De blir stående utenfor /jul.
        Midlertidige sceneting registreres som props. De skjules for spillere uten /jul og vises for spillere som har startet mysteriet.
        Bevismarkører er virtuelle kister. Ikke plasser permanente item frames, bøker eller kister som bevis.

        3. BYGG ALLE STEDENE
        Politistasjon: vaktkontor, fengselsceller i første etasje (celle to), arkivskap.
        HMS HQ: HMS sitt kontor og åsted i fjerde etasje, varemottak, lager/inventarområde, kjeller med veggklokke og redstone-krets, samt låst teknisk rom ved fjerde etasje.
        NerdOmegas base: arbeidsbord og lab med tre teststasjoner.
        LFPSAS sitt hus: hage og snøsti mellom huset og NerdOmegas bygg.
        Xaphams base: planleggingsbord og heis ned til reaktorkontrollrom.
        Sentrum: sjørøverskip med lasterom, casino med regnskapsområde, Militærmuseum med kataloghylle, Proxmiozz bryggeri med jetpack-kjeller og Ye Old Bitch.
        BlockParty: XMAS-lobby med stor gran; CLASSIC-lobby med arkivterminal.
        Test at alle rom er tilgjengelige. Test heis, jetpack, dører og /bp før arrangementet.

        4. OPPRETT DE FEM SAMTALE-NPC-ENE
        Opprett Easy NPC-er med nøyaktige navn:
        Proxmiozz – politistasjonen.
        NerdOmega – basen.
        LFPSAS – huset/hagen.
        Xapham – serverbasen.
        RockThatClock – HMS HQ, kjelleren ved veggklokken og redstone-mekanismen.
        Stå ved hver figur og kjør /jul admin npc bind-nearest.
        NPC-dialoger opprettes automatisk hvis figuren ikke har en egen samtale. Kontroller at moddens spørsmål og «Legg fram dokument»-meny vises.
        Anbefalte kopier for å redusere løping: Proxmiozz ved skip, museum og bryggeri; NerdOmega i lab, casino og pub; Xapham i reaktorkontrollrommet. Kopier med samme navn deler spillerens fremdrift. Bind hver kopi.

        VALGFRIE FØLGE-RUTER FOR NPC-ER
        Dialogknappen «Følg meg langs den oppsatte ruten» vises først når den aktuelle NPC-en har en gyldig rute. Rutene er valgfrie; spillerne kan alltid gå til stedene selv.
        Scene-ID-er som dialogene bruker:
        proxmiozz_office – Proxmiozz sitt kontor.
        nerdomega_bunker – NerdOmegas base.
        lfpsas_garden – LFPSAS sin hage/notatsted.
        xapham_serverroom – Xaphams serverrom.
        rockthatclock_basement – RockThatClock i kjelleren ved veggklokken.
        proximozz_city – Proxmiozz sin rute til sentrum og sjørøverskipet.
        Opprett rute mens du står ved startpunktet: /jul admin npc path start <scene>, gå til hvert ønsket punkt og bruk /jul admin npc path add <scene>. Sett en ventetekst på et punkt med /jul admin npc path stop <scene> <punkt> <instruksjon>. Se ruten med /jul admin npc path list <scene>.
        En ventetekst gjør at NPC-en stopper og venter til spilleren når neste punkt. Bruk dette ved heis eller andre overganger: legg ett punkt på inngangssiden, sett ventetekst der, og legg neste punkt der spilleren kommer ut. Alle punkter i samme rute må være i samme dimensjon. NPC-en må stå nær rutens første punkt når spilleren starter følgingen; fjernkopier kan ikke starte hoved-NPC-ens rute.
        Spesialkrav for proximozz_city: minst fire punkter i samme dimensjon, med ventetekst på punkt 1 og punkt 3. Uten dette vises ikke by-ruteknappen i dialogen.
        Dører må registreres for at spillere i /jul skal kunne åpne dem. Se på hver dør/falluke/port spillerne må bruke i mysteriet og bruk /jul admin door add. Registrer også dører NPC-rutene må passere. Uregistrerte dører blokkeres i /jul-modus. NPC-ruter åpner registrerte dører automatisk mens NPC-en går; de blir ikke automatisk lukket igjen.

        5. LAG HMS-KROPPEN OG NPC-PROPS
        Kroppen: opprett en Easy NPC med det nøyaktige navnet HMS. Velg en humanoid modell og sovende/liggende pose. Plasser kroppen i kontoret i fjerde etasje, slå av AI og bind den med /jul admin npc bind <targets>. Kommandoen setter automatisk sovende/liggende positur, slår av AI og gjør figuren taus. Legg gjerne en paper- eller written_book-rekvisitt på skrivebordet eller ved kroppen. Dette er ren scenografi; det faktiske hovedbeviset er den virtuelle hms_logg-kisten i nærheten. Ikke kall kroppen RockThatClock.
        Andre figurer/props: opprett Easy NPC-modeller, gi dem utstyr fra faktiske Minecraft-items og kjør /jul admin npc bind-prop <targets>. De får ingen dialog og vises bare i /jul.
        Gode items som rekvisitter: bell, paper, book, clock, map, compass, redstone, tripwire hook, string, blue dye, red dye, gold nugget og glow berries.
        Minecraft har ingen standard julekule-item. Bruk red dye, green dye eller gold nugget som symbolsk pynt på en Easy NPC-prop. Bruk spruce leaves/logs og snø som permanent juletre/omgivelser.

        6. BLOKKPROPS SOM KAN SKJULES TRYGT
        Kommandoen /jul admin prop add registrerer blokken du ser på som skjult prop. Blokken må være gjennomtrengelig, uten kollisjon og uten block entity. Dette hindrer usynlige vegger.
        Gode vanilla-blokker å bruke: redstone dust, torch, redstone torch, soul torch, glow lichen, vine, short grass, fern, dead bush og små blomster. De må være uten kollisjon og uten block entity. En plassert bell-blokk kan ikke skjules, men bell-itemet kan brukes som utstyrsrekvisitt på en Easy NPC.
        Bruk dem til små scenedetaljer: redstoneledning ved kontrollpanelet, lysmarkør ved servicegangen eller vegetasjon ved skjulte søkepunkter.
        Ikke registrer chest, barrel, lectern, furnace, lantern, candle, bell-blokk, iron bars, glass, fence, stair eller andre blokker med kollisjon eller block entity. De kan være permanent del av arkitekturen, men ikke skjulte props. I /jul er vanlige blokkinteraksjoner sperret, bortsett fra beviskister og registrerte dører/falluker/porter. Ikke bygg nødvendige oppgaver rundt knapper eller spaker.
        VIKTIG – BYGG FØRST, REGISTRER ETTERPÅ:
        Du kan IKKE bygge eller plassere blokker mens /jul er aktiv. Modden sperrer vanlig blokkplassering og blokkbrudd for å beskytte mysteriet.
        1) La /jul være AV. Bygg ferdig dekorblokken i verden på vanlig måte.
        2) Skriv /jul for å gå inn i mysteriet. Den ferdigbygde, uregistrerte blokken skal fortsatt være synlig for deg.
        3) Se direkte på dekorblokken og kjør /jul admin prop add. Da skjules den for spillere som ikke er i /jul, mens du fortsatt ser den.
        4) Ikke skriv /jul leave hvis du vil kontrollere prop-en; utenfor mysteriet skal den være skjult også for deg.
        Hvis du vil ENDRE en registrert prop: gå inn i /jul, se på den og bruk /jul admin prop remove. Skriv /jul leave, bygg om blokken, gå inn i /jul igjen og registrer den på nytt med /jul admin prop add.
        Oversikt: /jul admin prop list. Modden sletter aldri den ekte blokkposisjonen; den sender bare en spiller-spesifikk visning: luft utenfor /jul og den ekte blokken i /jul.

        7. PLASSER DE TJUE BEVISENE
        Surface: se på en solid støtteblokk med luft rett over. Kjør /jul admin evidence place <id> surface. En virtuell kiste vises i luftblokken over støtten når sporet låses opp.
        Buried: se på en dekkblokk og kjør /jul admin evidence place <id> buried. Spilleren bruker spade på akkurat den blokken. Klienten viser en virtuell kiste på stedet bare for den spilleren; den delte verdensblokken brytes ikke, så andre spillere ser ingen hull.
        Dekkblokker: gressblokk, jord, grov jord, rotfestet jord, podsol, mycel, sand, rød sand, grus, snø eller snøblokk. Sørg for luft over ankeret. Ikke la nedgravde søkeområder overlappe; hold minst sju blokker mellom dem.
        Plasser:
        vaktliste – politistasjonens vaktkontor, surface.
        cell_report – celle to, under benken, buried.
        hms_logg – HMS HQ, kontoret i fjerde etasje ved åstedet/skrivebordet, surface eller buried.
        analyse – NerdOmegas arbeidsbord, surface.
        lab_samples – NerdOmegas lab, ved teststasjonene, surface.
        vitne_notat – snøen mellom LFPSAS sitt hus og NerdOmegas bygg, buried.
        inventar – HMS HQ, lager/inventar, surface.
        skisse – Xaphams planleggingsbord, surface.
        leveranse – HMS HQ, varemottaket, buried.
        reactor_report – Xaphams kontrollrom ved reaktoren, surface.
        sjopiratskip_manifest – sjørøverskipets lasterom, buried.
        brewery_ledger – bryggerikjelleren ved pakkebenken, buried.
        casino_regnskap – casinoets regnskapsområde, surface.
        museum_catalog – Militærmuseets kataloghylle, surface.
        pub_note – NerdOmegas pub, bak disken, buried.
        clockwork_note – bak veggklokken i kjelleren på HMS HQ, buried.
        xmas_symbol – XMAS-lobbyen bak julegrana, surface.
        operator_ledger – HMS HQ, teknisk rom, buried.
        classic_token – CLASSIC-lobbyen ved arkivterminalen, surface.
        melding – politistasjonens arkivskap, buried.
        Rekkefølgen her er for plassering, ikke spillprogresjon. Modden styrer når hvert bevis blir tilgjengelig.

        8. BLOCKPARTY CLASSIC – RESERVE
        Test /bp med vanlig spillerkonto. Hvis lobbyen starter kamp eller låser spilleren inne, ikke tving dem til å bryte BlockParty. Fjern/unngå CLASSIC-plasseringen og plasser classic_token som reserve i NerdOmegas lab. Bruk én aktiv plassering om gangen.

        9. KONTROLLER OPPSETTET
        Kjør /jul admin setup. Du skal se 20/20 hovedbevis og 5/5 samtale-NPC-er. Kontrollen viser også antall registrerte props.
        Kjør /jul admin evidence list og /jul admin prop list.
        NPC-er i chunks som ikke er lastet kan vises som manglende. Reis til området og kjør kontrollen på nytt.

        10. TEST PROP-SYNLIGHET
        Bruk to kontoer. Konto A skriver /jul. Konto B står utenfor /jul.
        • Konto A skal se HMS-kroppen, Easy NPC-props, registrerte blokkprops og tilgjengelige beviskister.
        • Konto B skal ikke se registrerte props eller virtuelle bevismarkører.
        • Når A skriver /jul leave, skal props forsvinne igjen.
        • Når A logger ut, skal /jul-modus ikke bli hengende.
        • Spillere skal kunne gå gjennom registrerte blokkprops. Hvis en blokk har kollisjon, avviser kommandoen den.
        Arkitektur er ikke prop og blir stående. Bare registrerte sceneting og bevismarkører er spillerstyrt.

        11. TEST HELE HISTORIEN
        Kjør /jul admin reset <spiller> for testkontoen. Testkontoen skriver /jul.
        Test første oppgave hos Proxmiozz, vaktliste, første avhørsvalg, celle to, avhørsnotat, HMS-logg og NerdOmega.
        Fortsett i oppgitt rekkefølge. Etter hvert funn: les boka, løs deduksjonen når den dukker opp, lever til riktig NPC og ta ett avhørsvalg når det blir bedt om.
        Test alle tjue deduksjoner. Feil svar skal gi hint og nytt forsøk. /jul sak viser brettet igjen hvis spilleren gikk glipp av et spørsmål.
        Test /jul koordinater på surface og buried. Test at markøren bare vises for spilleren som har låst opp beviset.
        Test alle registrerte dører og falluker med en vanlig spillerkonto i /jul, både med og uten NPC-ruter. Test heisen, jetpack, BlockParty XMAS og CLASSIC-reserven.
        Test at RockThatClock ikke vises før kapittel 6. Test at alle props skjules utenfor /jul.
        Teori skal først kunne leveres etter 20 funn, 21 leveringer, 20 deduksjoner og 6 avhørsvalg.

        12. SPILLERKOMMANDOER
        /jul – start/gjenoppta.
        /jul status – fremdrift og neste steg.
        /jul luke – aktivt kapittel og oppgave.
        /jul koordinater – koordinater til neste tilgjengelige bevis.
        /jul bevis – liste funn.
        /jul bevis <id> – les funn.
        /jul sak – saksoversikt og deduksjoner.
        /jul teori – vis egen teori.
        /jul teori <navn> <begrunnelse> – lever teori når saken er komplett.
        /jul tips – få et kontekstuelt hint om neste handling.\n        /jul bp classic|xmas – reis til en konfigurert BlockParty-arena.\n        /jul back – returner til posisjonen du hadde før arena-reisen.\n        /jul leave – avslutt /jul; fremdriften beholdes.

        13. ADMIN-KOMMANDOER
        /jul admin bp set classic|xmas – lagre arenaens ankomstposisjon der administratoren står.\n        /jul admin bok handling – regibok.
        /jul admin bok oppsett – denne manualen.
        /jul admin npc bind-nearest – bind samtale-NPC.
        /jul admin npc bind <targets> – bind valgt NPC; HMS blir kropp-prop.
        /jul admin npc bind-prop <targets> – bind Easy NPC som taus prop.
        /jul admin evidence list – bevisplasseringer.
        /jul admin evidence place <id> surface|buried – plasser virtuelt bevis.
        /jul admin evidence remove <id> – fjern bevisplassering.
        /jul admin prop add/remove/list – administrer skjulte blokkprops.
        /jul admin setup – kontroller oppsett.
        /jul admin reset <spiller> – nullstill én spiller.
        /jul admin fasit – privat fasitstatus.
        /jul admin fasit reveal – publiser den globale fasiten når spillerne er klare.
        /jul admin fasit set <morder> <forklaring> – konfigurer fasiten manuelt hvis du må overstyre standardoppsettet.
        /jul admin guide – vis den korte oppsettsguiden i chat.
        /jul admin door add/remove/list – dører spillere og NPC-er kan åpne i /jul.
        /jul admin npc path ... – valgfrie NPC-ruter.

        14. FEILSØKING
        Bevis vises ikke: kontroller /jul, neste steg, dimensjon, koordinater, ledig luft over surface-anker og riktig buried-dekkblokk.
        NPC vises ikke: kontroller binding, kapittel og at chunken er lastet.
        Prop vises utenfor /jul: kontroller /jul admin prop list eller at Easy NPC-en ble bundet med bind-prop.
        Prop kan ikke registreres: den har kollisjon eller block entity. Velg redstone dust, torch, glow lichen, vine eller en annen gjennomtrengelig blokk.
        BlockParty-arenaen er ikke satt: stå på ønsket ankomstblokk og bruk /jul admin bp set classic eller /jul admin bp set xmas.\n        /jul back mangler returposisjon: bruk /jul bp classic eller /jul bp xmas for å opprette en ny returposisjon.
        Ikke slett SavedData for å løse en enkelt spillerfeil. Bruk /jul admin reset <spiller>.

        15. FASIT
        Hele historien, inkludert fasiten, kan testes og spilles samme dag.
        /jul admin fasit viser status. /jul admin fasit reveal publiserer fasiten når etterforskningen er ferdig.
        Ikke legg fasiten i spillerbøker, NPC-dialog, skilt eller props før avsløringen.
        """;

    private AdminBookService() {}

    public static int giveStory(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Bøkene må gis til en spiller. Stå i spillet og bruk kommandoen."));
            return 0;
        }
        return give(player, "Hvem drepte HMS?", STORY);
    }

    public static int giveSetup(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Bøkene må gis til en spiller. Stå i spillet og bruk kommandoen."));
            return 0;
        }
        return give(player, "Julemysteriet – Oppsett", SETUP);
    }

    private static int give(ServerPlayer player, String title, String text) {
        if (player == null) return 0;
        List<Filterable<Component>> pages = splitPages(text).stream()
            .map(page -> Filterable.<Component>passThrough(Component.literal(page)))
            .toList();
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
            Filterable.passThrough(title), "FTB HMN", 0, pages, true));
        book.set(DataComponents.CUSTOM_NAME, Component.literal("§6" + title));
        if (!player.getInventory().add(book)) player.drop(book, false);
        player.displayClientMessage(Component.literal(
            "§aDu har fått boka §f" + title + "§a (" + pages.size() + " sider)."), false);
        return 1;
    }

    /** Keeps every written-book page below Minecraft's 256-character page limit. */
    private static List<String> splitPages(String text) {
        List<String> pages = new ArrayList<>();
        StringBuilder page = new StringBuilder();
        for (String paragraph : text.strip().split("\\n\\s*\\n")) {
            StringBuilder paragraphPage = new StringBuilder();
            for (String word : paragraph.trim().split("\\s+")) {
                if (word.isEmpty()) continue;
                int extra = paragraphPage.length() == 0 ? word.length() : word.length() + 1;
                if (paragraphPage.length() + extra > MAX_PAGE_CHARS) {
                    if (page.length() > 0) {
                        pages.add(page.toString());
                        page.setLength(0);
                    }
                    if (paragraphPage.length() > 0) {
                        pages.add(paragraphPage.toString());
                        paragraphPage.setLength(0);
                    }
                }
                if (paragraphPage.length() > 0) paragraphPage.append(' ');
                paragraphPage.append(word);
            }
            if (paragraphPage.length() > 0) {
                if (page.length() > 0 && page.length() + paragraphPage.length() + 2 > MAX_PAGE_CHARS) {
                    pages.add(page.toString());
                    page.setLength(0);
                }
                if (page.length() > 0) page.append("\n\n");
                page.append(paragraphPage);
            }
        }
        if (page.length() > 0) pages.add(page.toString());
        if (pages.size() > 100) throw new IllegalStateException("Adminboken overskrider Minecrafts grense på 100 sider.");
        return List.copyOf(pages);
    }
}
