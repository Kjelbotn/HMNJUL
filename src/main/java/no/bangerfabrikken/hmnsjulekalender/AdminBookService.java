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
        HMS blir funnet i en tilsynelatende død tilstand på kontoret sitt i fjerde etasje i HMS HQ. Politiet vil lukke saken raskt. Kroppen er en stedfortrederfigur, men spillerne skal ikke vite det i starten. Det offisielle klokkeslettet passer ikke med vitneobservasjonen, adgangsloggen eller det som faktisk ligger igjen på åstedet.

        HMS styrte serveren gjennom frykt. Han kalte det orden: teleporterte spillere inn til inspeksjoner, åpnet baser og inventar, truet med å fjerne tilganger og håndhevet reglene etter hvem han likte. Klager ble borte. Noen ble redde. Andre begynte å samle dokumentasjon.

        RockThatClock var personen bak HMS-navnet og kontrollsystemet. Da en uavhengig gjennomgang truet med å avsløre overgrepene og ta fra ham makten, avsluttet han HMS-identiteten, fjernet avataren og iscenesatte et drap for å få alle til å lete etter en annen gjerningsperson. Det finnes ikke en separat drept HMS-person: «Jeg drepte HMS» betyr at han drepte identiteten han selv hadde bygget og brukt.

        SANNHETEN ARRANGØREN MÅ HOLDE FAST VED
        • HMS misbrukte administratorrettigheter over lang tid.
        • NerdOmega ble utsatt for reelle, ugyldige inspeksjoner. Han har rett i dette, men trekker også slutninger han ikke kan bevise.
        • Proxmiozz visste at HMS misbrukte makten. Han lot det skje, lukket klager og brukte politiet til å dekke over egne handlinger. Rakettangrepet mot HMS HQ var ikke en legitim inspeksjon.
        • LFPSAS er kvinne, varm og observant. Hun så lys og en skikkelse ved HMS HQ, men ikke ansiktet. Hun skal aldri identifisere noen hun ikke så.
        • Xapham er teknisk og konfliktsky. Han flyttet en forseglet pakke etter en beskjed som så ut til å komme fra en intern konto han stolte på. Han åpnet den ikke og visste ikke hva den inneholdt.
        • RockThatClock forsvarer HMS fordi han forsvarer seg selv. Han mener fortsatt at HMS sin kontroll var nødvendig.
        • Ingen enkelt kvittering, initial eller klokke kan alene bevise drapet. Spillerne må bygge en tidslinje og konfrontere motsigelsene.

        KARAKTERENE
        PROXMIOZZ – Politimester med altfor stor tro på egen genialitet. Snakker pompøst, misforstår detaljer, bruker politisjargong feil og prøver å gjøre enhver tabbe til en «operativ vurdering». Under humoren ligger reell feighet og korrupsjon. Han lukket klagen mot HMS og skjulte rakettangrepet. Når spilleren legger fram bevis, begynner han å spøke; når bevisene blir konkrete, blir han sint og til slutt redd.
        
        NERDOMEGA – Konspiratorisk, mistenksom og jævlig grov i kjeften. Han tror først at alle er ute etter ham, og han banner fritt. Men han er ikke en komisk idiot: han har lagret logger, sett mønstre og oppdaget at HMS sine inspeksjoner ikke var lovlige. Han må lære spilleren forskjellen på «jeg vet» og «jeg tror». Han innrømmer at han hentet enkelte logger uten tillatelse og holdt tilbake en kopi fordi han ikke stolte på politiet.
        
        LFPSAS – Kvinne, varm og observant, men ikke naiv. Hun husker små detaljer: lyset i vinduet, et kort metallisk klikk, snø som var tråkket ned og at gangklokken gikk feil. Hun er redd for å bli dratt inn i saken fordi HMS tidligere brukte «rutinekontroller» til å ydmyke henne. Hun skal aldri bli redusert til en tilfeldig bjelle- eller henteoppgave.
        
        XAPHAM – Teknisk, presis og konfliktsky. Han dokumenterer alt, men slettet først en del av meldingshistorikken fordi han trodde han hadde brutt en rutine. Han flyttet pakken uten å kjenne innholdet. Spillerne må vise ham at de kan skille mellom det han gjorde og det han visste.
        
        ROCKTHATCLOCK – Behersket, høflig og nesten ubehagelig rolig. Han svarer med spørsmål, retter på ordvalg og forsøker å få spilleren til å tvile på egne konklusjoner. Han forsvarer HMS sine metoder som «nødvendige». Før finalen skal han aldri innrømme drapet eller gi bort fasiten. I siste scene slutter han å spille rollen: han innrømmer drapet, forklarer motivet og viser at han fortsatt mener kontrollen var verdt prisen.

        HISTORIEN – SJU DRAMATISKE AKTER, SEKS SPILLKAPITLER
        I spillet samles akt 1–2 i kapittel 1. Akt 3 er kapittel 2, akt 4 dekker kapittel 3–4, akt 5 og første del av akt 6 dekker kapittel 5, og resten av akt 6 sammen med akt 7 er kapittel 6. Dette følger de faktiske progresjonskravene.

        AKT 1 – ET ÅSTED SOM IKKE STEMMER
        Spillerne starter på HMS HQ, ved åstedet i fjerde etasje. På kontoret finner de vedlikeholdsloggen. Den viser aktivitet i fjerde etasje i en periode som skulle være tom, et notat om NORDLYS-17 og at en operatørøkt ble avsluttet med administrativ overføring. Det mangler en vanlig dødsregistrering i akkurat dette uttrekket, men det er ikke nok til å konkludere.
        Neste handling: ta loggen til NerdOmega. Han ber om originalen og viser at systemtid ikke nødvendigvis er det samme som faktisk hendelsestid. Proxmiozz blir viktig når spillerne senere finner klagen i celle to.

        AKT 2 – KLAGEN SOM BLE BEGRAVD
        Spillerne finner én samlet saksmappe i celle to: NerdOmegas konkrete klage på en inspeksjon uten dokumentert grunnlag, nattvaktens notat om nøkkel 04-17 som ble meldt tilbake uten signatur, og registreringen av at saken ble lukket etter muntlig beskjed.
        Spilleren legger dette ene dokumentet fram for Proxmiozz. Først tuller han det bort. Når spilleren peker på den manglende signaturen, innrømmer han at han lukket saken. Han hevder at han «beskyttet stabiliteten».
        Neste handling: oppsøk LFPSAS og få henne til å bekrefte hva hun faktisk så – og hva hun ikke kunne se.

        AKT 3 – VITNET I SNØEN
        LFPSAS forteller at hun så et varmt lys i fjerde etasje etter at bygget skulle være tomt. Hun hørte et kort metallisk klikk og så en urørlig skikkelse ved servicegangen. Hun kunne ikke se ansiktet. Hun la merke til at gangklokken viste et tidspunkt som ikke stemte etter et strømblink.
        Spillerne finner vitnenotatet og sammenholder det med vedlikeholdsloggen. Det gir et tidsrom, ikke et navn.
        Neste handling: oppsøk Xapham med observasjonen av servicegangen. Han kjenner igjen en rute han selv ble bedt om å bruke.

        AKT 4 – PAKKEN SOM INGEN VILLE EIE
        Xapham viser den opprinnelige plantegningen og innrømmer at han la til en rød rute etter en melding fra en ukjent bestiller. Han flyttet en forseglet pakke på 17,4 kilo fra varemottaket. Han vet ikke hva den inneholdt.
        Spillerne finner kvitteringen og manifestet på sjørøverskipet. Vekten og den blå tauenden viser at det er samme pakke. Manifestet nevner en HMS-navneplate, en operatørnøkkel og NORDLYS-17.
        Neste handling: ta manifestet til Proxmiozz. Han kjenner igjen formuleringen «utenfor protokollen», men prøver å skylde på en underordnet.

        AKT 5 – PENGENE OG RAKETTENE
        Casinoets regnskap viser at betalingen for NORDLYS-17 ble delt i to og ført til «R.K.». Det beviser skjult betaling, ikke hvem R.K. er.
        Proxmiozz innrømmer i samtalen at han skjøt raketter mot HMS HQ etter en av HMS sine inspeksjoner, og at han skjulte hendelsen fordi han ikke ville ha en rapport på seg. Dette viser korrupsjonen hans, men plasserer ham ikke ved åstedet.
        NerdOmega får regnskapet og skiller mellom fakta og teori: samme referanse, skjult betaling, ukjent mottaker. Han advarer spillerne mot å kalle R.K. morderen før de har mer.

        AKT 6 – KLOKKEN OG DEN GAMLE NØKKELEN
        I kjelleren finner spillerne kalibreringslappen bak veggklokken. Mekanismen kunne stoppe veggklokken mens serverloggen fortsatte. Merket R.K. og tre streker går igjen på regnskapet.
        I det tekniske rommet finner de operatørprotokollen: nøkkel 04-17 ble brukt under HMS-navnet og senere under R.K. En profiloverføring skjedde før den varslede gjennomgangen av gamle inspeksjoner var signert. Et revet navnefragment viser «Rock…Clock».
        RockThatClock blir konfrontert. Han forsvarer HMS, bagatelliserer klagene og prøver å få spillerne til å tro at NerdOmega fabrikerte alt. Han skal ikke tilstå ennå. Spilleren må levere en tidslinje som setter sammen klagen, vitneobservasjonen, pakken, betalingen, klokkekretsen og nøkkelprotokollen.
        
        AKT 7 – DEN SISTE FORKLARINGEN
        Når spillerne har funnet og koblet kjernebevisene, åpnes den siste samtalen med RockThatClock. Ikke gjør dette til en vanlig dialogmeny med en knapp som avslører alt. La scenen starte i chat, én melding av gangen, med 4,5 sekunder mellom hver.
        RockThatClock begynner rolig: han sier at spillerne har forstått papirene, men ikke menneskene bak dem. Han forsvarer HMS sine inspeksjoner som nødvendig orden. Spilleren får legge fram tidslinjen.
        Når motsigelsene er lagt fram, slutter han å benekte. Han sier tydelig: «Jeg drepte HMS.» Han forklarer at RockThatClock var HMS, at en gjennomgang ville avsløre overgrepene og ta fra ham kontrollen, og at han derfor avsluttet HMS-identiteten og iscenesatte et falskt drap med stedfortrederfiguren på kontoret. Det finnes ikke en separat drept HMS-person. Han angrer ikke. Han mener fortsatt at kontrollsystemet var nødvendig.
        Siste replikk: «HMS er borte som navn. Men makten han bygde, døde ikke med ham.»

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

        Den gamle bevisrekken er fjernet. Bare disse ti dokumentene finnes i den nye hovedhistorien; ikke plasser eller bruk eldre bevis-ID-er.

        BEVISJOURNAL OG SPILLERENS ARBEID
        Hvert funn registreres automatisk i spillerens egen saksmappe. /jul bevis viser alle registrerte dokumenter. /jul bevis <id> viser:
        • Hva dokumentet faktisk viser.
        • Hva dokumentet ikke beviser.
        • Hvilket annet funn det kan sammenlignes med.
        • Hvem spilleren bør oppsøke og hvorfor.
        Spilleren skal kunne lese funnene på nytt med /jul bevis <id> og lese samtaler på nytt med /jul samtaler [side]. Å levere et dokument til en NPC skal lagre leveringen og utløse en unik reaksjon. NPC-en skal ikke bare si «takk»; den skal enten gi ny informasjon, innrømme noe, motsi et tidligere utsagn eller peke på en konkret neste handling.
        Feil teori eller feil kobling skal aldri slette bevis eller låse progresjonen. Gi et hint og la spilleren prøve igjen.
        /jul sak skal vise en enkel tidslinje og hvilke sammenhenger som fortsatt mangler. Ikke krev deduksjonsquizzer utover de fem hovedkoblingene: `hms_logg` ↔ `vitne_notat` (tidsrom), `leveranse` ↔ `sjopiratskip_manifest` (samme pakke), `sjopiratskip_manifest` ↔ `casino_regnskap` (skjult betaling), `hms_logg` ↔ `clockwork_note` (klokkeavvik), `clockwork_note` ↔ `operator_ledger` (nøkkel/identitet). `cell_report` dokumenterer klagen og tildekkingen separat.

        OBJECTIVE-FELT OVER HOTBAREN
        Når /jul er aktiv, vises én kort OBJECTIVE-linje over hotbaren.
        Den oppdateres ved nye bevis, dokumentleveringer og løste koblinger.
        Hold teksten til én kort handling. Full forklaring vises med /jul luke,
        og nøyaktige søkepunkter med /jul koordinater.
        Skjul HUD-linjen mens en tidsstyrt NPC-scene spiller.

        SCENEDIALOG I CHAT
        Samtaler som er markert som scene skal vises som separate chatmeldinger, ikke som én lang tekstblokk i EasyNPC-dialogen. Vent 4 500 ms mellom meldingene. Bruk server-tick-planlegging; aldri Thread.sleep eller blokkering av servertråden. Én aktiv scene per spiller. Avbryt ved logout, /jul leave, dimensjonsbytte eller hvis spilleren går for langt fra scenestedet. En avbrutt scene skal kunne startes på nytt. NPC-meldinger og scener skal kunne leses igjen med /jul samtaler [side].
        NPC-menyen skal bare brukes til å velge spørsmål eller dokument. Alle svar, reaksjoner og hovedscener skal vises som separate chatmeldinger.

        VIKTIG FOR ARRANGØREN
        Ikke avslør RockThatClock før siste akt. Ikke la NerdOmega vite mer enn bevisene hans gir dekning for. Ikke la LFPSAS identifisere en person hun ikke så. Ikke gjør Xapham til medskyldig når han bare flyttet pakken. Ikke la Proxmiozz bli en tilfeldig komisk figur uten konsekvenser. Og ikke la RockThatClock tilstå før spillerne faktisk har satt sammen tidslinjen.
        Hele mysteriet skal kunne spilles på én dag. Juletemaet skal ligge i miljø, språk og kontrasten mellom varme lys og kald makt – ikke i tilfeldige bjelleoppdrag.
        """;

    private static final String SETUP = """
        JULEMYSTERIET – ADMINMANUAL
        FRA TOM VERDEN TIL FERDIG TESTSPILL
        Minecraft 1.21.1 · NeoForge 21.1.265 · Java 21 · Mod 1.1.1

        1. FØR DU STARTER
        Ta backup av verden. Ved første oppstart med denne versjonen migreres eldre mysteridata automatisk: gamle bevisplasseringer, NPC-ruter, spillerprogresjon og tidligere fasit nullstilles. Inventarbackup, registrerte dører og blokkprops beholdes. Permanente bygg og vanlige verdensblokker slettes ikke automatisk; fjern gammel scenografi manuelt hvis du ikke vil beholde den. Du må plassere de ti nye bevisene og eventuelt lage NPC-ruter på nytt.
        Installer Minecraft 1.21.1, NeoForge 21.1.265, Java 21, HMNs Julekalender 1.1.1 og Easy NPC Core 7.22.2 på server og klienter. Easy NPC Config UI 7.22.2 anbefales. FTB Chunks er valgfritt.
        Start serveren én gang og kontroller at den laster uten feil.

        2. FAST BYGG ELLER MIDLERTIDIG PROP?
        Vegger, gulv, tak, trapper, dører, fengselsceller, skip og casino er permanent verdensbygg. De blir stående utenfor /jul.
        Midlertidige sceneting registreres som props. De skjules for spillere uten /jul og vises for spillere som har startet mysteriet.
        Bevismarkører er virtuelle beviskasser med tønneutseende. Ikke plasser permanente item frames, bøker eller kister som bevis.

        3. BYGG ALLE STEDENE
        Politistasjon: fengselsceller i første etasje (celle to) og arkivskap.
        HMS HQ: HMS sitt kontor og åsted i fjerde etasje, varemottak, kjeller med veggklokke og redstone-krets, samt låst teknisk rom ved fjerde etasje.
        NerdOmegas base: arbeidsbord og et sted der han kan sammenligne loggene.
        LFPSAS sitt hus: hage og snøsti mellom huset og NerdOmegas bygg.
        Xaphams base: planleggingsbord.
        Sentrum: sjørøverskip med lasterom og casino med regnskapsområde.
        Test at disse stedene er tilgjengelige. Test dører og eventuell heis før arrangementet.

        4. OPPRETT DE FEM SAMTALE-NPC-ENE
        Opprett Easy NPC-er med nøyaktige navn:
        Proxmiozz – politistasjonen.
        NerdOmega – basen.
        LFPSAS – huset/hagen.
        Xapham – serverbasen.
        RockThatClock – HMS HQ, fjerde etasje.
        Stå ved hver figur og kjør /jul admin npc bind-nearest.
        Når en av de fem story-NPC-ene bindes, erstatter modden dialogtreet med den kanoniske mysteriedialogen. Eventuelle tidligere dialoger på disse fem figurene blir overskrevet. Kontroller at moddens spørsmål og «Legg fram dokument»-meny vises.
        Ikke opprett ekstra NPC-kopier som peker til gamle lokasjoner. De fem hovedfigurene er nok; kopier kan brukes kun dersom de står ved et av de ti hovedbevisene og har samme navn.

        VALGFRIE FØLGE-RUTER FOR NPC-ER
        Dialogknappen «Følg meg langs den oppsatte ruten» vises først når den aktuelle NPC-en har en gyldig rute. Rutene er valgfrie; spillerne kan alltid gå til stedene selv.
        Scene-ID-er som dialogene bruker:
        proxmiozz_office – Proxmiozz sitt kontor.
        nerdomega_bunker – NerdOmegas base.
        lfpsas_garden – LFPSAS sin hage/notatsted.
        xapham_serverroom – Xaphams serverrom.
        rockthatclock_fourth_floor – RockThatClock i fjerde etasje.
        Opprett rute mens du står ved startpunktet: /jul admin npc path start <scene>, gå til hvert ønsket punkt og bruk /jul admin npc path add <scene>. Sett en ventetekst på et punkt med /jul admin npc path stop <scene> <punkt> <instruksjon>. Se ruten med /jul admin npc path list <scene>.
        En ventetekst gjør at NPC-en stopper og venter til spilleren når neste punkt. Bruk dette ved heis eller andre overganger: legg ett punkt på inngangssiden, sett ventetekst der, og legg neste punkt der spilleren kommer ut. Alle punkter i samme rute må være i samme dimensjon. NPC-en må stå nær rutens første punkt når spilleren starter følgingen; fjernkopier kan ikke starte hoved-NPC-ens rute.
        Dører må registreres for at spillere i /jul skal kunne åpne dem. Se på hver dør/falluke/port spillerne må bruke i mysteriet og bruk /jul admin door add. Registrer også dører NPC-rutene må passere. Uregistrerte dører blokkeres i /jul-modus. NPC-ruter åpner registrerte dører automatisk mens NPC-en går. Dørene kan stå åpne mens mysteriet pågår, men original tilstand gjenopprettes når siste spiller forlater mysteriet.

        5. LAG HMS-KROPPEN OG NPC-PROPS
        Stedfortrederfiguren: opprett en Easy NPC med det nøyaktige navnet HMS. Velg en humanoid modell og sovende/liggende pose. Plasser figuren i kontoret i fjerde etasje og bind den med /jul admin npc bind <targets>. Kommandoen setter automatisk sovende/liggende positur, slår av AI og gjør figuren taus. Figuren skal først se ut som et lik; den er ikke en separat drept person. I finalen avsløres det at RockThatClock var HMS og iscenesatte identitetens død. Legg gjerne en paper- eller written_book-rekvisitt på skrivebordet eller ved figuren. Det faktiske hovedbeviset er den virtuelle hms_logg-beviskassen i nærheten. Ikke bind stedfortrederfiguren som RockThatClock.
        Andre figurer/props: opprett Easy NPC-modeller, gi dem utstyr fra faktiske Minecraft-items og kjør /jul admin npc bind-prop <targets>. De får ingen dialog og vises bare i /jul.
        Gode items som rekvisitter: bell, paper, book, clock, map, compass, redstone, tripwire hook, string, blue dye, red dye, gold nugget og glow berries.
        Minecraft har ingen standard julekule-item. Bruk red dye, green dye eller gold nugget som symbolsk pynt på en Easy NPC-prop. Bruk spruce leaves/logs og snø som permanent juletre/omgivelser.

        6. BLOKKPROPS SOM KAN SKJULES TRYGT
        Kommandoen /jul admin prop add registrerer blokken du ser på som skjult prop. Blokken må være gjennomtrengelig, uten kollisjon og uten block entity. Dette hindrer usynlige vegger.
        Gode vanilla-blokker å bruke: redstone dust, torch, redstone torch, soul torch, glow lichen, vine, short grass, fern, dead bush og små blomster. De må være uten kollisjon og uten block entity. En plassert bell-blokk kan ikke skjules, men bell-itemet kan brukes som utstyrsrekvisitt på en Easy NPC.
        Bruk dem til små scenedetaljer: redstoneledning ved kontrollpanelet, lysmarkør ved servicegangen eller vegetasjon ved skjulte søkepunkter.
        Ikke registrer chest, barrel, lectern, furnace, lantern, candle, bell-blokk, iron bars, glass, fence, stair eller andre blokker med kollisjon eller block entity. De kan være permanent del av arkitekturen, men ikke skjulte props. I /jul er vanlige blokkinteraksjoner sperret, bortsett fra beviskasser og registrerte dører/falluker/porter. Ikke bygg nødvendige oppgaver rundt knapper eller spaker.
        VIKTIG – BYGG FØRST, REGISTRER ETTERPÅ:
        Du kan IKKE bygge eller plassere blokker mens /jul er aktiv. Modden sperrer vanlig blokkplassering og blokkbrudd for å beskytte mysteriet.
        1) La /jul være AV. Bygg ferdig dekorblokken i verden på vanlig måte.
        2) Skriv /jul for å gå inn i mysteriet. Den ferdigbygde, uregistrerte blokken skal fortsatt være synlig for deg.
        3) Se direkte på dekorblokken og kjør /jul admin prop add. Da skjules den for spillere som ikke er i /jul, mens du fortsatt ser den.
        4) Ikke skriv /jul leave hvis du vil kontrollere prop-en; utenfor mysteriet skal den være skjult også for deg.
        Hvis du vil ENDRE en registrert prop: gå inn i /jul, se på den og bruk /jul admin prop remove. Skriv /jul leave, bygg om blokken, gå inn i /jul igjen og registrer den på nytt med /jul admin prop add.
        Oversikt: /jul admin prop list. Modden sletter aldri den ekte blokkposisjonen; den sender bare en spiller-spesifikk visning: luft utenfor /jul og den ekte blokken i /jul.

        7. PLASSER DE TI KJERNEBEVISENE
        Surface: se på en solid støtteblokk med luft rett over. Kjør /jul admin evidence place <id> surface. En virtuell beviskasse vises over støtten når sporet låses opp.
        Buried: se på en dekkblokk og kjør /jul admin evidence place <id> buried. Spilleren bruker spade på akkurat den blokken. Klienten viser en virtuell beviskasse på stedet bare for den spilleren; den delte verdensblokken brytes ikke, så andre spillere ser ingen hull.
        Dekkblokker: gressblokk, jord, grov jord, rotfestet jord, podsol, mycel, sand, rød sand, grus, snø eller snøblokk. Sørg for luft over ankeret. Ikke la nedgravde søkeområder overlappe; hold minst sju blokker mellom dem.
        Plasser kun disse ti obligatoriske sporene:
        hms_logg – HMS HQ, kontoret i fjerde etasje ved åstedet, surface eller buried.
        cell_report – politistasjonens celle to, under benken, buried.
        vitne_notat – snøstien ved LFPSAS sitt hus, buried.
        skisse – Xaphams planleggingsbord, surface.
        leveranse – HMS HQ, varemottaket, buried.
        sjopiratskip_manifest – sjørøverskipets lasterom, buried.
        casino_regnskap – casinoets regnskapsområde, surface.
        clockwork_note – bak veggklokken i kjelleren på HMS HQ, buried.
        operator_ledger – HMS HQ, teknisk rom, buried.
        melding – politistasjonens arkivskap, buried.
        Ikke plasser gamle ekstrabevis. De er fjernet fra den nye historien.

        8. KONTROLLER OPPSETTET
        Kjør /jul admin setup. Du skal se 10/10 kjernebevis, 5/5 samtale-NPC-er og 1/1 HMS-stedfortreder. Kontrollen viser også props, dører og NPC-ruter.
        Kjør /jul admin evidence list og /jul admin prop list.
        NPC-er i chunks som ikke er lastet kan vises som manglende. Reis til området og kjør kontrollen på nytt.

        10. TEST PROP-SYNLIGHET
        Bruk to kontoer. Konto A skriver /jul. Konto B står utenfor /jul.
        • Konto A skal se HMS-kroppen, Easy NPC-props, registrerte blokkprops og tilgjengelige beviskasser.
        • Konto B skal ikke se registrerte props eller virtuelle bevismarkører.
        • Når A skriver /jul leave, skal props forsvinne igjen.
        • Når A logger ut, skal /jul-modus ikke bli hengende.
        • Spillere skal kunne gå gjennom registrerte blokkprops. Hvis en blokk har kollisjon, avviser kommandoen den.
        Arkitektur er ikke prop og blir stående. Bare registrerte sceneting og bevismarkører er spillerstyrt.

        11. TEST HELE HISTORIEN
        Kjør /jul admin reset <spiller> for testkontoen. Testkontoen skriver /jul.
        Test åstedet og HMS-loggen først, lever loggen til NerdOmega, og finn deretter klagen i celle to som skal til Proxmiozz.
        Fortsett gjennom de ti kjernebevisene. Etter hvert funn: les journalen, lever til riktig NPC og løs de fem sentrale sammenhengene når de blir tilgjengelige.
        Test alle fem sentrale sammenhenger. Feil svar skal gi hint og nytt forsøk. /jul sak viser brettet igjen hvis spilleren gikk glipp av et spørsmål.
        Test /jul koordinater på surface og buried. Test at markøren bare vises for spilleren som har låst opp beviset.
        Test alle registrerte dører og falluker med en vanlig spillerkonto i /jul, både med og uten NPC-ruter. Test eventuell heis og alle dører som brukes i hovedhistorien.
        Test at RockThatClock ikke vises før kapittel 6. Test at alle props skjules utenfor /jul.
        Teori skal først kunne leveres etter ti kjernebevis, ti leveringer og fem sentrale sammenhenger. Finalen skal deretter kunne startes hos RockThatClock.

        12. SPILLERKOMMANDOER
        /jul – start/gjenoppta.
        /jul status – fremdrift og neste steg.
        /jul luke – aktivt kapittel og oppgave.
        /jul koordinater – koordinater til neste tilgjengelige bevis.
        /jul bevis – liste funn.
        /jul bevis <id> – les funn.
        /jul sak – saksoversikt og de fem hovedkoblingene.
        /jul samtaler [side] – les NPC-meldingene på nytt fra din personlige logg, 40 per side.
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
        Arena-destinasjonen er ikke satt: stå på ønsket ankomstblokk og bruk den aktuelle /jul admin bp set-kommandoen.\n        /jul back mangler returposisjon: bruk /jul bp classic eller /jul bp xmas for å opprette en ny returposisjon.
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
