# Administratorhandbok – Hvem drepte HMS?

**HMNs Julekalender 1.0.01**  
Minecraft 1.21.1 · NeoForge 21.1.265 · Java 21 · Easy NPC Core 7.22.2

Denne håndboken tar deg fra en ren serverinstallasjon til en ferdig plassert og kontrollert spillverden. Den beskriver de faktiske kommandoene som er registrert i modden. Bygg, NPC-modeller, utstyr og rekvisitter må plasseres manuelt i Minecraft; modden bygger ikke hus eller scenografi for deg. Historien har sju dramatiske akter, men spillet viser seks progresjonskapitler. Se den kanoniske historien for koblingen mellom dem.

> **Viktig:** Ta backup av verden før du setter opp bevis, props eller NPC-er. Gjør først hele oppsettet i en kopi av produksjonsverdenen.

## Viktig ved oppgradering fra den gamle historien

Første oppstart med denne historieversjonen oppdager automatisk eldre SavedData og utfører en engangsmigrering:

- Gamle bevisplasseringer og gamle NPC-følgeruter nullstilles. De fem historiske NPC-ene får nye dialogtrær når de lastes/bindes.
- Gammel spillerprogresjon, gamle avhørsvalg og tidligere avslørt fasit nullstilles.
- Gamle bevis-ID-er fjernes fra den aktive katalogen.
- Gamle item-frame-bevis som fortsatt finnes i verden, fjernes når området lastes og mysteriet synkroniseres.
- Inventarbackup som trengs for å gjenopprette spillernes gjenstander, beholdes.
- Registrerte dører og blokkprops beholdes.

Etter oppgraderingen må administratoren plassere alle ti nye bevis på nytt og eventuelt lage nye NPC-ruter. Ta alltid backup før første oppstart.

## 1. Krav og installasjon

Installer følgende på både server og klienter:

| Del | Krav |
|---|---|
| Minecraft | 1.21.1 |
| Modloader | NeoForge 21.1.265 |
| Java | Java 21 |
| Easy NPC Core | 7.22.2 |
| Easy NPC Config UI | 7.22.2 anbefales |
| FTB Chunks | Valgfritt |
| HMNs Julekalender | 1.0.01 eller nyere bygg fra prosjektgrenen |

Start serveren én gang etter installasjon. Kontroller at modden og Easy NPC lastes uten feil før du begynner å plassere innhold.

## 2. HMS HQ – anbefalt romfordeling

HMS HQ har både en fjerde etasje og en kjeller. Bruk dem til to tydelige deler av mysteriet:

### Fjerde etasje: kontoret og åstedet

Her skal spillerne møte det som ser ut som åstedet.

- Plasser HMS-kroppen i HMS sitt kontor, gjerne på gulvet ved skrivebordet.
- Bruk en papirlapp eller en bok som ren scenografi ved kroppen eller på skrivebordet.
- Plasser **hms_logg** like ved skrivebordet/åstedet. Dette er et ekte hovedbevis i spillets beviskjede, og skal derfor registreres som en virtuell beviskasse.
- Det låste tekniske rommet med **operator_ledger** kan fortsatt ligge ved fjerde etasje.

### Kjelleren: klokkemekanismen

Flytt de tekniske klokke-rekvisittene hit.

- Bygg en gammel veggklokke og en synlig redstone-mekanisme.
- Plasser **clockwork_note** bak veggklokken i kjelleren.
- Redstone dust, repeaters, comparators, redstone lamps og redstone torches fungerer godt som permanent scenografi.
- Bruk gjerne ledninger eller redstone-støv som peker mot en teknisk forbindelse opp mot resten av bygget.

Ikke plasser selve HMS-kroppen i kjelleren. Den hører hjemme i kontoret i fjerde etasje. Den dekorative lappen ved kroppen er ikke et nytt bevis; spillerne finner og registrerer **hms_logg** gjennom den vanlige bevismekanikken.

## 3. Forstå de tre typene scenografi

### A. Permanent verdensbygg

