package no.bangerfabrikken.hmnsjulekalender;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Player-facing evidence catalogue. Each clue establishes one concrete fact,
 * states its limitation, and points to another source that can corroborate it.
 */
public final class EvidenceCatalog {
    public record Evidence(
        String id,
        String title,
        String location,
        String recipients,
        String description,
        String finding,
        String limitation,
        String crossCheck,
        String nextStep
    ) {}

    private static final Map<String, Evidence> EVIDENCE = Map.ofEntries(
        Map.entry("vaktliste", new Evidence(
            "vaktliste",
            "Vaktlisten",
            "Politistasjonen",
            "Proxmiozz",
            "Dette er en kopi av vaktlisten for kvelden gjengen skulle gjøre klart HMS HQ til juleavslutningen. I margen er det tegnet en liten julestjerne ved fjerde etasje. Én adgangsperiode er skrevet om med penn etter at listen ble skrevet ut, men endringen mangler initialer. Originalen sier at fjerde etasje skulle være tom i den aktuelle perioden.",
            "Vaktlisten er endret i ettertid. Den kan derfor ikke brukes som et sikkert bevis på hvem som skulle eller ikke skulle være i bygget – selv om stjerna i margen antyder at noen hadde planer for rommet.",
            "Kopien viser ikke hvem som gjorde endringen, hvem som ba om den, eller om noen faktisk brukte adgangsperioden.",
            "Sammenlign med vedlikeholdsloggen og inventarlisten. De kan vise om andre registreringer støtter eller motsier vaktlisten.",
            "Legg vaktlisten fram for Proxmiozz på politistasjonen. Be ham sammenligne kopien med originalen."
        )),
        Map.entry("hms_logg", new Evidence(
            "hms_logg",
            "Vedlikeholdsloggen",
            "HMS HQ",
            "NerdOmega og RockThatClock",
            "Dette er vedlikeholdsloggen fra kvelden julelysene ble tent i HMS HQ. En oppføring registrerer aktivitet i fjerde etasje i en periode vaktlisten sier at området skulle være tomt. I margen står et ekstra notat med en annen type blekk: «NORDLYS-17 – avvik må avstemmes før jul.» Ved siden av er det tegnet et lite klokkesymbol og tre korte streker. Nederst står signaturen HMS. Den siste systemlinjen sier «operatørøkt avsluttet – administrativ overføring». I uttrekket finnes ingen vanlig spiller-dødshendelse.",
            "Loggen viser aktivitet i fjerde etasje og et separat notat om å avstemme NORDLYS-17 før jul. Den siste linjen beskriver en administrativ overføring, ikke en vanlig spiller-dødshendelse. HMS kan ha begynt å undersøke lasten – eller forberedt en overføring av sin egen operatøridentitet.",
            "Dette er bare et logguttrekk. En manglende dødsoppføring beviser ikke alene at ingen døde; linjer kan mangle eller ha blitt flyttet. Notatet beviser heller ikke hvem som sto bak betalingen.",
            "Sammenlign med vaktlisten, NerdOmegas analyse, vitnenotatet, NORDLYS-17 i casinoets regnskap og den avbrutte meldingen.",
            "Legg loggen fram for NerdOmega utenfor fjøset. Han kan sammenligne registreringene og vise hvorfor klokkeslettene ikke er entydige."
        )),
        Map.entry("analyse", new Evidence(
            "analyse",
            "Den uferdige analysen",
            "NerdOmegas fjøs/base",
            "NerdOmega",
            "Et arbeidsark med to mulige tidslinjer. Den ene følger klokkeslettene i vedlikeholdsloggen. Den andre tar utgangspunkt i observasjonene fra området utenfor HMS HQ. Et lite dryss kanel fra en pepperkake ligger mellom arkene. I margen har NerdOmega skrevet: «Begge kan passe. Ingen uavhengig bekreftelse ennå.»",
            "De samme dokumentene kan tolkes på to forskjellige måter. Tidslinjen er derfor ikke klar nok til å plassere én bestemt person på åstedet.",
            "Dette er NerdOmegas analyse av andre kilder, ikke et selvstendig bevis. Den kan ikke avgjøre hvilken klokke eller registrering som er riktig.",
            "Vitnenotatet kan gi en uavhengig observasjon. Meldingen og vedlikeholdsloggen kan forklare hvorfor klokkeslettene spriker.",
            "Legg analysen fram for NerdOmega. Be ham forklare hvilken uavhengig observasjon som mangler."
        )),
        Map.entry("vitne_notat", new Evidence(
            "vitne_notat",
            "Det håndskrevne vitnenotatet",
            "Området mellom LFPSAS og NerdOmegas bygg",
            "LFPSAS",
            "Notatet beskriver et varmt, gyllent lys i fjerde etasje etter at HMS HQ skulle ha vært tomt. I vinduet hang fortsatt en papir-stjerne fra julepynten. Forfatteren så også en skikkelse ved trappen, nær servicegangen. Nederst står det at klokken i gangen ikke virket riktig etter et strømblink. Personen er ikke navngitt.",
            "En person kan ha vært i nærheten av fjerde etasje etter at bygget skulle være tomt. Observasjonen støtter at det var aktivitet der.",
            "Vitnet kunne ikke identifisere skikkelsen. Tidspunktet er usikkert fordi gangklokken kan ha vist feil.",
            "Sammenlign med vedlikeholdsloggen og skissen av servicegangen. De kan støtte eller svekke tolkningen av observasjonen.",
            "Oppsøk LFPSAS utenfor huset hennes. Hun kan bekrefte hva hun faktisk så, og hva hun ikke kunne vite."
        )),
        Map.entry("inventar", new Evidence(
            "inventar",
            "Inventarlisten",
            "HMS HQ",
            "LFPSAS",
            "Inventarlisten viser en adgangsbrikke som er ført tilbake uten signatur. I en senere kopi er samme brikkenummer ført opp to ganger. Ved siden av nummeret ligger en liten rød tråd, som om noen har brukt arket som underlag da de pakket inn noe. Det finnes ingen merknad som forklarer om dette er en dobbeltføring eller om en brikke manglet.",
            "Registreringen av adgangsbrikker er ikke til å stole fullt på. Det er mulig at en brikke ikke ble fulgt opp slik rutinene krevde.",
            "Listen viser ikke hvem som hadde brikken, om den ble brukt, eller om dobbeltføringen bare skyldes en gammel kopi.",
            "Sammenlign med vaktlisten for å se hvem som skulle ha tilgang. Skissen kan vise hvilke deler av bygget en brikke kunne gi adgang til.",
            "Oppsøk LFPSAS utenfor huset hennes. Spør hva hun vet om brikkene og rutinene for å levere dem tilbake."
        )),
        Map.entry("skisse", new Evidence(
            "skisse",
            "Skissen av HMS HQ",
            "Xaphams base",
            "Xapham",
            "En grunnskisse av HMS HQ viser korridorer, varemottak og trappen opp til fjerde etasje. En rød rute er tegnet over den opprinnelige blyantskissen. Den går fra varemottaket via servicegangen, utenom hovedinngangen, og ender ved rommet der julepynten ble lagret. Blekket ser nyere ut enn blyanten.",
            "Skissen viser en mulig rute fra varemottaket til servicegangen og videre opp i bygget. Noen har markert denne ruten etter at grunnskissen ble laget.",
            "En markert rute beviser ikke at noen brukte den. Den røde markeringen identifiserer heller ikke hvem som la den til.",
            "Sammenlign med leveringskvitteringen og vitnenotatet. De kan vise om pakken og observasjonen passer med denne ruten.",
            "Vis skissen til Xapham utenfor basen hans. Spør hvem som la til den røde ruten, og hvorfor servicegangen er markert."
        )),
        Map.entry("leveranse", new Evidence(
            "leveranse",
            "Leveringskvitteringen",
            "Varemottaket ved HMS HQ",
            "Xapham",
            "Kvitteringen gjelder en umerket, forseglet pakke levert ved HMS HQ i forkant av juleavslutningen. Vekten er 17,4 kilo. Et stykke mørkeblått tau sitter fast i teipen, og mottakerfeltet er delvis smurt utover. Signaturen er avbrutt før den kan leses. Referansefeltet er revet bort; innholdet er ikke oppgitt.",
            "En pakke ble registrert ved varemottaket. Mottaket kan knyttes til en fysisk forflytning inn i bygget, men mottakeren er ukjent.",
            "Kvitteringen forteller ikke hva pakken inneholdt, hvem som bestilte den, eller hvem som tok imot den videre.",
            "Sammenlign med skissen av servicegangen og manifestet fra sjørøverskipet. Vekten og den blå tauenden kan knytte dokumentene til samme forsendelse.",
            "Oppsøk Xapham utenfor basen hans. Be ham forklare hva han flyttet, hvor han satte det fra seg, og hvem som ba ham gjøre det."
        )),
        Map.entry("sjopiratskip_manifest", new Evidence(
            "sjopiratskip_manifest",
            "Det skjulte skipsmanifestet",
            "Sjørøverskipet i sentrum",
            "Proxmiozz",
            "Bak en løs planke i lasterommet ligger et manifest som ikke hører hjemme blant skipets vanlige papirer. Det beskriver en forseglet kasse på 17,4 kilo. Mottakerfeltet er skåret bort. På kanten sitter en kort stump mørkeblått tau – samme type som henger igjen på leveringskvitteringen fra HMS HQ. Under varelinjen står det en pakkemerknad: «1 eldre navneplate: HMS. 1 operatørnøkkel: R.K.». Referansen er skrevet med hard hånd: NORDLYS-17. Nederst står det: «Ikke før dette i vanlig varemottak.»",
            "Manifestet knytter en kasse med samme vekt og emballasjespor til en transport videre fra HMS HQ til sentrum. Referansen NORDLYS-17 gir oss et søkbart spor.",
            "Manifestet viser hva som ble pakket, men ikke hvem som fraktet kassen eller hvem som tok imot den. En navneplate og en operatørnøkkel kan ha blitt flyttet av flere grunner – det er ikke bevis for at HMS var død eller at R.K. drepte ham.",
            "Sammenlign med leveringskvitteringen. Undersøk deretter casinoets interne regnskap etter referansen NORDLYS-17.",
            "Legg manifestet fram for Proxmiozz. Han vil at du følger pengesporet videre til casinoet."
        )),
        Map.entry("casino_regnskap", new Evidence(
            "casino_regnskap",
            "Den doble regnskapsføringen",
            "Casinoet i sentrum",
            "NerdOmega",
            "I en låst skuff under casinoets regnskapsdisk finner du en løs side fra den interne kassaboken. Referansen NORDLYS-17 står ved to mindre utbetalinger som til sammen utgjør én større sum. I mottakerfeltet står bare «R.K.». Ved siden av er det skrevet: «Oppgjør for å holde lasten ute av protokollen.» Summene er ført på to ulike datoer, men med samme håndskrift. Et lite stempel med tre korte streker står ved begge postene.",
            "Noen betalte for at lasten skulle holdes utenfor ordinær registrering. Referansen binder betalingen til manifestet – og den samme referansen dukker opp i HMS sin egen vedlikeholdslogg.",
            "«R.K.» kan være initialer, en intern kontokode eller en forkortelse. Regnskapssiden identifiserer ingen person og beviser ikke hvem som kjente til dødsfallet. At HMS noterte NORDLYS-17 viser mulig interesse for saken, ikke at han rakk å avdekke mottakeren.",
            "Sammenlign NORDLYS-17 med skipsmanifestet, leveringskvitteringen og notatet i HMS sin vedlikeholdslogg. Ikke gjør «R.K.» om til et navn uten uavhengig bevis.",
            "Legg regnskapssiden fram for NerdOmega. Be ham kontrollere om de to utbetalingene faktisk hører sammen."
        )),
        Map.entry("clockwork_note", new Evidence(
            "clockwork_note",
            "Kalibreringslappen",
            "Klokkemekanismen i fjerde etasje på HMS HQ",
            "NerdOmega",
            "Bak veggklokken finner du en tønne med en klokke, litt redstone-støv og en sammenbrettet lapp. Tegningen viser en komparator koblet til en repeater med tre redstone-ticks før signalet går til en redstone-lampe. Instruksjonen lyder: «Stans viseren ved 00:00. La serverloggen gå videre. Synkroniser først etter at avviket er lukket.» Nederst står merket R.K. og tre korte streker – samme merke som i vedlikeholdsloggen.",
            "Noen har laget en metode for å få gangklokken til å vise noe annet enn serverens registrerte tid. Merket R.K. kobler lappen til pengesporet.",
            "Lappen viser at noen kjente klokkemekanismen. Den beviser ikke hvem som bygde kretsen, hvem som brukte den den aktuelle kvelden, eller om klokkejusteringen ble brukt til å skjule et dødsfall.",
            "Sammenlign tre-strek-merket med vedlikeholdsloggen og R.K.-postene i casinoets regnskap. Se også etter hvem som hadde tilgang til klokkesystemet.",
            "Ta lappen med til NerdOmega. Han kan sammenligne merket og vurdere om dette forklarer avviket mellom veggklokken og serverloggen."
        )),
        Map.entry("operator_ledger", new Evidence(
            "operator_ledger",
            "Den gamle operatørprotokollen",
            "Et låst teknisk rom ved fjerde etasje på HMS HQ",
            "RockThatClock",
            "I en tønne bak jernstengene ligger en bok og fjærpenn sammen med en navnelapp som er skrapt ren på den ene siden. Boken er en eldre operatørprotokoll. Den samme nøkkelidentifikatoren står først ved visningsnavnet «HMS», senere ved etiketten «R.K.». En merknad sier: «Visningsnavn kan byttes. Operatørnøkkel og rettigheter består til nøkkelen trekkes tilbake.» En egen statuslinje sier: «HMS-avatar fjernet ved administrativ overføring. Dødsoppføring: ikke registrert i dette uttrekket.» På en revet linje under R.K. er bare starten og slutten av et nyere visningsnavn leselig: «Rock…Clock». Feltet for hvem som godkjente endringen er revet bort. På innsiden av omslaget er de tre korte strekene fra kalibreringslappen tegnet på nytt.",
            "Protokollen viser at HMS og R.K. brukte samme operatørnøkkel, og at HMS-avatarens profil ble fjernet gjennom en administrativ overføring. Det gjør en iscenesatt identitetsendring mulig.",
            "En delt eller gjenbrukt operatørnøkkel beviser ikke alene at to visningsnavn tilhørte samme person. Logguttrekket er ufullstendig og viser ikke hvem som brukte nøkkelen da HMS ble meldt død, eller hva som faktisk skjedde med figuren som ble funnet.",
            "Sammenlign nøkkelidentifikatoren og tre-strek-merket med kalibreringslappen, vedlikeholdsloggen og casinoets regnskap. Undersøk hvem som fortsatt hadde tilgang til den gamle nøkkelen.",
            "Legg protokollen fram for RockThatClock. Spør hvorfor den gamle operatørnøkkelen fortsatt var aktiv – og hvorfor navneendringen aldri ble signert."
        )),
        Map.entry("melding", new Evidence(
            "melding",
            "Den avbrutte meldingen",
            "Politistasjonen",
            "RockThatClock",
            "En delvis bevart melding er brettet rundt en tørr grankvist. Den lyder: «Ikke stol på det første klokkeslettet du får oppgitt. Sjekk hva klokken faktisk viser.» Avsenderfeltet mangler, og meldingen stopper midt i en setning. Papiret har ligget sammen med juleforberedelsenes interne notater.",
            "Noen visste at klokkeslettene i saken kunne være misvisende. Meldingen gjør tidsavviket til et bevisst spor som må undersøkes.",
            "Avsenderen er ukjent. Meldingen beviser ikke at noen manipulerte en klokke eller at advarselen var sann.",
            "Sammenlign med gangklokken i vitnenotatet og de automatiske tidsstemplene i vedlikeholdsloggen.",
            "Gå til fjerde etasje i HMS HQ og vis meldingen til RockThatClock. Be ham forklare klokkesystemet, og sammenlign svaret med de andre sporene."
        )),
        Map.entry("bonus_sjopiratskip", new Evidence(
            "bonus_sjopiratskip",
            "Det skjulte skipsmanifestet",
            "Sjørøverskipet i sentrum",
            "Valgfritt sidespor",
            "Mellom gamle tauverk og en rusten kiste finner du et sammenbrettet manifest. Det gjelder en umerket pakke levert til sentrum før juleavslutningen. Mottakerfeltet er revet bort, men en egen referanse er skrevet tydelig: NORDLYS-17. Ved siden av står det: «Ikke før dette i vanlig varemottak.»",
            "Pakken ble bevisst holdt utenfor den vanlige mottaksrutinen. Referansen NORDLYS-17 kan knyttes til en annen registrering.",
            "Manifestet viser ikke hvem som bestilte pakken, hvem som fraktet den videre, eller hva den inneholdt.",
            "Undersøk casinoet i sentrum. Se etter en regnskapsføring med samme referanse NORDLYS-17.",
            "Ta vare på manifestet. Referansen NORDLYS-17 er det viktigste sporet."
        )),
        Map.entry("bonus_casino_regnskap", new Evidence(
            "bonus_casino_regnskap",
            "Den doble regnskapsføringen",
            "Casinoet i sentrum",
            "Valgfritt sidespor",
            "Bak spillebordene finner du en løs side fra casinoets interne regnskapsbok. En utbetaling er ført med referansen NORDLYS-17 – den samme som på skipsmanifestet. Beløpet er delt i to poster for å se mindre ut. Mottakeren er skjult bak initialene «R.K.», og notatet sier: «Oppgjør for å holde lasten ute av protokollen.»",
            "Noen betalte for at en leveranse skulle holdes utenfor den ordinære registreringen. Den samme referansen binder regnskapet til manifestet fra sjørøverskipet.",
            "Initialene er ikke nok til å identifisere en person. Regnskapssiden beviser heller ikke at mottakeren kjente til drapet.",
            "Sammenlign referansen med skipsmanifestet. Ikke trekk en konklusjon om «R.K.» før andre bevis støtter den.",
            "Behold regnskapssiden som et sidespor. Den viser en mulig forbindelse mellom leveransen og casinoet, ikke hvem som drepte HMS."
        )),
        Map.entry("cell_report", new Evidence(
            "cell_report",
            "Avhørsnotatet fra cellene",
            "Politistasjonen – fengselscellene",
            "Proxmiozz",
            "Et avhørsnotat sier at en adgangsbrikke ble meldt savnet. Saken ble lukket administrativt, men brikken ble aldri fysisk levert tilbake.",
            "En brikke forsvant fra kontrollkjeden.",
            "Notatet identifiserer ikke hvem som tok brikken eller lukket saken.",
            "Sammenlign med inventarlisten.",
            "Legg notatet fram for Proxmiozz."
        )),
        Map.entry("lab_samples", new Evidence(
            "lab_samples",
            "Laboratoriets sammenligningsark",
            "NerdOmegas lab",
            "NerdOmega",
            "Tre tester sammenligner mørkeblå tråd, tre-strek-symbolet og to tidskilder. Tråden ligner tauet fra transportkassen. Symbolet finnes i både loggen og på en kontrollmodul.",
            "Flere detaljer peker mot samme transport- og klokkespor.",
            "Analysen identifiserer ikke personen som håndterte kassen eller kretsen.",
            "Sammenlign med leveringskvitteringen og kalibreringslappen.",
            "Ta arket med til NerdOmega."
        )),
        Map.entry("reactor_report", new Evidence(
            "reactor_report",
            "Strøm- og heisrapporten",
            "Xaphams kontrollrom ved reaktoren",
            "Xapham",
            "Rapporten viser et kort spenningsfall og én heistur. Heisen registrerte bevegelsen, men brukerfeltet er tomt. Reaktorsikkerheten ble ikke brutt.",
            "Det var et kort strømavvik og en heistur uten registrert bruker.",
            "Rapporten beviser ikke reaktorsabotasje eller identifiserer personen.",
            "Sammenlign med kalibreringslappen.",
            "Legg rapporten fram for Xapham."
        )),
        Map.entry("museum_catalog", new Evidence(
            "museum_catalog",
            "Katalogen over gamle operatørmerker",
            "Proxmiozz Militærmuseum",
            "Proxmiozz",
            "Museets katalog beskriver R.K. som en eldre operatørkode brukt av flere personer i en liten teknisk gruppe.",
            "R.K. er en kode, ikke nødvendigvis et personnavn.",
            "Katalogen viser ikke hvem som brukte nøkkelen den aktuelle kvelden.",
            "Sammenlign med casino-regnskapet og operatørprotokollen.",
            "Vis katalogsiden til Proxmiozz."
        )),
        Map.entry("brewery_ledger", new Evidence(
            "brewery_ledger",
            "Fraktboken fra bryggerikjelleren",
            "Proxmiozz bryggeri – kjelleren",
            "Proxmiozz",
            "En gammel fraktbok viser en kontant betaling ført som «vedlikehold». Datoen ligger før Xapham flyttet NORDLYS-17. Vekten 17,4 kg står igjen i margen.",
            "Transporten kan ha vært planlagt før den offisielle flyttingen.",
            "Fraktboken viser ikke hvem som betalte eller mottok lasten.",
            "Sammenlign med skipsmanifestet.",
            "Ta fraktboken med til Proxmiozz."
        )),
        Map.entry("pub_note", new Evidence(
            "pub_note",
            "NerdOmegas notat fra puben",
            "NerdOmegas pub",
            "NerdOmega",
            "En notatbok inneholder en kopi av en melding NerdOmega skrev til HMS: «Ikke gå alene gjennom servicegangen før vi har kontroll på NORDLYS-17 og nøkkelsporet.»",
            "NerdOmega advarte HMS før hendelsen.",
            "Notatet beviser ikke at HMS leste meldingen.",
            "Sammenlign med HMS-loggen og vitnenotatet.",
            "Oppsøk NerdOmega på puben."
        )),
        Map.entry("xmas_symbol", new Evidence(
            "xmas_symbol",
            "Symbolkortet fra XMAS-lobbyen",
            "BlockParty XMAS-lobbyen",
            "NerdOmega",
            "Et kort blant juledekorasjonene viser tre korte streker med et hakk i midten. På baksiden står «arkivert før overføringen».",
            "Symbolet var i bruk før operatørprofilen ble overført.",
            "Kortet identifiserer ikke hvem som brukte symbolet.",
            "Sammenlign med kalibreringslappen.",
            "Ta kortet med til NerdOmega."
        )),
        Map.entry("classic_token", new Evidence(
            "classic_token",
            "Det gamle operatørkortet",
            "BlockParty CLASSIC-lobbyen (eller reservekopien i NerdOmegas lab)",
            "NerdOmega",
            "Et gammelt adgangskort i en item frame har samme serienummer som nøkkelen i operatørprotokollen. Profilnavnet er slitt bort. På kanten står «legacy / read-only». Hvis CLASSIC-lobbyen låser spilleren i en kamp eller hindrer kortet i å bli tatt med ut, finnes en reservekopi i NerdOmegas lab.",
            "Classic-lobbyen brukte en eldre profil med samme serienummer.",
            "Kortet viser ikke hvem som brukte nøkkelen.",
            "Sammenlign med operatørprotokollen.",
            "Ta kortet med tilbake til NerdOmega. Hvis lobbyen ikke lar deg ta det med ut, bruk reservekopien i labben."
        )),
        Map.entry("julebjelle_1", new Evidence(
            "julebjelle_1",
            "Den første julebjellen",
            "LFPSAS sin hage",
            "LFPSAS",
            "En liten messingbjelle ligger gjemt i snøen. På hempen sitter en rød tråd og en liten lapp: «Én av tre. Ikke gi opp nå!»",
            "Bjellen ser ut til å høre til LFPSAS sin gamle julelenke.",
            "Dette er et juleminne, ikke et spor i drapssaken.",
            "Se etter de to andre bjellene i hagen.",
            "Finn neste bjelle ved lyslykten i hagen."
        )),
        Map.entry("julebjelle_2", new Evidence(
            "julebjelle_2",
            "Den andre julebjellen",
            "LFPSAS sin hage",
            "LFPSAS",
            "Bak en frostet lyslykt finner du en ny messingbjelle. Den er kald, men det sitter litt grønt granbar fast i hempen.",
            "Bjellen er en del av den samme julelenken. Noen har tydeligvis spredd dem rundt i hagen.",
            "Dette er fortsatt bare et valgfritt juleoppdrag.",
            "Den siste bjellen må være i nærheten av det store grantreet.",
            "Let ved det store grantreet etter den siste bjellen."
        )),
        Map.entry("julebjelle_3", new Evidence(
            "julebjelle_3",
            "Den tredje julebjellen",
            "LFPSAS sin hage",
            "LFPSAS",
            "Under en lav gren på grantreet ligger den siste bjellen. Rundt den er det surret et lite bånd med teksten «God jul, fra hagen!»",
            "Du har funnet alle tre bjellene og kan levere dem tilbake til LFPSAS.",
            "Bjellene endrer ikke bevisbildet i drapssaken.",
            "Gi beskjed til LFPSAS. Hun har lovet en liten juleoverraskelse.",
            "Gå tilbake til LFPSAS og fortell at du fant alle tre bjellene."
        ))
    );

    private EvidenceCatalog() {}

    public static Optional<Evidence> get(String id) {
        return Optional.ofNullable(EVIDENCE.get(id));
    }

    public static List<Evidence> all() {
        return EVIDENCE.values().stream()
            .sorted(java.util.Comparator.comparing(Evidence::id)).toList();
    }

    /** Main investigation evidence excludes optional seasonal collectibles. */
    public static List<Evidence> storyEvidence() {
        return all().stream().filter(evidence -> !evidence.id().startsWith("julebjelle_")
            && !evidence.id().startsWith("bonus_")).toList();
    }
}
