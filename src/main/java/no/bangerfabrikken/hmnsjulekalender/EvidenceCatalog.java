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
        Map.entry("hms_logg", new Evidence(
            "hms_logg",
            "Vedlikeholdsloggen",
            "HMS HQ – kontoret i fjerde etasje",
            "NerdOmega",
            "Dette er vedlikeholdsloggen fra kvelden julelysene ble tent i HMS HQ. En oppføring registrerer aktivitet i fjerde etasje i en periode området skulle være tomt. I margen står et ekstra notat med en annen type blekk: «NORDLYS-17 – avvik må avstemmes før jul.» Ved siden av er det tegnet et lite klokkesymbol og tre korte streker. Nederst står signaturen HMS. Den siste systemlinjen sier «operatørøkt avsluttet – administrativ overføring». I uttrekket finnes ingen vanlig spiller-dødshendelse. Et kontrollnotat sier at eldre operatørinspeksjoner skulle gjennomgås etter juleavslutningen, og at profilendringer måtte vente til gjennomgangen var signert.",
            "Loggen viser aktivitet i fjerde etasje, et notat om NORDLYS-17 og en planlagt etterkontroll av gamle operatørinspeksjoner. Den administrative profiloverføringen ble registrert før kontrollen var signert. Det kan tyde på at noen ønsket å endre sporene før gjennomgangen, men loggen identifiserer ikke hvem.",
            "Dette er bare et logguttrekk. En manglende dødsoppføring beviser ikke alene at ingen døde; linjer kan mangle eller ha blitt flyttet. Notatet beviser heller ikke hvem som sto bak betalingen.",
            "Sammenlign med vitnenotatet, NORDLYS-17 i casinoets regnskap, kalibreringslappen og den avbrutte meldingen.",
            "Legg loggen fram for NerdOmega utenfor basen. Han kan sammenligne registreringene og vise hvorfor klokkeslettene ikke er entydige."
        )),
        Map.entry("cell_report", new Evidence(
            "cell_report",
            "Klagen fra celle to",
            "Politistasjonen – fengselscellene, første etasje",
            "Proxmiozz",
            "I en mappe fra celle to ligger NerdOmegas klage på en inspeksjon HMS gjennomførte. Klagen beskriver hvordan HMS teleporterte ham inn på kontroll, åpnet kistene hans og gikk gjennom inventaret uten å vise til et konkret regelbrudd. Nederst har nattvakten lagt ved et avhørsnotat: adgangsbrikke 04-17 ble meldt tilbake, men vakten som skulle signere mottaket var aldri til stede. Saken ble lukket etter muntlig beskjed. Ved siden av står tre korte streker. Dokumentene er samlet i samme sak, datert to dager før HMS døde.",
            "NerdOmega klaget på en konkret inspeksjon som manglet dokumentert grunnlag. Samme sak viser at brikke 04-17 ble meldt tilbake uten fysisk kontroll, og at klagen ble lukket på muntlig beskjed.",
            "Klagen dokumenterer NerdOmegas opplevelse og politiets mangelfulle saksbehandling. Den navngir ikke hvem som senere brukte brikken eller hvem som drepte HMS.",
            "Sammenlign den muntlige lukkebeskjeden med Proxmiozz sin forklaring. Brikkenummeret og de tre strekene kan senere kontrolleres mot operatørprotokollen.",
            "Ta klagen til Proxmiozz. Be ham forklare hvorfor han lukket saken og hvorfor ingen krevde en signert retur."
        )),
        Map.entry("vitne_notat", new Evidence(
            "vitne_notat",
            "Det håndskrevne vitnenotatet",
            "Området mellom LFPSAS og NerdOmegas bygg",
            "LFPSAS",
            "Notatet beskriver et varmt, gyllent lys i fjerde etasje etter at HMS HQ skulle ha vært tomt. I vinduet hang fortsatt en papir-stjerne fra julepynten. Forfatteren hørte et kort metallisk klikk og så også en skikkelse ved trappen, nær servicegangen. Den sto helt urørlig gjennom et lysblink; på avstand var det vanskelig å avgjøre om det var en person eller en utstillingsfigur. Nederst står det at klokken i gangen ikke virket riktig etter et strømblink. Ansiktet kunne ikke sees, og personen er ikke navngitt.",
            "Et varmt lys og en urørlig skikkelse ble observert ved fjerde etasje etter at bygget skulle være tomt. Det kan ha vært en person eller en utstillingsfigur; notatet beviser ikke at noen faktisk sto der.",
            "Vitnet kunne verken se ansiktet eller avgjøre om skikkelsen var levende eller en figur. Tidspunktet er usikkert fordi gangklokken kan ha vist feil.",
            "Sammenlign med vedlikeholdsloggen og skissen av servicegangen. De kan vise om lys, rute og registrert aktivitet passer sammen, men ikke gjøre skikkelsen om til en identifisert person.",
            "Oppsøk LFPSAS utenfor huset hennes. Hun kan bekrefte hva hun faktisk så, og hva hun ikke kunne vite."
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
            "Sjørøverskipet like utenfor sentrum",
            "Proxmiozz",
            "Bak en løs planke i lasterommet ligger et manifest som ikke hører hjemme blant skipets vanlige papirer. Det beskriver en forseglet kasse på 17,4 kilo. Mottakerfeltet er skåret bort. På kanten sitter en kort stump mørkeblått tau – samme type som henger igjen på leveringskvitteringen fra HMS HQ. Under varelinjen står det en pakkemerknad: «1 eldre navneplate: HMS. 1 operatørnøkkel: R.K.». Referansen er skrevet med hard hånd: NORDLYS-17. Nederst står det: «Ikke før dette i vanlig varemottak.»",
            "Manifestet knytter en kasse med samme vekt og emballasjespor til en transport videre fra HMS HQ til sentrum. Referansen NORDLYS-17 gir oss et søkbart spor.",
            "Manifestet viser hva som ble pakket, men ikke hvem som fraktet kassen eller hvem som tok imot den. En navneplate og en operatørnøkkel kan ha blitt flyttet av flere grunner – det er ikke bevis for at HMS var død eller at R.K. drepte ham.",
            "Sammenlign med leveringskvitteringen og regnskapssiden fra casinoet. Vekt og emballasje knytter lasten sammen; referansen viser betalingen.",
            "Legg manifestet fram for Proxmiozz. Be ham kontrollere vekten og patruljens observasjon. Deretter undersøker du casinoets regnskap for samme referanse."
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
            "Klokkemekanismen i kjelleren på HMS HQ",
            "NerdOmega",
            "Bak veggklokken i kjelleren finner du en tønne med en klokke, litt redstone-støv og en sammenbrettet lapp. Tegningen viser en komparator koblet til en repeater med tre redstone-ticks før signalet går til en redstone-lampe. Instruksjonen lyder: «Stans viseren ved 00:00. La serverloggen gå videre. Synkroniser først etter at avviket er lukket.» Nederst står merket R.K. og tre korte streker – samme merke som i vedlikeholdsloggen.",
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
            "I en tønne bak jernstengene ligger en bok og fjærpenn sammen med en navnelapp som er skrapt ren på den ene siden. Boken er en eldre operatørprotokoll. Nøkkelidentifikator 04-17 står først ved visningsnavnet «HMS», senere ved etiketten «R.K.». En merknad sier: «Visningsnavn kan byttes. Operatørnøkkel og rettigheter består til nøkkelen trekkes tilbake.» En egen statuslinje sier: «HMS-avatar fjernet ved administrativ overføring. Dødsoppføring: ikke registrert i dette uttrekket.» Et kontrollfelt viser at en gjennomgang av eldre inspeksjonskommandoer var planlagt etter juleavslutningen. Profiloverføringen er registrert før denne kontrollen ble signert. På en revet linje under R.K. er bare starten og slutten av et nyere visningsnavn leselig: «Rock…Clock». Feltet for hvem som godkjente endringen er revet bort. På innsiden av omslaget er de tre korte strekene fra kalibreringslappen tegnet på nytt.",
            "Protokollen viser at HMS-profilen og R.K.-etiketten var knyttet til samme operatørnøkkel 04-17, og at profiloverføringen skjedde før den varslede etterkontrollen var signert. Det gir et mulig motiv for å skjule forbindelsen til gamle rettigheter, men identifiserer ikke personen bak overføringen.",
            "En delt eller gjenbrukt operatørnøkkel beviser ikke alene hvem som brukte den. Protokollen viser heller ikke selve drapshandlingen. Logguttrekket er ufullstendig og viser ikke hvem som brukte nøkkelen da HMS ble meldt død, eller hva som faktisk skjedde med figuren som ble funnet.",
            "Sammenlign nøkkelidentifikatoren og tre-strek-merket med kalibreringslappen, vedlikeholdsloggen og casinoets regnskap. Se hvem som hadde grunn til å skjule forbindelsen før etterkontrollen.",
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
        ))
    );

    private EvidenceCatalog() {}

    /** Stable NPC identifier that is allowed to receive each main evidence document. */
    public static Optional<String> recipientNpcId(String evidenceId) {
        return Optional.ofNullable(switch (evidenceId) {
            case "hms_logg", "casino_regnskap", "clockwork_note" -> "nerdomega";
            case "cell_report", "sjopiratskip_manifest" -> "proximozz";
            case "vitne_notat" -> "lfpsas";
            case "skisse", "leveranse" -> "xapham";
            case "operator_ledger", "melding" -> "hms";
            default -> null;
        });
    }

    public static Optional<Evidence> get(String id) {
        return Optional.ofNullable(EVIDENCE.get(id));
    }

    public static List<Evidence> all() {
        return EVIDENCE.values().stream()
            .sorted(java.util.Comparator.comparing(Evidence::id)).toList();
    }

    /** All catalogued clues belong to the single ten-document investigation. */
    public static List<Evidence> storyEvidence() {
        return all();
    }
}