Dette er arkitekturen og alt som skal være synlig for alle, også når de ikke har startet mysteriet:

- vegger, gulv, tak, trapper og korridorer
- dører, fengselsceller og heiser
- bord, pulter, bokhyller, kister og tønner
- sjørøverskip og casino
- veggklokke, redstone-krets og juletrær

Ikke registrer slike blokker som skjulte props. De skal være en del av verden.

### B. Skjulte blokkprops

En blokk kan registreres med `/jul admin prop add` dersom den:

1. ikke er luft,
2. ikke har en block entity,
3. ikke er en væskeblokk.

**Vanlige blokker med kollisjon er nå tillatt.** Du kan for eksempel bruke stein, murstein, treplanker, bokhyller, glass, trapper og dekorative veggblokker. Blokkens state-egenskaper – som retning og form – lagres og gjenopprettes når prop-en fjernes.

| Minecraft-blokk | Bruksområde |
|---|---|
| Stone Bricks / Deepslate Bricks | vegger, søyler og bygningsdetaljer |
| Oak Planks / Dark Oak Planks | vegger, gulv-look og panel |
| Bookshelf | bokhyller og arkiv |
| Glass / Tinted Glass | vinduer og glassvegger |
| Stairs / Slabs / Walls | møbler, kanter og rominndeling |
| Lantern / Candle | lys og stemning |
| Redstone Dust / Torch / Repeater | teknisk scenografi |

**Block entities støttes ikke.** Ikke bruk chest, barrel, furnace, sign, banner, lectern eller andre blokker som trenger en block entity. Væskeblokker støttes heller ikke. Enkle blokkmodeller uten block entity fungerer best.

En fysisk prop er scenografi, ikke en funksjonell verdensblokk: den har ingen server-side block entity, inventar, redstone-funksjon eller kollisjon for serverstyrte mobs/NPC-er. Spilleren ser blokkmodellen og får lokal kollisjon i klienten når `/jul` er aktivt. Ikke bruk props som gulv, plattformer, trapper spillerne må gå på, fungerende dører eller nødvendige redstone-mekanismer.

Når du registrerer en blokk, lagrer modden original blokk/state og fjerner selve blokken fra den delte serververdenen. Spillere uten aktiv `/jul` ser luft på stedet; spillere i mysteriet får en personlig blokk-overlay. Når prop-en fjernes, gjenopprettes den opprinnelige blokken.

En **bell-item** kan brukes som utstyrsrekvisitt på en Easy NPC. Den plasserte bell-blokken kan også brukes som visuell prop dersom den ikke har block entity og ikke er en væskeblokk.

### C. Easy NPC-rekvisitter

Bruk Easy NPC når du trenger gjenstander, figurer eller små scenedetaljer som skal være synlige bare under mysteriet.

Eksempler på vanilla Minecraft-items som passer som rekvisitter:

- paper og written_book – notater, rapporter og dokumenter
- book og feather – arkiv, notatbok og skriveutstyr
- clock – tids- eller klokkespor
- map og compass – kart, ruteplan og navigasjon
- redstone dust, repeater eller comparator-item – tekniske rekvisitter
- tripwire hook og string – lås, snor eller pakkemerking
- blue dye og red dye – fargekoder og merker
- gold nugget – liten metallbrikke eller symbolsk token
- glow berries – julelys eller dekor

Minecraft har ikke en standard julekule-item. Bruk red dye, green dye eller gold nugget som enkel scenografi. Bruk spruce leaves/logs og snø til et permanent juletre.

Easy NPC-er som bindes som props får ingen samtale eller oppdragslogikk. De blir stille og vises bare for spillere med aktiv `/jul`.

## 4. Opprett de fem samtale-NPC-ene

Opprett Easy NPC-er med disse nøyaktige visningsnavnene:

| NPC-navn | Plassering |
|---|---|
| Proxmiozz | Politistasjonen |
| NerdOmega | NerdOmegas base |
| LFPSAS | Huset/hagen |
| Xapham | Xaphams base |
| RockThatClock | HMS HQ, fjerde etasje |

