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
        Hvem drepte HMS?
        REGIBOK – KUN FOR ARRANGØREN

        FORMÅL
        Dette er manus og kjøreplan for Minecraft-mysteriet. Spillerne skal selv sette sammen sporene. Ikke fortell dem hvem som står bak, og ikke la en NPC si mer enn dokumentene gir grunnlag for.

        Premisset
        Kvelden før juleavslutningen blir HMS funnet død i fjerde etasje på HMS HQ. Etasjen skulle være tom. Vaktlisten og vedlikeholdsloggen motsier hverandre. En forseglet pakke er flyttet uten vanlig mottakskvittering. Et vitne så lys og en skikkelse, men klokken i gangen kan ha vist feil.

        Etterforskningen skal svare på tre ting:
        1. Hvordan kunne noen komme inn i fjerde etasje?
        2. Hvilke klokkeslett kan vi stole på?
        3. Hvor kom pakken fra, hvor ble den flyttet, og hvem hadde kontroll over sporene?

        Spillflyt
        Alle seks kapitler kan gjennomføres samme dag. Hvert funn gir en skrevet bok. Spilleren må lese, levere dokumentet til riktig NPC og svare på deduksjonsspørsmål når to relevante dokumenter er funnet. Feil svar gir hint og nytt forsøk. Ingen manuell koblingskommando brukes.

        SCENE 1 – POLITISTASJONEN
        Spilleren starter hos Proxmiozz.

        Proxmiozz – åpning
        «Sett deg. Kaffe? Nei? Greit. HMS er død, og jeg skal liksom holde hodet kaldt. Han var en jævla kontrollfrik. Folk kalte det admin abuse, jeg kalte det et problem som fikk vokse fordi altfor mange – meg inkludert – lot ham holde på. Jeg har fortsatt en rakettsak, et par manglende rapporter og en uniform jeg burde ha levert inn. Så nei, jeg er ikke noe glansbilde. Men jeg vil vite hvem som var i fjerde etasje, hvem som flyttet den forbanna kassa, og hvorfor noen har vært så nøye med å rote til klokkeslettene.»

        Han ber spilleren finne vaktlisten på politistasjonen. Spilleren undersøker item frame eller cache, leser boka og legger den fram for Proxmiozz.

        Proxmiozz – vaktlisten
        «Dette er ikke en skrivefeil. Noen har endret kopien etter at den ble skrevet ut. Men det forteller oss ikke hvem som gjorde det. Nå må vi se om loggen viser at noen faktisk var i fjerde etasje.»

        Han sender spilleren til HMS HQ etter vedlikeholdsloggen. Når begge dokumentene er funnet, kommer spørsmålet om planlagt adgang kontra faktisk aktivitet. Riktig svar: loggen viser aktivitet, men ingen av dokumentene navngir personen.

        SCENE 2 – NERDOMEGA
        NerdOmega står ved låven/basen sin. Spilleren legger fram vedlikeholdsloggen.

        NerdOmega – åpning
        «Endelig! Lukk døra. Nei, helt igjen. Takk. Jeg vet ikke hvem som lytter, men serverlogger har en tendens til å dukke opp akkurat når man ikke vil. HMS er død, og alle later som inspeksjonene hans bare var litt strenge. Bullshit. Han brukte adminrettighetene som et våpen, og folk lot som ingenting fordi det var enklere. Jeg har tre backupkopier, to tidslinjer og en kaffekopp som sannsynligvis har utviklet eget liv. Nå har vi kanskje en åpning. Men hvis du kommer med «jeg bare føler at det var ham», så kaster jeg deg ut. Vi trenger bevis, for faen.»

        NerdOmega – vedlikeholdsloggen
        «Der! Den jævla registreringen! HMS ba meg finne akkurat denne. Se på tidsstempelet. Det er tidspunktet systemet skrev linja, ikke nødvendigvis da noen sto der. Hvis vi blander de to, får vi en pen tidslinje som er fullstendig forbanna ubrukelig.»

        Han ber spilleren finne den uferdige analysen på arbeidsbordet i låven. Etter at analysen er levert, sendes spilleren etter LFPSAS sitt vitnenotat mellom huset hennes og NerdOmegas bygg.

        NerdOmega – analysen
        «Jeg har ikke blitt gal! To tidslinjer, to muligheter. Vi trenger vitnet før noen kommer og sier at dette bare er enda en av NerdOmegas konspirasjoner.»

        Deduksjonen med vitnenotatet skal lande på at vitnet bekrefter lys og en skikkelse, men ikke ansikt eller sikkert klokkeslett.

        SCENE 3 – LFPSAS SIN HAGE
        LFPSAS er vennlig, konfliktsky og opptatt av hagen. Spilleren leverer vitnenotatet.

        LFPSAS – åpning
        «Hei! Pass på trappa, det er litt glatt. Jeg skulle egentlig bare vanne de siste blomstene før frosten tok dem, men så begynte alle å spørre om den kvelden. Jeg vil ikke krangle med noen. Jeg vil bare at folk skal være snille med hverandre – og at hagen min får stå i fred.»

        LFPSAS – vitnenotatet
        «Det er mitt notat. Jeg så lyset og en skikkelse ved servicegangen. Jeg så ikke ansiktet, og jeg vil ikke at noen skal late som jeg gjorde det. Jeg håper bare vi kan finne ut av dette uten at alle blir uvenner.»

        Hun ber spilleren undersøke inventarlisten ved lagerområdet i HMS HQ. Når den leveres, sier hun:
        «Denne brikken er ført tilbake uten signatur, og nummeret dukker opp igjen i kopien. Jeg forstår ikke alt det tekniske, men det ser ikke riktig ut. Kanskje Xapham kan forklare hva det betyr.»

        Spilleren finner deretter skissen på planleggingsbordet hos Xapham. Deduksjonen skal si at brikken kan ha vært ute av kontroll og servicegangen er en mulig rute – ikke at en bestemt person brukte den.

        VALGFRITT – JULEBJELLENE
        Når spilleren spør LFPSAS om hjelp med julepynt, ber hun om tre små messingbjeller:
        1. Første bjelle i snøen.
        2. Andre ved lyslykten.
        3. Tredje ved det store grantreet.
        Hun sier etter funnene «Den første! Se etter den neste ved lyslykten», «To av tre! Den siste må ligge ved det store grantreet» og til slutt «Alle tre! Nå blir det jul i hagen. Kom tilbake med bjellene, så skal du få en liten overraskelse.»
        Lever alle tre tilbake. Belønningen er åtte pepperkaker og én liten julebjelle. Dette er ikke del av drapssaken.

        SCENE 4 – XAPHAM OG LEVERANSEN
        Xapham er teknisk, nøktern og irritert over at han flyttet pakken uten signatur.

        Xapham – åpning
        «Jeg har åpnet en kopi av serverloggen. Ikke rør tastaturet – det er allerede nok folk som har trykket på ting de ikke forstår. Jeg driver med konfigurasjon, plugins, backups og nettverk. HMS ba meg flytte en pakke før juleavslutningen. Nå er han død, skissen min er tuklet med, og jeg har fått spørsmål om den samme jævla kassa fra fire forskjellige personer. Jeg vil gjerne vite hvem som ga beskjeden, men jeg vil enda heller vite hvorfor ingen krevde en signatur.»

        Xapham – skissen
        «Den der tegnet jeg ikke. Jeg har sammenlignet med den lagrede originalen – den røde ruta er lagt til etterpå. Den viser en mulig vei fra varemottaket gjennom servicegangen. Jeg kan sjekke filhistorikken, men jeg trenger et tidsrom.»

        Spilleren finner leveringskvitteringen ved varemottaket og leverer den til Xapham.
        «Dette er pakken jeg flyttet. Det finnes ingen vanlig mottakskvittering. Jeg burde ha stoppet og krevd en bestilling, men jeg stolte på beskjeden. Det gjør jeg ikke igjen.»

        Xapham bekrefter flyttingen, men kjenner ikke mottaker eller innhold. Han peker spilleren tilbake til Proxmiozz.

        SCENE 5 – SENTRUM: SJØRØVERSKIP OG CASINO
        Proxmiozz forklarer at patruljen så aktivitet ved sjørøverskipet. Spilleren kan følge ham via en valgfri NPC-rute eller gå selv. Etter at leveringskvitteringen er lagt fram, låses sentrumsspørsmålet opp.

        Proxmiozz – sentrum
        «Xapham flyttet pakken, men den forsvant ikke. En patrulje så aktivitet ved sjørøverskipet etter stengetid. Jeg vil at du undersøker lasterommet. Se etter manifest, vekt eller emballasje som kan knytte skipet til pakken. Ikke anta at den som var om bord, er den som drepte HMS.»

        På skipet finner spilleren manifestet: 17,4 kilo, mørkeblått tau, NORDLYS-17, en eldre HMS-navneplate og en operatørnøkkel merket R.K. Mottakerfeltet er skåret bort.

        Proxmiozz – manifestet
        «Samme vekt, samme tau. Samme jævla kasse, vil jeg si. Men mottakeren er skåret bort, og noen har betalt for å holde lasten ute av protokollen. Sjekk casinoets interne regnskap. Og ikke kom tilbake med at R.K. må være et navn – jeg vil ha noe som faktisk holder i en avhørsrapport.»

        Casinoet har en løs regnskapsside. Den viser to delbetalinger med NORDLYS-17 og initialene R.K. Spilleren leverer den til NerdOmega.

        NerdOmega – casino-regnskap
        «HMS skrev NORDLYS-17 i loggen også. Han fulgte altså samme spor. Det kan gi noen et motiv, men det beviser ikke at betalingen hadde noe med drapet å gjøre. Og R.K. er fortsatt ikke et navn, så slutt å stirre på de bokstavene som om de skal tilstå av seg selv.»

        Deduksjonen skal være at det finnes et pengespor for å skjule lasten, men R.K. er ikke identifisert.

        VALGFRITT SIDESPOR I SENTRUM
        Etter at hovedmanifestet er levert til Proxmiozz, låses et ekstra manifest opp i kapteinens lugar på sjørøverskipet. Det peker tilbake på NORDLYS-17. Når dette er funnet, låses en ekstra regnskapsside opp bak spillebordene på casinoet. De to dokumentene gir mer bakgrunn om den skjulte betalingen, men teller ikke i hovedsakens krav.

        SCENE 6 – KLOKKEN OG OPERATØREN
        Spilleren finner kalibreringslappen bak veggklokken i fjerde etasje. Den viser en krets som kunne stoppe veggklokken mens serverloggen fortsatte. Spilleren leverer lappen til NerdOmega.

        NerdOmega – kalibreringslappen
        «Tre streker. Samme merke som i margen her. Og se på kretsen: komparator, tre ticks, lampe. Noen kunne stoppe veggklokken uten å stoppe serverloggen. Men det forteller oss bare hvordan det kunne gjøres – ikke hvem som gjorde det.»

        Spilleren finner operatørprotokollen i det låste tekniske rommet ved fjerde etasje. Den knytter en gammel operatørnøkkel til HMS og R.K. Spilleren sammenligner den med loggen og kalibreringslappen før protokollen legges fram for RockThatClock.

        RockThatClock – åpning
        «Så det er meg du vil snakke med. Jeg vet hva folk sier: admin abuse, maktsyke inspeksjoner, tortur med inventarvindu og teleportering. Jeg skal ikke late som alle inspeksjonene var hyggelige. Noen gikk for langt, og jeg burde ha avsluttet dem tidligere. Men serveren var ofte et kaos, og noen måtte ta ansvar. Jeg vil gjerne hjelpe deg med å finne ut hva som skjedde den kvelden. Bare én ting: ikke bestem deg for en skyldig før du har lest alt. Jeg har sett hvor fort folk gjør rykter om til dommer.»

        RockThatClock – operatørprotokollen
        «De gamle profilene ble flyttet rundt under oppgraderingen. En nøkkel kan være delt, eller et navn kan være endret. Det er ikke bevis for at én person var to.»
        Han spør hvor spilleren fant boka, og vil vite hvem andre som har sett den.

        EKSTRA AVHØR – ROCKTHATCLOCK
        Etter at operatørprotokollen er lagt fram, åpner spilleren hovedmenyen på nytt. To valg finnes; spilleren kan bare velge ett:
        A: Spør rolig hvorfor nøkkelen fortsatt var aktiv.
        «Jeg trodde den var sperret etter overføringen.» Han stanser. «Jeg mener – den skulle vært sperret. Det er nettopp derfor gamle protokoller må kontrolleres. Men du vet ikke hvem som brukte den sist, og du vet ikke hvem som godkjente endringen.»
        B: Konfronter ham med navnefragmentet «Rock…Clock».
        Han blir stille. «Det fragmentet kan passe med flere navn.» Så svarer han for fort: «Xapham hadde tilgang til filene. Han kunne ha endret en eksport.» Han retter på seg: «Det er en mulighet. Ikke et bevis.»
        Ingen av valgene er en tilståelse. Begge er spillerlagrede og kan ikke velges om igjen.

        Spilleren finner deretter den avbrutte meldingen i politistasjonens arkiv. Den sier: «Ikke stol på det første klokkeslettet du får oppgitt. Sjekk hva klokken faktisk viser.» Avsenderen er ukjent.

        RockThatClock – meldingen
        «Jeg skjønner hvorfor folk tolker dette som en anklage. Men den advarer om klokkeslett, ikke om admin abuse. Vi må holde oss til det den faktisk sier.»

        RockThatClock – vedlikeholdsloggen
        «Dette er når systemet lagret linjen, ikke nødvendigvis når noen sto i rommet. Jeg har prøvd å forklare den forskjellen lenge. Det betyr ikke at jeg har redigert loggen.»

        Spilleren må levere både meldingen og vedlikeholdsloggen til RockThatClock. Deretter går saken inn i kapittel 6. De åtte siste hovedbevisene må også finnes, leveres og kobles før spilleren kan levere teori.

        DE TJUE DEDUKSJONENE
        1. Vaktliste + logg: faktisk aktivitet, men ingen navngitt person.
        2. Logg + vitne: to tidskilder; ikke et sikkert minutt.
        3. Inventar + skisse: mulig brikke og alternativ rute; ingen identitet.
        4. Skisse + kvittering: pakken kan ha gått via servicegangen.
        5. Kvittering + manifest: vekt og tau støtter at det er samme forsendelse.
        6. Manifest + regnskap: NORDLYS-17 og skjult betaling; R.K. er ikke identifisert.
        7. Logg + regnskap: HMS undersøkte samme referanse; mulig motiv, ikke bevis.
        8. Logg + kalibreringslapp: veggklokken kunne vise feil mens serverloggen gikk.
        9. Regnskap + kalibreringslapp: R.K.-merket knytter pengesporet til klokkemekanismen, ikke til en sikker person.
        10. Logg + operatørprotokoll: administrativ overføring og en gammel nøkkel.
        11. Kalibreringslapp + operatørprotokoll: samme merke knytter sporene sammen, men viser ikke hvem som handlet.
        12. Logg + melding: noen advarte om tidsavvik; avsender og hensikt er ukjent.

        UTVIDET ETTERFORSKNING – ÅTTE NYE STEDER
        Når de tolv første hovedsporene er ferdig behandlet, åpnes kapittel 6 – den siste kontrollkjeden. De åtte nye stedene er obligatoriske deler av samme hovedhistorie, ikke valgfrie ekstramål. Hvert funn utløser en egen deduksjon som må løses før neste sted åpnes. Deretter leveres dokumentet til riktig NPC.

        13. Fengselscellene: Avhørsnotatet viser at en adgangsbrikke ble meldt savnet, men aldri fysisk levert tilbake. Proxmiozz innrømmer at saken ble lukket for lett.
        14. NerdOmegas lab: Tre teststasjoner sammenligner mørkeblå tråd, tre-strek-symbolet og tidskildene. NerdOmega krever at spillerne skiller teknisk sammenheng fra identifikasjon.
        15. Xaphams kontrollrom ved reaktoren: Spilleren tar heisen ned og finner strøm- og heisrapporten. Et kort spenningsfall og en heistur er registrert, men brukerfeltet mangler. Xapham presiserer at reaktorsikkerheten ikke ble brutt.
        16. Proxmiozz Militærmuseum: Katalogen viser at R.K. var en eldre operatørkode brukt av flere. Proxmiozz ber spillerne følge serienummeret, ikke gjette ut fra initialer.
        17. Proxmiozz bryggeri: Spilleren bruker jetpack for å komme til kjelleren og finner en fraktbok. Vekten 17,4 kg og en betaling før flyttingen tyder på planlagt transport, men ikke hvem som bestilte den.
        18. NerdOmegas pub: Et notat viser at NerdOmega advarte HMS mot NORDLYS-17 og servicegangen. Han innrømmer at han holdt tilbake opplysningen fordi han fryktet nye inspeksjoner.
        19. BlockParty XMAS-lobbyen: Et symbolkort viser at tre-strek-merket var arkivert før overføringen. Det knytter den gamle kontrollmodulen til kalibreringssporet.
        20. BlockParty CLASSIC-lobbyen: Et gammelt operatørkort har samme serienummer som nøkkelen i protokollen. Spilleren må ta kortet med tilbake til NerdOmega. Hvis /bp tvinger spilleren inn i en kamp eller hindrer uttak, skal reservekopien i labben brukes.

        De åtte nye deduksjonene handler om brikkens kontrollkjede, laboratoriets sammenligning, strøm og klokke, R.K.-koden, planlagt transport, NerdOmegas advarsel, symbolets alder og Classic-kortets serienummer. De beviser ikke alene hvem som drepte HMS.

        AVSLUTNING
        Spilleren leser /jul sak og leverer en begrunnet teori med /jul teori <navn> <begrunnelse>. Det er lov å være usikker; spillet krever at alle hovedspor er behandlet, ikke at arrangøren hjelper med en gjetning.

        FASITEN
        Den endelige løsningen er låst for alle til 24. desember 2026, Europe/Oslo. Ikke legg fasiten i spillerbøker, skilt, NPC-dialog eller åpne kister. Bruk /jul admin fasit for status. /jul admin fasit reveal kan først brukes på julaften.
        """;

    private static final String SETUP = """
        JULEMYSTERIET – OPPSETT
        ADMINMANUAL FOR MINECRAFT 1.21.1

        FØR DU STARTER
        Modden er laget for Minecraft 1.21.1 og NeoForge 21.1.265. Java 21 kreves. Easy NPC Core 7.22.2 og Easy NPC Config UI 7.22.2 skal være installert på server og klienter. FTB Chunks er valgfritt. Ta backup av verden før du bygger ut åsted og bevis.

        KORTVERSJON – DET SOM MÅ GJØRES
        1. Opprett og bind samtale-NPC-ene Proxmiozz, NerdOmega, LFPSAS, Xapham og RockThatClock. Du kan binde flere kopier av samme NPC-navn ved flere steder; fremdriften er personlig og deles mellom kopiene.
        2. Plasser alle tjue hovedbevisene. Ekstra NPC-kopier med samme navn kan brukes ved de nye stedene.
        3. Kjør /jul admin setup og rett eventuelle MANGLER.
        Alt annet – NPC-ruter, dører, sidespor og julebjeller – er valgfritt.

        DE FEM NPC-ENE
        Opprett disse Easy NPC-ene med nøyaktig navn:
        • Proxmiozz – inne på politistasjonen.
        • NerdOmega – ved låven/basen.
        • LFPSAS – utenfor huset sitt.
        • Xapham – ved serverbasen.
        • RockThatClock – i fjerde etasje på HMS HQ.
        Ikke opprett en samtale-NPC som heter HMS. RockThatClock er den levende karakteren. En egen taus Easy NPC ved åstedet kan hete HMS og brukes som liggende lik-prop; den er valgfri dekorasjon. Hvis du binder lik-propen, bruk den eksplisitte kommandoen /jul admin npc bind <targets> mens du står ved den. bind-nearest ignorerer HMS-propen med vilje.

        ANBEFALTE NPC-KOPIER – MINDRE TILBAKEVENDING
        For en mer sømløs rute kan du plassere flere kopier med samme navn ved stedene der dokumenter skal leveres:
        • Proxmiozz: politistasjonen (start), sjørøverskipet, militærmuseet og bryggeriet.
        • NerdOmega: låven/basen (start), casinoet, laboratoriet, puben og laboratoriet som returpunkt fra BlockParty.
        • Xapham: serverbasen og kontrollrommet ved reaktoren.
        • LFPSAS: huset/hagen.
        • RockThatClock: fjerde etasje på HMS HQ.
        Alle kopiene deler spillerens samme saksmappe og fremdrift. De trenger ikke egne oppdrag eller egen progresjon. Dette er anbefalt for å unngå unødvendige turer tilbake til hovedbasene. NPC-ruter er valgfrie; en kopi langt fra en hovedrutes startpunkt skal brukes som en stasjonær samtale-NPC.

        BIND NPC-ENE
        Stå helt inntil én Easy NPC om gangen. Kjør:
        /jul admin npc bind-nearest
        Gjenta for alle fem. Kommandoen hopper over vanlige mobs og andre entiteter. Sjekk at riktig figur ble valgt. Modden lager dialogene automatisk dersom NPC-en ikke allerede har en egen samtale. Ikke fyll Dialog-fanen manuelt først.
        Hvis en feil NPC ble valgt, stå nær riktig figur og bind den. Andre Easy NPC-er blir ikke endret med mindre du binder dem.

        DE TJUE HOVEDBEVISENE
        Alle tjue må plasseres. Du velger selv koordinater og om hvert bevis skal være synlig eller nedgravd. Bruk /jul admin evidence list for oversikt.
        1. vaktliste – politistasjonen, vaktkontoret. Anbefalt surface.
        2. hms_logg – HMS HQ, ved inngangen/uteområdet. Anbefalt buried.
        3. analyse – NerdOmegas arbeidsbord i låven. Anbefalt surface.
        4. vitne_notat – mellom LFPSAS sitt hus og NerdOmegas bygg. Anbefalt buried.
        5. inventar – lager-/inventarområdet i HMS HQ. Anbefalt surface.
        6. skisse – Xaphams planleggingsbord. Anbefalt surface.
        7. leveranse – varemottaket ved HMS HQ. Anbefalt buried.
        8. sjopiratskip_manifest – lasterommet på sjørøverskipet i sentrum. Anbefalt buried.
        9. casino_regnskap – casinoets interne regnskapsområde. Anbefalt surface.
        10. clockwork_note – bak veggklokken i fjerde etasje. Anbefalt buried.
        11. operator_ledger – teknisk rom ved fjerde etasje. Anbefalt buried.
        12. melding – politistasjonens arkiv.
        13. cell_report – fengselscellene i første etasje på politistasjonen.
        14. lab_samples – NerdOmegas lab.
        15. reactor_report – Xaphams kontrollrom ved reaktoren (heis).
        16. museum_catalog – Proxmiozz Militærmuseum.
        17. brewery_ledger – Proxmiozz bryggeri, kjelleren (jetpack).
        18. pub_note – NerdOmegas pub.
        19. xmas_symbol – BlockParty XMAS-lobbyen.
        20. classic_token – BlockParty CLASSIC-lobbyen. Test /bp-flyten først. Hvis spilleren ikke kan forlate lobbyen med funnet, plasser reservekopien i NerdOmegas lab og bruk den som alternativt hentested. Anbefalt surface.

        SURFACE – ITEM FRAME
        1. Plasser en tom item frame på veggen.
        2. Stå innen 2,5 blokker fra rammen.
        3. Kjør /jul admin evidence place vaktliste surface (bytt ID).
        Modden legger et navngitt papir-/symbolobjekt i rammen. Spilleren høyreklikker rammen og får en signert Written Book. Rammen blir låst mot rotasjon og ødeleggelse mens den er registrert.
        Stå nær riktig ramme. Hvis flere tomme rammer står tett, kan den nærmeste bli valgt. Plasser derfor én om gangen.

        BURIED – NEDGRAVD CACHE
        1. Velg en dekkblokk spilleren kan grave med spade: gressblokk, jord, grov jord, rotfestet jord, podsol, mycel, sand, rød sand, grus, snø eller snøblokk.
        2. Se direkte på blokken.
        3. Kjør /jul admin evidence place hms_logg buried (bytt ID).
        Spilleren må grave opp akkurat denne blokken med spade. En kiste vises i hullet kun for den spilleren. Høyreklikk kisten for dokumentet. Den virkelige blokken gjenopprettes når spilleren går minst åtte blokker unna, bruker /jul leave eller logger ut.
        Det må være luft over dekkblokken. Nedgravde cacher må stå minst sju blokker fra hverandre i X eller Z og ikke overlappe i høyde. Ikke bygg en permanent kiste på markørposisjonen.

        VALGFRIE SIDESPOR
        bonus_sjopiratskip – anbefalt i kapteinens lugar på sjørøverskipet. Låses opp etter at hovedmanifestet er levert til Proxmiozz.
        bonus_casino_regnskap – anbefalt bak spillebordene/i casinoets bakrom. Låses opp etter at bonusmanifestet er funnet.
        Disse to dokumentene er valgfrie og teller ikke i hovedsakens tjue bevis eller tjue deduksjoner.
        LFPSAS sine julebjeller: julebjelle_1, julebjelle_2 og julebjelle_3. Plasser dem i hagen: først i snøen, deretter ved lyslykten, til slutt ved grantreet. De låses opp i rekkefølge etter at LFPSAS har fortalt om dem. Alle tre leveres tilbake til LFPSAS for en engangsbelønning.

        KONTROLLER OPPSETTET
        Kjør:
        /jul admin setup
        Du skal se 20/20 hovedbevis og 5/5 samtale-NPC-er. NPC-kontrollen ser bare entiteter i innlastede chunks. Hvis en NPC vises som MANGLER, reis til eller last inn området der den står og kjør kontrollen på nytt før du binder den på nytt. Hvis et bevis mangler, plasser det. /jul admin evidence list viser alle bevis, inkludert valgfrie.
        Oppsettet krever ikke pathfinding eller dørregistrering. Sørg for jetpack før bryggerikjelleren og test /bp før du bestemmer om CLASSIC-beviset skal ligge i lobbyen eller i labben.

        VALGFRITT – NPC-RUTER
        NPC-ene kan gå foran spilleren. Dette er bare ekstra animasjon og er ikke nødvendig for historien.
        Scene-ID-er:
        proxmiozz_office
        nerdomega_bunker
        lfpsas_garden
        xapham_serverroom
        rockthatclock_fourth_floor
        proximozz_city
        For hver rute: stå på første punkt og kjør /jul admin npc path start <scene>. Gå til neste sted og kjør /jul admin npc path add <scene>. Gjenta, maks ti punkter. /jul admin npc path list <scene> viser ruten.
        For å få NPC-en til å vente ved en overgang: /jul admin npc path stop <scene> <punkt> <melding>. Neste punkt er stedet spilleren må nå, for eksempel utgangen fra en heis. NPC-en flyttes dit når spilleren kommer fram.
        Proxmiozz sin sentrumsrute krever minst fire punkter, stopptekst på punkt 1 (sjørøverskipet) og punkt 3 (casinoet), alle i samme dimensjon. Ellers kan spilleren gå selv.

        DØRER OG FTB CHUNKS
        Hvis en NPC-rute går gjennom en claimet dør, se på døren og kjør /jul admin door add. Registrer hver dør separat. /jul admin door list viser antallet. /jul admin door remove fjerner registreringen.
        Spillere i aktiv mysterimodus kan bruke registrerte dører, knapper og spaker. Andre blokkinteraksjoner, blokkplassering og blokkødeleggelse er sperret. FTB Chunks er valgfritt; modden forsøker å bruke et kortvarig spillerbasert bypass når det trengs. Test dette i den faktiske claim-konfigurasjonen.

        TESTSPILL
        1. Kjør /jul admin reset <spiller> for en testspiller.
        2. Testspilleren skriver /jul.
        3. Start hos Proxmiozz, finn vaktlisten, lever den og fortsett etter /jul status og /jul luke.
        4. Test at hver NPC åpnes i riktig kapittel, og at riktig dokument kan leveres.
        5. Test alle tjue deduksjoner. Feil svar skal gi hint og la spilleren prøve igjen.
        6. Test minst én surface-frame og én buried-cache med en vanlig spiller i claim.
        7. Test at cacheblokken gjenopprettes når spilleren går unna eller bruker /jul leave.
        8. Test RockThatClock sine to avhørsvalg, og at bare ett av alternativene kan velges.
        9. Fullfør deretter kapittel 6: cellene, labben, reaktoren, militærmuseet, bryggerikjelleren, puben, XMAS-lobbyen og CLASSIC-lobbyen. Hvert dokument skal leveres og kobles. Først etter alle tjue hovedbevis, tjueen leveringer og tjue deduksjoner kan spilleren levere teori.

        SPILLERKOMMANDOER
        /jul – start/gjenoppta etterforskningen.
        /jul status – fremdrift, kapittel og neste steg.
        /jul luke – aktivt kapittel og oppgave.\n        /jul koordinater – nøyaktig plassering av neste tilgjengelige hovedbevis.
        /jul bevis – liste funn.
        /jul bevis <id> – les et dokument.
        /jul sak – samlet etterforskningsmappe.
        /jul teori – vis egen teori.
        /jul teori <navn> <begrunnelse> – lever teori når saken er komplett.
        /jul leave – avslutt aktiv modus; fremdriften beholdes.

        ADMIN-KOMMANDOER
        /jul admin npc bind-nearest – bind nærmeste Easy NPC.
        /jul admin evidence list – alle plasseringer.
        /jul admin evidence place <id> surface – bind item frame.
        /jul admin evidence place <id> buried – velg dekkblokk.
        /jul admin evidence remove <id> – fjern plassering.
        /jul admin setup – kontroller obligatorisk oppsett.
        /jul admin guide – kort oppskrift i chat.
        /jul admin reset <spiller> – nullstill én spillers fremdrift.
        /jul admin fasit – privat status.
        /jul admin fasit reveal – publiser fasiten; virker først 24. desember 2026 norsk tid.
        /jul admin door add/remove/list – administrer mysteriedører.
        /jul admin npc path ... – valgfrie NPC-ruter.

        VIKTIG OM FASITEN
        Den globale løsningen er konfigurert privat og kan ikke avsløres før 24. desember 2026 (Europe/Oslo). Ikke endre eller omgå denne sperren. Ikke legg fasiten i spillerbøker eller åpne NPC-dialoger. Test gjerne hele mysteriet samme dag; bare den endelige avsløringen er datolåst.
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
