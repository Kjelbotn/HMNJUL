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
        NY HOVEDHISTORIE

        PREMISS
        HMS er funnet død i kontoret sitt på fjerde etasje i HMS HQ. Politiet vil lukke saken raskt. Det offisielle klokkeslettet passer ikke med vitneobservasjonen, adgangsloggen eller det som faktisk ligger igjen på åstedet.

        HMS styrte serveren gjennom frykt. Han kalte det orden: teleporterte spillere inn til inspeksjoner, åpnet baser og inventar, truet med å fjerne tilganger og håndhevet reglene etter hvem han likte. Klager ble borte. Noen ble redde. Andre begynte å samle dokumentasjon.

        RockThatClock var HMS – mannen bak navnet og systemet. Da en uavhengig gjennomgang ville avdekke gamle overtramp, valgte han å drepe HMS og iscenesette dødsfallet som en fremmed handling. Han ville fjerne den delen av historien som kunne felle ham, men beholde makten, rettighetene og ideologien. Dette er et faktisk drap i mysteriets fortelling. I finalen skal han si ordrett: «Jeg drepte HMS.»

        SANNHETEN ARRANGØREN MÅ HOLDE FAST VED
        • HMS misbrukte administratorrettigheter over lang tid.
        • NerdOmega ble utsatt for reelle, ugyldige inspeksjoner. Han har rett i dette, men trekker også slutninger han ikke kan bevise.
        • Proxmiozz visste at HMS misbrukte makten. Han lot det skje, lukket klager og brukte politiet til å dekke over egne handlinger. Rakettangrepet mot HMS HQ var ikke en legitim inspeksjon.
        • LFPSAS er kvinne. Hun ble utsatt for små, ydmykende inspeksjoner og så lys og en skikkelse ved HMS HQ. Hun så ikke ansiktet og skal aldri late som hun gjorde det.
        • Xapham flyttet en forseglet pakke etter en beskjed. Han visste ikke hva den inneholdt. Han må få en troverdig grunn til å innrømme dette: han fryktet å miste tilgang til serverrommet og arbeidet sitt.
        • RockThatClock forsvarer HMS fordi han forsvarer seg selv. Han mener fortsatt at HMS sin kontroll var nødvendig.
        • Ingen enkelt kvittering, initial eller klokke kan alene bevise drapet. Spillerne må bygge en tidslinje og konfrontere motsigelsene.

        KARAKTERENE
        PROXMIOZZ – Politimester med altfor stor tro på egen genialitet. Snakker pompøst, misforstår detaljer, bruker politisjargong feil og prøver å gjøre enhver tabbe til en «operativ vurdering». Under humoren ligger reell feighet og korrupsjon. Han lukket klagen mot HMS og skjulte rakettangrepet. Når spilleren legger fram bevis, begynner han å spøke; når bevisene blir konkrete, blir han sint og til slutt redd.
        
        NERDOMEGA – Konspiratorisk, mistenksom og jævlig grov i kjeften. Han tror først at alle er ute etter ham, og han banner fritt. Men han er ikke en komisk idiot: han har lagret logger, sett mønstre og oppdaget at HMS sine inspeksjoner ikke var lovlige. Han må lære spilleren forskjellen på «jeg vet» og «jeg tror». Han innrømmer at han hentet enkelte logger uten tillatelse og holdt tilbake en kopi fordi han ikke stolte på politiet.
        
        LFPSAS – Kvinne, varm og observant, men ikke naiv. Hun husker små detaljer: lyset i vinduet, en metallisk lyd, snø som var tråkket ned og at gangklokken gikk feil. Hun er redd for å bli dratt inn i saken fordi HMS tidligere brukte «rutinekontroller» til å ydmyke henne. Hun skal aldri bli redusert til en tilfeldig bjelle- eller henteoppgave.
        
        XAPHAM – Teknisk, presis og konfliktsky. Han dokumenterer alt, men slettet først en del av meldingshistorikken fordi han trodde han hadde brutt en rutine. Han flyttet pakken uten å kjenne innholdet. Spillerne må vise ham at de kan skille mellom det han gjorde og det han visste.
        
        ROCKTHATCLOCK – Behersket, høflig og nesten ubehagelig rolig. Han svarer med spørsmål, retter på ordvalg og forsøker å få spilleren til å tvile på egne konklusjoner. Han forsvarer HMS sine metoder som «nødvendige». Før finalen skal han aldri innrømme drapet eller gi bort fasiten. I siste scene slutter han å spille rollen: han innrømmer drapet, forklarer motivet og viser at han fortsatt mener kontrollen var verdt prisen.

        HISTORIEN – SJU AKTER, ÉN SAMMENHENGENDE ETTERFORSKNING

        AKT 1 – ET ÅSTED SOM IKKE STEMMER
        Start ved HMS HQ. Proxmiozz møter spillerne og vil ha saken lukket før juleavslutningen. Han peker dem mot åstedet og ber dem finne ut om HMS faktisk var alene.
        På kontoret finner spillerne vedlikeholdsloggen. Den viser aktivitet i fjerde etasje i en periode som skulle være tom, et notat om NORDLYS-17 og at en operatørøkt ble avsluttet med administrativ overføring. Det mangler en vanlig dødsregistrering i akkurat dette uttrekket, men det er ikke nok til å konkludere.
        Neste handling: ta loggen til NerdOmega. Han ber om originalen og viser at politiets tidslinje ikke stemmer med serverloggen.

        AKT 2 – KLAGEN SOM BLE BEGRAVD
        NerdOmega ber spillerne finne klagen sin i politiets arkiv. Den viser en konkret inspeksjon: HMS teleporterte ham inn, åpnet kister og krevde forklaring uten et dokumentert regelbrudd. En serverlogg bekrefter at inspeksjonen fant sted. Klagen ble lukket etter muntlig beskjed.
        Spilleren må legge klagen fram for Proxmiozz. Først tuller han det bort. Når spilleren viser loggen og den manglende signaturen, innrømmer han at han lukket saken. Han hevder at han «beskyttet stabiliteten».
        Neste handling: undersøk celle to og finn avhørsnotatet om nøkkel 04-17. Det knytter politiets manglende kontroll til den samme adgangskjeden som dukker opp senere.

        AKT 3 – VITNET I SNØEN
        LFPSAS forteller at hun så et varmt lys i fjerde etasje etter at bygget skulle være tomt. Hun hørte metall mot metall og så en urørlig skikkelse ved servicegangen. Hun kunne ikke se ansiktet. Hun så også at gangklokken viste et tidspunkt som ikke stemte med det hun hørte fra kirkeklokken.
        Spillerne finner vitnenotatet og sammenholder det med vedlikeholdsloggen. Det gir et tidsrom, ikke et navn.
        Neste handling: oppsøk Xapham med observasjonen av servicegangen. Han kjenner igjen en rute han selv ble bedt om å bruke.

        AKT 4 – PAKKEN SOM INGEN VILLE EIE
        Xapham viser den opprinnelige plantegningen og innrømmer at han la til en rød rute etter en melding fra en ukjent bestiller. Han flyttet en forseglet pakke på 17,4 kilo fra varemottaket. Han vet ikke hva den inneholdt.
        Spillerne finner kvitteringen og manifestet på sjørøverskipet. Vekten og den blå tauenden viser at det er samme pakke. Manifestet nevner en HMS-navneplate, en operatørnøkkel og NORDLYS-17.
        Neste handling: ta manifestet til Proxmiozz. Han kjenner igjen formuleringen «utenfor protokollen», men prøver å skylde på en underordnet.

        AKT 5 – PENGENE OG RAKETTENE
        Casinoets regnskap viser at betalingen for NORDLYS-17 ble delt i to og ført til «R.K.». Det beviser skjult betaling, ikke hvem R.K. er.
        Samtidig finner spillerne spor etter Proxmiozz sitt rakettangrep og en rapport som er endret etter hendelsen. Proxmiozz innrømmer at han skjøt mot HMS HQ, men hevder at det var for å «sikre området». Han visste at HMS brukte makt ulovlig og valgte å dekke over det.
        NerdOmega får regnskapet og skiller mellom fakta og teori: samme referanse, skjult betaling, ukjent mottaker. Han advarer spillerne mot å kalle R.K. morderen før de har mer.

        AKT 6 – KLOKKEN OG DEN GAMLE NØKKELEN
        I kjelleren finner spillerne kalibreringslappen bak veggklokken. Mekanismen kunne stoppe veggklokken mens serverloggen fortsatte. Merket R.K. og tre streker går igjen på regnskapet.
        I det tekniske rommet finner de operatørprotokollen: nøkkel 04-17 ble brukt under HMS-navnet og senere under R.K. En profiloverføring skjedde før den varslede gjennomgangen av gamle inspeksjoner var signert. Et revet navnefragment viser «Rock…Clock».
        RockThatClock blir konfrontert. Han forsvarer HMS, bagatelliserer klagene og prøver å få spillerne til å tro at NerdOmega fabrikerte alt. Han skal ikke tilstå ennå. Spilleren må levere en tidslinje som setter sammen klagen, vitneobservasjonen, pakken, betalingen, klokkekretsen og nøkkelprotokollen.
        
        AKT 7 – DEN SISTE FORKLARINGEN
        Når spillerne har funnet og koblet kjernebevisene, åpnes den siste samtalen med RockThatClock. Ikke gjør dette til en vanlig dialogmeny med en knapp som avslører alt. La scenen starte i chat, én melding av gangen, med 4,5 sekunder mellom hver.
        RockThatClock begynner rolig: han sier at spillerne har forstått papirene, men ikke menneskene bak dem. Han forsvarer HMS sine inspeksjoner som nødvendig orden. Spilleren får legge fram tidslinjen.
        Når motsigelsene er lagt fram, slutter han å benekte. Han sier tydelig: «Jeg drepte HMS.» Han forklarer at han var mannen bak HMS-navnet, at en gjennomgang ville avsløre overgrepene og ta fra ham kontrollen, og at han derfor drepte HMS og arrangerte sporene for å få det til å se ut som om noen andre sto bak. Han angrer ikke. Han mener fortsatt at HMS hadde rett i hvordan serveren skulle styres.
        Siste replikk: «HMS er død. Men makten han bygde, døde ikke med ham.»

        BEVIS – MAKS 10 OBLIGATORISKE
        1. hms_logg – åstedets server-/vedlikeholdslogg. Starter saken og viser avviket.
        2. cell_report – NerdOmegas konkrete klage og politiets lukkede sak. Viser maktmisbruk og tildekking.
        3. vitne_notat – LFPSAS sin observasjon. Gir tidsrom og retning, ikke identitet.
        4. skisse – Xaphams opprinnelige og endrede rute. Viser hvordan servicegangen ble brukt.
        5. leveranse – kvitteringen for 17,4 kg og blått tau. Identifiserer pakken fysisk.
        6. sjopiratskip_manifest – pakkeinnholdet og NORDLYS-17. Knytter pakken til HMS-navneplaten og nøkkelen.
        7. casino_regnskap – skjult betaling og R.K.-merket. Viser motiv/tildekking, ikke identitet alene.
        8. clockwork_note – manipulert veggklokke. Forklarer tidsavviket.
        9. operator_ledger – nøkkel 04-17, HMS/R.K. og profiloverføring før kontrollen.
        10. melding – siste tidsadvarsel som får spillerne til å kontrollere tidslinjen på nytt.

        Andre gamle spor kan beholdes som valgfrie tillegg. De skal aldri være krav for å fullføre historien, låse opp RockThatClock eller levere teori. Ikke lag nye lokasjoner eller dokumenter uten at de fyller et konkret hull i årsakskjeden.

        BEVISJOURNAL OG SPILLERENS ARBEID
        Hvert funn registreres automatisk i spillerens egen saksmappe. /jul bevis viser funnene gruppert etter tema. /jul bevis <id> viser:
        • Hva dokumentet faktisk viser.
        • Hva dokumentet ikke beviser.
        • Hvilket annet funn det kan sammenlignes med.
        • Hvem spilleren bør oppsøke og hvorfor.
        Spilleren skal kunne lese funnene på nytt. Å levere et dokument til en NPC skal lagre leveringen og utløse en unik reaksjon. NPC-en skal ikke bare si «takk»; den skal enten gi ny informasjon, innrømme noe, motsi et tidligere utsagn eller peke på en konkret neste handling.
        Feil teori eller feil kobling skal aldri slette bevis eller låse progresjonen. Gi et hint og la spilleren prøve igjen.
        /jul sak skal vise en enkel tidslinje og hvilke sammenhenger som fortsatt mangler. Ikke krev tjue deduksjonsquizzer. Maks fem sentrale koblinger er nok: klage→tildekking, vitne→tidsrom, pakke→manifest, betaling→R.K.-merke, klokke/nøkkel→RockThatClock.

        SCENEDIALOG I CHAT
        Samtaler som er markert som scene skal vises som separate chatmeldinger, ikke som én lang tekstblokk i EasyNPC-dialogen. Vent 4 500 ms mellom meldingene. Bruk server-tick-planlegging; aldri Thread.sleep eller blokkering av servertråden. Én aktiv scene per spiller. Avbryt ved logout, /jul leave, dimensjonsbytte eller hvis spilleren går for langt fra scenestedet. En avbrutt scene skal kunne startes på nytt. Viktige scener skal kunne leses igjen i saksjournalen.
        Vanlige spørsmål og valg kan fortsatt ligge i NPC-menyen, men hovedhistorien skal fortelles gjennom disse scenene.

        VIKTIG FOR ARRANGØREN
        Ikke avslør RockThatClock før siste akt. Ikke la NerdOmega vite mer enn bevisene hans gir dekning for. Ikke la LFPSAS identifisere en person hun ikke så. Ikke gjør Xapham til medskyldig når han bare flyttet pakken. Ikke la Proxmiozz bli en tilfeldig komisk figur uten konsekvenser. Og ikke la RockThatClock tilstå før spillerne faktisk har satt sammen tidslinjen.
        Hele mysteriet skal kunne spilles på én dag. Juletemaet skal ligge i miljø, språk og kontrasten mellom varme lys og kald makt – ikke i tilfeldige bjelleoppdrag.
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