Stå inntil riktig figur og bruk:

```text
/jul admin npc bind-nearest
```

Kommandoen binder nærmeste Easy NPC innen tre blokker, men bare når navnet samsvarer med en av de fem samtale-NPC-ene. Den erstatter alltid NPC-ens tidligere samtaletre med den nye mysteriedialogen. Eventuell egen dialog på disse fem figurene blir overskrevet.

Du kan også binde valgte entiteter med:

```text
/jul admin npc bind <targets>
```

Ekstra NPC-kopier er ikke nødvendige. Hvis du vil redusere løping, kan du plassere en Proxmiozz-kopi ved sjørøverskipet eller en NerdOmega-kopi ved casinoet. **Kopier med samme navn deler samme spillerprogresjon.** Bind hver kopi. Kontrollen kan bare se NPC-er i chunks som er lastet; stå nær området når du kjører oppsettskontrollen.

## 5. Opprett HMS-kroppen

1. Opprett en humanoid Easy NPC med nøyaktig navnet **HMS**.
2. Plasser den liggende på gulvet i HMS sitt kontor i fjerde etasje.
3. Gi den gjerne paper eller written_book som synlig rekvisitt, eller legg en papirlapp på skrivebordet.
4. Bind den med `/jul admin npc bind <targets>`.

Når en Easy NPC med navnet HMS bindes, setter modden automatisk sovende/liggende pose, slår av AI, gjør figuren taus og skjuler den for spillere uten aktiv mysterimodus. Dette er en **stedfortrederfigur** som skal se ut som åstedets kropp. Den er ikke en separat drept HMS-person: i fasiten avsløres det at RockThatClock var HMS, og at han iscenesatte identitetens død. HMS-figuren er **ikke** en samtale-NPC. Ikke bind den som RockThatClock.

Det virkelige hovedbeviset ved åstedet er den virtuelle bevismarkøren for **hms_logg**. En fysisk papirrekvisitt er bare visuell scenografi og skal ikke erstatte bevismarkøren.

## 6. Bind andre Easy NPC-er som props

Opprett modeller du ønsker å bruke som vakter, statister eller scenefigurer. Utstyr dem i Easy NPC-grensesnittet med vanlige Minecraft-items og bruk:

```text
/jul admin npc bind-prop <targets>
```

De blir stille, får ingen samtale og vises bare for spillere som har startet mysteriet med `/jul`.

## 7. Registrer skjulte blokkprops

**Viktig: Bygg først, registrer etterpå.** `/jul` er ikke en byggemodus. Mens mysteriet er aktivt, sperrer modden vanlig blokkplassering og blokkbrudd for å beskytte verden.

Riktig arbeidsflyt:

1. La `/jul` være AV. Bygg og plasser dekorblokken på vanlig måte.
2. Når blokken er ferdig, skriv `/jul` for å gå inn i mysteriet. Den uregistrerte blokken skal fortsatt være synlig for deg.
3. Se direkte på blokken og kjør `/jul admin prop add`. Den blir nå skjult for spillere som ikke er i `/jul`, mens du fortsatt ser den.
4. La `/jul` være aktivt når du kontrollerer de registrerte propsene. Når du skriver `/jul leave`, skal propsene skjules også for deg.

Hvis du må endre en registrert prop: gå inn i `/jul`, se på prop-blokken og kjør `/jul admin prop remove`. Skriv deretter `/jul leave`, bygg om blokken, gå inn i `/jul` igjen og registrer den på nytt med `/jul admin prop add`.

Se direkte på blokken du vil registrere, innen åtte blokker:

```text
/jul admin prop add
```

For å fjerne registreringen: se på blokken mens du er i `/jul`, og bruk:

```text
/jul admin prop remove
/jul admin prop list
```

