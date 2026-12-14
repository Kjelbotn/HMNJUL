# HMNs Julekalender – Hvem drepte HMS?

**Versjon 1.0.0** · Minecraft 1.21.1 · NeoForge 21.1.265 · Java 21

Full administratorhåndbok ligger i [`docs/ADMIN_HANDBOOK.md`](docs/ADMIN_HANDBOOK.md). Den kan også gis i spillet med `/jul admin bok oppsett`.

Et spillerbasert julekrim-mysterium for FTB: HMN. Spillerne rekonstruerer én hendelse gjennom 20 hovedbevis, 21 dokumentleveringer, 20 deduksjoner og seks avhørsvalg. Alle seks kapitler og den endelige fasiten kan gjennomføres samme dag. Det finnes ingen kalender- eller datolås.

De åtte tidligere tilleggsstedene er nå flettet inn i hovedhistorien: politistasjonens celler, NerdOmegas lab og pub, Xaphams reaktorkontrollrom, Proxmiozz Militærmuseum og bryggeri, samt BlockParty XMAS- og CLASSIC-lobbyene.

## Krav

- Minecraft 1.21.1
- NeoForge 21.1.265
- Java 21
- Easy NPC Core 7.22.2 på server og klient
- Easy NPC Config UI 7.22.2 anbefales
- FTB Chunks er valgfritt

Byggfil: `hmns_julekalender-1.0.0.jar`.

## Spillerflyt

1. Spilleren skriver `/jul` og får én konkret oppgave.
2. Spilleren går til stedet, finner en personlig bevismarkør og henter et signert dokument.
3. Dokumentet leses og legges fram for riktig NPC via samtalemenyen.
4. Når to relevante dokumenter er funnet, vises en deduksjon med tre svar. Feil svar gir hint og nytt forsøk.
5. Seks NPC-avhør krever at spilleren velger én av to oppfølgingsretninger. Valget lagres.
6. Neste sted åpnes først når nødvendige funn, deduksjoner, leveringer og avhørsvalg er registrert.
7. Når alle krav er fullført, leverer spilleren en egen teori. Fasiten kan åpnes umiddelbart etter at teorien er levert.

Fremdrift er personlig per spiller. NPC-kopier med samme navn deler samme progresjon. En spiller kan derfor se en bevismarkør som en annen spiller ennå ikke har låst opp.

## Seks kapitler

1. **En liste med hull:** Vaktliste, avhørsnotat fra celle to og vedlikeholdslogg. Første avhør med Proxmiozz.
2. **Lys i snøværet:** NerdOmegas analyse og lab, LFPSAS sitt vitnenotat og vitneavhør.
3. **Den glemte brikken:** Inventarliste, skisse, leveringskvittering og strøm-/heisrapport fra reaktorkontrollrommet.
4. **NORDLYS-17:** Sjørøverskipets manifest, bryggerikjellerens fraktbok, casino-regnskap og Militærmuseets katalog.
5. **Julelys og gamle navn:** NerdOmegas usendte advarsel, kalibreringslappen bak veggklokken i kjelleren på HMS HQ og arkivkortet i BlockParty XMAS.
6. **Den siste gjesten:** Operatørprotokollen, CLASSIC-arkivkortet med read-only-tilgang, avbrutt melding og siste avhør med RockThatClock.

Ingen av sporene alene identifiserer morderen. Spillerne må vurdere hva hvert dokument faktisk viser – og hva det ikke beviser. Saken dreier seg også om en mulig identitetsoverføring; den endelige forklaringen skal spillerne selv sette sammen.

## De 20 hovedbevisene

| ID | Sted | Leveres til |
|---|---|---|
| `vaktliste` | Politistasjonens vaktkontor | Proxmiozz |
| `cell_report` | Fengselscelle to | Proxmiozz |
| `hms_logg` | HMS HQ, kontoret i fjerde etasje ved åstedet | NerdOmega og senere RockThatClock |
| `analyse` | NerdOmegas arbeidsbord | NerdOmega |
| `lab_samples` | NerdOmegas lab | NerdOmega |
| `vitne_notat` | Snøsti mellom LFPSAS og NerdOmega | LFPSAS |
| `inventar` | HMS HQ, lager/inventar | LFPSAS |
| `skisse` | Xaphams planleggingsbord | Xapham |
| `leveranse` | HMS HQ, varemottak | Xapham |
| `reactor_report` | Xaphams reaktorkontrollrom | Xapham |
| `sjopiratskip_manifest` | Sjørøverskipets lasterom | Proxmiozz |
| `brewery_ledger` | Proxmiozz bryggeri, kjeller | Proxmiozz |
| `casino_regnskap` | Casinoets regnskapsområde | NerdOmega |
| `museum_catalog` | Proxmiozz Militærmuseum | Proxmiozz |
| `pub_note` | NerdOmegas pub | NerdOmega |
| `clockwork_note` | Bak veggklokken i kjelleren på HMS HQ | NerdOmega |
| `xmas_symbol` | BlockParty XMAS-lobby | NerdOmega |
| `operator_ledger` | HMS HQ, teknisk rom | RockThatClock |
| `classic_token` | BlockParty CLASSIC eller reserve i lab | NerdOmega |
| `melding` | Politistasjonens arkiv | RockThatClock |