Når en prop registreres, lagres original blokk og alle state-egenskaper før den virkelige blokken fjernes fra den delte verdenen. Modden sender deretter en spiller-spesifikk blokktilstand: luft til spillere uten aktiv `/jul`, og den lagrede blokkmodellen til spillere i mysteriet. Ved fjerning gjenopprettes originalblokken. Synligheten synkroniseres på nytt ved chunkoppdatering.

## 8. Plasser de 10 obligatoriske hovedbevisene

Den omarbeidede historien bruker **nøyaktig ti bevis-ID-er totalt**. Den gamle beviskatalogen og de gamle samleoppdragene er fjernet fra den aktive modden. Det finnes ingen valgfrie ekstraspor eller ekstra bevis-ID-er i denne historien. Bruk bare de ti ID-ene i tabellen nedenfor.

Ingen permanente kister eller item frames skal brukes som hovedbevis. Alle hovedbevis er virtuelle, personlige beviskasser med tønneutseende. De vises bare for spillere som har låst opp det aktuelle sporet.

### Surface – synlig markør

1. Stå ved funnstedet.
2. Se på en solid støtteblokk med luft rett over.
3. Kjør `/jul admin evidence place <id> surface`.
4. Når spilleren låser opp sporet og kommer nær nok, vises en virtuell beviskasse i luftblokken over støtten.

### Buried – nedgravd markør

1. Se på en egnet dekkblokk.
2. Kjør `/jul admin evidence place <id> buried`.
3. Spilleren må grave opp akkurat denne blokken med en spade.
4. En virtuell beviskasse vises på stedet bare for spilleren. Den delte verdensblokken brytes ikke, så andre spillere ser ikke et hull.

### Åpne en personlig beviskasse

Høyreklikk den synlige markøren. Modden åpner en privat kistevisning med saksdokumentet (Written Book). Spilleren må ta gjenstanden ut for at beviset skal registreres i sin egen fremdrift. Hvis visningen lukkes uten at noe tas ut, kan markøren åpnes igjen. Containeren opprettes kun for denne spilleren og øyeblikket; det finnes ingen delt kiste eller block entity i verden som kan tømmes av andre.

**Dokumenter og `/jul leave`:** Når spilleren avslutter mysteriet, gjenopprettes inventaret fra før etterforskningen startet. Dokumentbøkene fjernes da fra den midlertidige mysteriebeholdningen, men funnene er lagret i spillerens saksmappe. Neste gang spilleren skriver `/jul`, opprettes alle allerede funnede dokumentbøker på nytt i inventaret. Spilleren trenger ikke finne bevisene om igjen.

Støttede dekkblokker: grass block, dirt, coarse dirt, rooted dirt, podzol, mycelium, sand, red sand, gravel, snow og snow block. Det må være luft rett over dekkblokken. Ikke la nedgravde søkeområder overlappe; hold minst sju blokker mellom dem.

### Plasseringsliste – obligatoriske bevis

| Bevis-ID | Foreslått plassering | Anbefalt type |
|---|---|---|
| `hms_logg` | HMS HQ, kontoret i fjerde etasje ved åstedet/skrivebordet | Surface |
| `cell_report` | Politistasjonen – celle to, under benken | Buried |
| `vitne_notat` | Snøen mellom LFPSAS sitt hus og NerdOmegas bygg | Buried |
| `skisse` | Xaphams planleggingsbord | Surface |
| `leveranse` | HMS HQ, varemottaket | Buried |
| `sjopiratskip_manifest` | Sjørøverskipets lasterom | Buried |
| `casino_regnskap` | Casinoets regnskapsområde | Surface |
| `clockwork_note` | HMS HQ, bak veggklokken i kjelleren | Buried |
| `operator_ledger` | HMS HQ, låst teknisk rom ved fjerde etasje | Buried |
| `melding` | Politistasjonens arkivskap | Buried |

Plasseringslisten er ikke det samme som spillrekkefølgen. Modden styrer selv når hvert bevis blir tilgjengelig. Bruk `/jul admin evidence list` for å se registrerte bevis og plasseringer. Kontroller at alle ti ID-ene over er registrert før arrangementet.

For å fjerne én plassering:

```text
/jul admin evidence remove <id>
```

To bevis kan ikke bruke samme virtuelle markørposisjon. For nedgravde bevis avviser modden også søkeområder som overlapper.

## 9. Dører, falluker og porter

I aktiv `/jul`-modus er vanlige blokkinteraksjoner sperret for å beskytte verden. Spillere kan åpne dører, falluker og fence gates som er registrert i mysteriets adgangsliste. NPC-rutene bruker den samme listen og kan åpne registrerte dører mens NPC-en går.

Når en spiller eller NPC åpner en registrert dør, falluke eller port, lagres den opprinnelige tilstanden før blokken endres. Når siste spiller forlater mysteriet, settes døren tilbake. Hvis serveren krasjer, forsøker modden å gjenopprette tilstanden ved neste innlogging. En blokk som en administrator har erstattet, blir ikke overskrevet.

FTB Chunks kan være aktivert samtidig. Modden gir bare et kortvarig tilgangsvindu for godkjente mysterihandlinger (bevis, registrerte dører og bundne samtale-NPC-er); den skal ikke slå av claim-beskyttelsen generelt. Test alltid med en vanlig spillerkonto i et claim før arrangementet.

Se direkte på døren, falluken eller porten og kjør:

```text
/jul admin door add
/jul admin door remove
/jul admin door list
```

Registrer alle dører spillerne må åpne – ikke bare de NPC-ene går gjennom. Kommandoen registrerer dørens relevante posisjoner over og under treffpunktet.

**Knapper og spaker er ikke en del av denne tillatelseslisten.** Ikke bygg en nødvendig spilloppgave som krever at spilleren trykker på en knapp eller spak i `/jul`. Redstone-mekanismen ved klokke-sporet bør være scenografi, ikke en spillerstyrt knappoppgave.

## 10. Valgfrie NPC-følgeruter

Ruter er en visuell bonus. Spillerne kan alltid gå til stedene selv. En NPC-rute har maksimalt ti punkter, og alle punktene i én rute må ligge i samme dimensjon.

Aktuelle scene-ID-er:

- `proxmiozz_office`
- `nerdomega_bunker`
- `lfpsas_garden`
- `xapham_serverroom`
- `rockthatclock_fourth_floor`


Mens du står ved startpunktet for NPC-en:

```text
/jul admin npc path start <scene>
```

Gå deretter til hvert punkt og lagre det:

```text
/jul admin npc path add <scene>
```

Sett en ventetekst på et punkt:

```text
/jul admin npc path stop <scene> <punkt> <instruksjon>
```

Andre ruteverktøy:

```text
/jul admin npc path list <scene>
/jul admin npc path remove <scene> <punkt>
/jul admin npc path clear <scene>
```

En ventetekst gjør at NPC-en stopper og venter til spilleren når neste punkt. Bruk dette ved heis eller andre overganger: legg et punkt på inngangssiden, sett ventetekst der, og legg neste punkt der spilleren kommer ut. Når spilleren når neste punkt, flyttes NPC-en til den andre siden og ruten fortsetter.

NPC-en må stå nær første punkt når spilleren starter følgingen. NPC, spiller og rute må være i samme dimensjon. En NPC kan bare følge én spiller om gangen.

`/jul admin npc path list <scene>` viser nå også om hvert punkt er klart: dimensjonen må finnes, chunken må være lastet for kontrollen, og NPC-en må ha fri plass ved føttene og over hodet. Hvis et punkt står som ikke lastet, reis til området og kjør kontrollen på nytt. Hvis det står blokkert ståplass eller takhøyde, flytt punktet til en fri blokk.


## 11. BlockParty-reiser

For å konfigurere arenaene må administratoren stå på selve ankomstpunktet i samme dimensjon som spillerne skal bruke:

```text
/jul admin bp set classic
/jul admin bp set xmas
```

Spilleren må starte mysteriet først. Deretter kan spilleren bruke:

```text
/jul bp classic
/jul bp xmas
/jul back
```