## Spillerkommandoer

- `/jul` – start eller gjenoppta.
- `/jul status` – fremdrift og neste steg.
- `/jul luke` – aktivt kapittel og oppgave.
- `/jul koordinater` – koordinater til neste tilgjengelige hovedbevis.
- `/jul bevis` – liste over funn.
- `/jul bevis <id>` – les et funnet dokument.
- `/jul sak` – samlet saksoversikt og deduksjoner.
- `/jul teori` – vis egen teori.
- `/jul teori <navn> <begrunnelse>` – lever teori når alle krav er oppfylt.
- `/jul tips` – få et kontekstuelt hint om neste steg.
- `/jul bp classic` – reis til den konfigurerte BlockParty CLASSIC-destinasjonen.
- `/jul bp xmas` – reis til den konfigurerte BlockParty XMAS-destinasjonen.
- `/jul back` – returner til stedet du sto på før siste arena-teleport.
- `/jul leave` – avslutt aktiv modus. Fremdriften beholdes.

## Scenografi og props

### Hva skjules?

- Easy NPC-props som HMS-kroppen og andre scenefigurer vises bare under `/jul`.
- Registrerte blokkprops vises bare for spillere i `/jul`.
- Bevismarkører er virtuelle kister og vises bare for spillere som har låst opp det aktuelle sporet.
- Permanent arkitektur – vegger, gulv, dører, trapper, skip, casino og øvrige bygg – forblir synlig.

### Blokkprops

Blokkprops må være gjennomtrengelige, uten kollisjon og uten block entity. Kommandoen avviser blokker som ellers kunne skapt usynlige hindringer.

Gode vanilla-eksempler:
- redstone dust
- torch, redstone torch, soul torch
- glow lichen
- vine
- short grass, fern, dead bush og små blomster

Ikke registrer chest, barrel, lectern, furnace, lantern, candle, bell-blokk, iron bars, glass, fences, stairs eller andre blokker med kollisjon/block entity. De kan brukes som permanent bygg, ikke skjult prop. En bell-item kan likevel brukes som utstyrsrekvisitt på en Easy NPC; det er bare den plasserte bell-blokken som ikke kan skjules.

Minecraft har ingen standard julekule-item. Bruk for eksempel red dye, green dye, gold nugget, bell eller glow berries som utstyr på en Easy NPC-prop. Spruce leaves/logs og snø kan brukes til permanent juletre og vintermiljø.

### Prop-kommandoer

Start selv `/jul` før du legger til eller fjerner props, ellers skjules de også for deg.
- `/jul admin prop add` – registrer blokken du ser på som skjult prop.
- `/jul admin prop remove` – fjern registreringen.
- `/jul admin prop list` – oversikt over registrerte props.
- `/jul admin npc bind-prop <targets>` – gjør valgte Easy NPC-er til stille props.
- `/jul admin npc bind <targets>` – bind samtale-NPC; en figur som heter HMS blir kropp-prop.

## Bevisplassering

Ingen permanente item frames eller kister brukes som bevis.

**Surface:** Se på en solid støtteblokk med luft rett over og kjør `/jul admin evidence place <id> surface`. En midlertidig kiste vises over støtten når spilleren har låst opp beviset.

**Buried:** Se på en egnet jord-/sand-/snøblokk og kjør `/jul admin evidence place <id> buried`. Spilleren bruker spade på akkurat den blokken. En virtuell kiste vises på stedet bare for spilleren; den delte verdensblokken brytes ikke, så andre spillere ser ikke et hull.

**Åpne og sikre:** Høyreklikk den virtuelle kisten for å åpne en privat kistevisning med saksdokumentet eller julebjellen. Funnet registreres først når spilleren tar gjenstanden ut. Lukkes visningen uten uttak, blir markøren værende og kan åpnes igjen. Innholdet ligger i en midlertidig container per spiller – aldri i en delt kiste eller block entity i verden.

## Administratoroppsett

Ta backup av verden først.