`/jul back` returnerer spilleren til posisjonen som ble lagret før siste arena-reise. Returpunktet er én-gangs. Arena- og returteleporten støtter foreløpig bare samme dimensjon; den flytter ikke spilleren mellom separate servere eller dimensjoner. Sett destinasjonene på nytt for hver verden.

Test `/bp` på en vanlig spillerkonto før arrangementet. BlockParty-reiser er ikke en del av hovedmysteriets beviskjede og skal ikke være nødvendige for å fullføre historien.

Setup-kontrollen regner ikke verdenen som klar før alle ti bevisplasseringer, fem samtale-NPC-er og HMS-stedfortrederfiguren er registrert. Besøk områdene med alle NPC-ene før kontrollen; bare innlastede NPC-er kan telles. NPC-ruter og dørregistreringer vises separat fordi de må kontrolleres i den faktiske bygningen.

## Objective-feltet over hotbaren

Når spilleren er i `/jul`, vises én kort **OBJECTIVE**-linje over hotbaren. Den er personlig for hver spiller og oppdateres ved nye bevis, dokumentleveringer og løste beviskoblinger. Den skjules mens en tidsstyrt NPC-scene spiller.

- Hold målet kort: én handling om gangen.
- Bruk `/jul luke` for full forklaring.
- Bruk `/jul koordinater` for nøyaktig søkepunkt.
- Ikke legg lange fortellingsavsnitt i HUD-en.

## 12. Admin- og spillerkommandoer

### Spillerkommandoer

| Kommando | Funksjon |
|---|---|
| `/jul` | Start eller gjenoppta etterforskningen. |
| `/jul hjelp` | Viser spillerhjelp. |
| `/jul status` | Viser fremdrift og neste steg. |
| `/jul luke` | Viser aktivt kapittel og oppgave. |
| `/jul koordinater` | Viser koordinater til neste tilgjengelige bevis. |
| `/jul tips` | Gir et kontekstuelt hint om neste handling. |
| `/jul bevis` | Viser bevisene spilleren har funnet. |
| `/jul bevis <id>` | Leser et funnet dokument. |
| `/jul sak` | Viser saksoversikten og de fem hovedkoblingene. |
| `/jul samtaler [side]` | Leser NPC-meldingene fra din personlige samtalelogg, 40 per side. | |
| `/jul sak velg <kobling> <a|b|c>` | Registrerer en av de fem hovedkoblingene. Spillerne kan også velge i chatten. |
| `/jul teori` | Viser spillerens teori. |
| `/jul teori <navn> <begrunnelse>` | Leverer en begrunnet teori når alle krav er fullført. |
| `/jul bp classic` | Reiser til konfigurert CLASSIC-destinasjon. |
| `/jul bp xmas` | Reiser til konfigurert XMAS-destinasjon. |
| `/jul back` | Returnerer til lagret posisjon etter arena-reise. |
| `/jul leave` | Avslutter aktiv mysterimodus; fremdriften beholdes. |

### Admin-kommandoer

Alle `/jul admin`-kommandoer krever permission level 2 (operator).

| Kommando | Funksjon |
|---|---|
| `/jul admin bok handling` | Gir regiboken. |
| `/jul admin bok oppsett` | Gir denne oppsettmanualen som Written Book i Minecraft. |
| `/jul admin guide` | Viser kort oppsettsoppskrift i chatten. |
| `/jul admin setup` | Kontrollerer hovedbevis, samtale-NPC-er, ruter, props og dører. |
| `/jul admin evidence list` | Viser bevisplasseringene. |
| `/jul admin evidence place <id> surface` | Plasserer en synlig virtuell bevismarkør. |
| `/jul admin evidence place <id> buried` | Plasserer en nedgravd virtuell bevismarkør. |
| `/jul admin evidence remove <id>` | Fjerner bevisplasseringen. |
| `/jul admin prop add` | Registrerer blokken du ser på som skjult prop. |
| `/jul admin prop remove` | Fjerner prop-registreringen for blokken du ser på. |
| `/jul admin prop list` | Viser registrerte blokkprops. |
| `/jul admin door add/remove/list` | Administrerer dører, falluker og porter. |
| `/jul admin npc bind-nearest` | Binder nærmeste godkjente samtale-NPC. |
| `/jul admin npc bind <targets>` | Binder valgte Easy NPC-er; navnet HMS gir kropp-prop. |
| `/jul admin npc bind-prop <targets>` | Binder valgte Easy NPC-er som stille rekvisitter. |
| `/jul admin npc waypoint <scene>` | Lagrer eldre enkelt-veipunkt for en NPC-scene. |
| `/jul admin npc waypoints` | Viser eldre enkelt-veipunkter. |
| `/jul admin npc path ...` | Oppretter og administrerer NPC-følgeruter. |
| `/jul admin bp set classic/xmas` | Lagrer ankomstposisjonen for en BlockParty-arena. |
| `/jul admin reset <spiller>` | Nullstiller én spiller som er online. |
| `/jul admin fasit` | Viser privat status for fasiten. |
| `/jul admin fasit reveal` | Avslører den globale fasiten for alle. |
| `/jul admin fasit set <morder> <forklaring>` | Overstyrer fasit og forklaring manuelt. |

## 13. Fremdrift og fasit

Hovedhistorien krever nøyaktig:

- 10 hovedbevis funnet
- 10 dokumentleveringer til riktig NPC
- 5 hovedkoblinger registrert
- Ingen obligatoriske avhørsvalg eller valgfrie samleoppdrag

Alle kapitler kan gjennomføres samme dag. Det finnes ingen kalender- eller datolås. Spillerne leverer en begrunnet teori med `/jul teori <navn> <begrunnelse>`. Teorien lagres, men spillerne får ikke vite om den er riktig før administrator avslører fasiten.

Fasiten er **global for verden**, ikke individuell per spiller. Når du bruker `/jul admin fasit reveal`, avsløres den for alle. Vent til spillerne er klare.

`/jul admin reset <spiller>` nullstiller bare den valgte spillerens etterforskningsmappe. Bevisplasseringer og global fasit beholdes. Spilleren må være online når kommandoen kjøres.

## 14. Oppsettskontroll og test

Kjør først:

```text
/jul admin setup
/jul admin evidence list
/jul admin prop list
/jul admin door list
```

Oppsettskontrollen forventer **10/10 plasserte hovedbevis** og **5/5 bundne samtale-NPC-er**. Den viser også ruteinformasjon og antall props/dører. NPC-er i chunks som ikke er lastet kan vises som manglende; reis til området og kjør kontrollen på nytt.

Kontrollen kan ikke vite om en dør du har glemt faktisk trengs i ditt bygg, om en heis virker, om en prop står pent, eller om alle NPC-dialogene fungerer i live server. Den erstatter derfor ikke en spilltest.

### Solo-smoketest før arrangementet

1. Bruk en testkonto og kjør `/jul admin reset <spiller>`.
2. Start med `/jul`; kontroller at første oppgave peker til åstedet i fjerde etasje på HMS HQ.
3. Finn, les og lever alle ti dokumentene til riktig NPC i oppgitt rekkefølge.
4. Registrer de fem koblingene. Feil svar skal gi et hint og la spilleren prøve igjen.
5. Kontroller at alle NPC-spørsmål og dokumentleveringer utløser separate chatmeldinger med 4,5 sekunder mellom hver melding. Avbryt en bevisreaksjon og start den på nytt via «Spill av reaksjonen på nytt» hos NPC-en. Bruk `/jul samtaler [side]` for å kontrollere at samtalene lagres og kan leses på nytt.
6. Test surface- og buried-markører, både før og etter opplåsing.
7. Test alle dører, falluker og porter i `/jul`.
8. Test eventuell heis og teleport separat fra hovedhistorien.
9. Kontroller at HMS-kroppen og props forsvinner når du bruker `/jul leave`, og at de vises igjen ved ny start.
10. Fullfør alle kapitlene og kontroller at RockThatClock først da tilbyr finalescenen. Spill gjennom hele scenen og kontroller at han sier «Jeg drepte HMS.»
11. Fullfør alle krav og lever en teori. Ikke avslør fasiten før spillerne er ferdige.