1. Installer kravene over og start serveren.
2. Bygg stedene: politistasjon, HMS HQ, NerdOmegas base/lab/pub, LFPSAS sitt hus, Xaphams base/reaktor, skip, casino, museum, bryggeri og begge BlockParty-lobbyene.
3. Opprett og bind de fem samtale-NPC-identitetene: Proxmiozz, NerdOmega, LFPSAS, Xapham og RockThatClock.
4. Plasser HMS-kroppen som Easy NPC i kontoret i fjerde etasje på HMS HQ, med sovende/liggende pose, og bind den som HMS. Legg gjerne paper eller written_book ved kroppen som ren scenografi; plasser den virtuelle hms_logg-kisten i nærheten. Kjelleren brukes til veggklokken, redstone-mekanismen og clockwork_note.
5. Opprett eventuelle andre Easy NPC-props og bind dem med `/jul admin npc bind-prop <targets>`.
6. Registrer gjennomtrengelige dekorblokker med `/jul admin prop add`.
7. Plasser alle 20 bevisene med surface eller buried.
8. Registrer alle dører, falluker og porter spillerne må bruke med `/jul admin door add`. I `/jul` er bare registrerte dører åpne for spillerinteraksjon. Registrer også dører NPC-rutene må passere.
9. Test jetpack-tilgang til bryggerikjelleren, heisen til reaktoren og /bp-flyten.
10. Kjør `/jul admin setup`. Kontrollen skal vise 20/20 hovedbevis og 5/5 samtale-NPC-er. Den minner også om dørlisten.
11. Test hele historien med en vanlig spillerkonto.

### BlockParty CLASSIC

Test `/bp` før arrangementet. Hvis spilleren blir tvunget inn i en kamp eller ikke kan ta kortet med ut, bruk reservekopien i NerdOmegas lab. Ha bare én aktiv `classic_token`-plassering om gangen.

### Admin- og testkommandoer

- `/jul admin bok handling` – regibok.
- `/jul admin bok oppsett` – oppsettmanual.
- `/jul admin setup` – kontroller bevis, NPC-bindinger, ruter, props og dører.
- `/jul admin guide` – kort oppsettsguide i chatten.
- `/jul admin evidence list` – bevisplasseringer.
- `/jul admin evidence place <id> surface|buried` – plasser bevis.
- `/jul admin evidence remove <id>` – fjern bevisplassering.
- `/jul admin prop add/remove/list` – administrer blokkprops.
- `/jul admin door add/remove/list` – tillat dører, falluker og porter i `/jul`.
- `/jul admin npc bind-nearest` – bind nærmeste godkjente samtale-NPC.
- `/jul admin npc bind <targets>` – bind valgte Easy NPC-er; navnet HMS gir kropp-prop.
- `/jul admin npc bind-prop <targets>` – bind Easy NPC-er som stille rekvisitter.
- `/jul admin reset <spiller>` – nullstill én spiller.
- `/jul admin fasit` – privat fasitstatus.
- `/jul admin fasit reveal` – publiser den globale fasiten når etterforskningen er ferdig.
- `/jul admin fasit set <morder> <forklaring>` – overstyr fasit og forklaring manuelt.
- `/jul admin bp set classic` – lagre CLASSIC-destinasjonen der du står.
- `/jul admin bp set xmas` – lagre XMAS-destinasjonen der du står.

## BlockParty-reiser

Administrator må stå på ønsket ankomstpunkt i samme dimensjon som spillerne bruker, og kjøre `/jul admin bp set classic` eller `/jul admin bp set xmas`. Spilleren må ha aktiv `/jul`-modus for å bruke reisekommandoene. `/jul back` returnerer spilleren til posisjonen som ble lagret før siste arena-reise. Destinasjonene må settes på nytt i hver verden.

## Testing

GitHub Actions bygger modden og pakker JAR-filen. Et grønt bygg bekrefter kompilering og pakking, ikke en faktisk spilltest. Test spesielt:
- props skjult uten /jul og synlig i /jul
- surface- og buried-markører per spiller
- alle seks avhørsvalg og tjue deduksjoner
- NPC-kopier og riktig kapitteltilgang
- jetpack, reaktorheis, BlockParty CLASSIC-reserve
- teori sperret til alle 20 bevis, 21 leveringer, 20 deduksjoner og 6 avhørsvalg er fullført
- NPC-svar kan leses på nytt fra samtalemenyen uten at samme spørsmål registreres flere ganger
- FTB Chunks-bypass brukes bare midlertidig for tillatte handlinger og gjenopprettes også etter avbrutte hendelser
- skjulte blokkprops synkroniseres på nytt etter chunk-reload, slik at de ikke blir stående synlige utenfor /jul
- Proxmiozz sitt rakettspor kan kontrolleres hos Xapham og skilles fra bevisene om dødsfallet

Fasiten kan åpnes når som helst etter at etterforskningen er ferdig. Det er ingen datolås.