### Flerpersontest

Fremdrift og bevis er lagret per spiller, og markører er designet for å være personlige. NPC-kopier med samme navn deler den samme NPC-identiteten og spillerprogresjonen er likevel individuell. Samtidig bruk av samme NPC og samtidige scenefølgeruter bør testes med to klienter før et større arrangement. Hvis du ikke har to kontoer tilgjengelig, noter dette som en utestet del av releasekontrollen; ikke anta at en kompilering alene beviser dette.

## 15. Feilsøking

| Problem | Kontroller |
|---|---|
| Beviskassen vises ikke | Sjekk at spilleren har aktiv `/jul`, at sporet er låst opp, at riktig dimensjon/anker er brukt, og at surface-markøren har luft over støtteblokken. |
| Buried-bevis kan ikke graves opp | Bruk spade på nøyaktig dekkblokk. Kontroller at blokken er en av de støttede cover-blokkene og at beviset er tilgjengelig for spilleren. |
| Beviset er synlig for feil spiller | Ikke bruk permanente kister/item frames. Bruk bare bevisplassering via `/jul admin evidence place`. |
| Blokkprop vises ikke | Kontroller at den er registrert, at den ikke har block entity eller væske, at chunken er lastet og at spilleren har startet `/jul`. Husk at props ikke har server-side kollisjon eller redstone-funksjon. |
| Prop kan ikke fjernes | Start `/jul`, se direkte på prop-blokken og kjør `/jul admin prop remove`. |
| NPC mangler | Kontroller nøyaktig navn og binding. Last chunken og kjør `/jul admin setup` på nytt. |
| NPC-dialog mangler | Bind Easy NPC-en på nytt og kontroller at NPC-en ikke har en egen dialog som erstatter moddens startdialog. |
| Dør åpnes ikke | Se på døren og kjør `/jul admin door add`. Kontroller også falluker og porter. Knapper/spaker er ikke tillatt spillerinteraksjon i `/jul`. |
| NPC følger ikke ruten | Kontroller at NPC, spiller og alle rutepunkter er i samme dimensjon; at NPC står nær første punkt; og at dørene er registrert. |
| Arena-teleport feiler | Sett arenaen på nytt fra riktig dimensjon. Arena-reise støtter bare samme dimensjon. |
| Progress mangler etter relog | Spilleren må starte `/jul` igjen etter innlogging. Fremdriften skal være lagret i verdenens data. |

---

**Releaseforbehold:** Et grønt GitHub Actions-bygg bekrefter kompilering og pakking av JAR-filen. Det bekrefter ikke en faktisk Minecraft-server-/klienttest, en komplett spillrunde eller samtidighet med flere spillere.


## Prop-wand areas (1.0.04)

Administrators can register an entire cuboid of scenery blocks with a wooden hoe:

1. Hold a **Wooden Hoe**.
2. Left-click the first corner block (corner 1).
3. Right-click the opposite corner block (corner 2).
4. Run `/jul admin prop add`.

The command registers every eligible non-air block in the inclusive cuboid. The current safety limit is 8,192 blocks per operation. Air, existing props, evidence anchor/display blocks, blocks with block entities, and fluid-bearing blocks are skipped. The original block states are journaled before the shared-world blocks are removed. The overlay is shown only to players with active `/jul`.

To start a new selection, left-click another first corner. Use `/jul admin prop list` to inspect registered props. `/jul admin prop remove` still removes one prop at a time by looking directly at it; area-wide removal is not part of this release.

**Important:** props remain visual scenery only. They do not provide server-side collision for NPCs/mobs, inventories, block-entity behavior, working redstone, or functional doors. Do not register functional floors or mechanisms.
