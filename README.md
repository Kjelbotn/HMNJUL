# HMNs Julekalender – Hvem drepte HMS?

**Versjon 1.0.03** · Minecraft 1.21.1 · NeoForge 21.1.265 · Java 21

### 1.0.03
- Physical mystery props can now use ordinary full-collision block states, including walls and standard bookshelves. Their original state is stored, removed from the shared world and shown only to players in `/jul`.
- Collected evidence books are recreated from the personal case file whenever a player re-enters `/jul`, so clue documents survive leaving and reopening the investigation.

### 1.0.02
- Collected written evidence books can now be opened and read while `/jul` is active.
- NPC interview questions unlock only after the player has discovered the relevant evidence; late-story details such as the package, NORDLYS-17 connection and rocket attack remain hidden until their story beats.

Et julekrim-mysterium for FTB: HMN. Spillerne undersøker det tilsynelatende drapet på HMS gjennom én sammenhengende etterforskning med ti hovedbevis, ti dokumentleveringer og fem beviskoblinger. Hele historien kan spilles samme dag; det finnes ingen kalender- eller datolås.

Den gamle clue-katalogen, de gamle samleoppdragene og de tidligere avhørsgrenene er fjernet. Det finnes bare én aktiv historie.

Full administratorhåndbok: [docs/ADMIN_HANDBOOK.md](docs/ADMIN_HANDBOOK.md).  
Kanonisk historie og bevisstruktur: [docs/STORY_REWRITE.md](docs/STORY_REWRITE.md).

## Premiss

HMS misbrukte administratorrettighetene sine og brukte inspeksjoner og uklare regler til å holde spillerne under kontroll. Klager ble begravd. RockThatClock forsvarer fortsatt HMS sine metoder fordi han forsvarer sin egen rolle i systemet.

Spillerne må finne ut hva som skjedde på HMS HQ, følge en forseglet pakke merket NORDLYS-17, undersøke skjult betaling og rekonstruere tidslinjen. LFPSAS så ikke morderens ansikt. Xapham flyttet pakken uten å vite hva den inneholdt. Proxmiozz er korrupt, men rakettangrepet hans er ikke i seg selv bevis på drapet. NerdOmega har rett om maktmisbruket, men ikke alle teoriene sine.

RockThatClock tilstår først i finalescenen – tydelig og ordrett: **«Jeg drepte HMS.»**

## De ti obligatoriske dokumentene

| ID | Sted | Leveres til |
|---|---|---|
| `hms_logg` | HMS HQ, kontoret i fjerde etasje | NerdOmega |
| `cell_report` | Politistasjonen, celle to | Proxmiozz |
| `vitne_notat` | Snøstien ved LFPSAS sitt hus | LFPSAS |
| `skisse` | Xaphams planleggingsbord | Xapham |
| `leveranse` | HMS HQ, varemottaket | Xapham |
| `sjopiratskip_manifest` | Sjørøverskipets lasterom | Proxmiozz |
| `casino_regnskap` | Casinoets regnskapsområde | NerdOmega |
| `clockwork_note` | Bak veggklokken i HMS HQ-kjelleren | NerdOmega |
| `operator_ledger` | Teknisk rom ved fjerde etasje på HMS HQ | RockThatClock |
| `melding` | Politistasjonens arkivskap | RockThatClock |

Hvert dokument sier hva det faktisk viser, hva det ikke beviser, hva det kan kryssjekkes mot og hvem spilleren bør oppsøke. Dokumentene er personlige og kan leses på nytt.

## De fem nødvendige koblingene

1. `hms_logg` ↔ `vitne_notat`: tidsrom og observasjon, ikke identitet.
2. `leveranse` ↔ `sjopiratskip_manifest`: samme pakke gjennom vekt og emballasje.
3. `sjopiratskip_manifest` ↔ `casino_regnskap`: skjult transport og betaling; R.K. er ikke et sikkert navn.
4. `hms_logg` ↔ `clockwork_note`: hvordan veggklokken kunne stoppes mens serverloggen fortsatte.
5. `clockwork_note` ↔ `operator_ledger`: gammel nøkkel, profiloverføring og forbindelsen til RockThatClock.

`cell_report` dokumenterer klagen og Proxmiozz sin tildekking separat; den krever ingen egen deduksjonsquiz.

## Dialog og scener

Alle karakterreplikker vises som separate chatmeldinger. NPC-spørsmål, reaksjoner på dokumentleveringer og finalen bruker samme serverstyrte sceneplanlegger med 4,5 sekunder mellom meldingene. Ingen `Thread.sleep` eller blokkering av servertråden brukes.

- Én aktiv chat-scene per spiller.
- Avbrytes ved logout, `/jul leave`, dimensjonsbytte eller for stor avstand.
- Avbrutte scener kan startes på nytt.
- Spørsmål kan stilles på nytt, og de siste 160 NPC-meldingene lagres per spiller og kan leses med `/jul samtaler [side]` (40 meldinger per side).
- Finaleknappen hos RockThatClock vises først når alle ti bevis, ti leveringer og fem koblinger er registrert.

## Krav

- Minecraft 1.21.1
- NeoForge 21.1.265
- Java 21
- Easy NPC Core 7.22.2 på server og klient
- Easy NPC Config UI 7.22.2 anbefales
- FTB Chunks er valgfritt

Byggfil: `hmns_julekalender-1.0.03.jar`.

## Objective HUD

Når `/jul` er aktiv, vises én kort, personlig **OBJECTIVE**-linje over hotbaren. Den oppdateres når spilleren finner bevis, leverer dokumenter eller løser en kobling. Lange forklaringer ligger i `/jul luke`, og nøyaktige søkepunkter i `/jul koordinater`. HUD-en pauses mens en tidsstyrt NPC-scene spiller.

## Spillerkommandoer

- `/jul` – start eller gjenoppta etterforskningen.
- `/jul status` – fremdrift og neste steg.
- `/jul luke` – aktivt kapittel og konkret oppgave.
- `/jul koordinater` – søkepunkt for neste tilgjengelige bevis.
- `/jul bevis` – liste over funn.
- `/jul bevis <id>` – les et funnet dokument.
- `/jul sak` – tidslinje og de fem beviskoblingene.
- `/jul samtaler [side]` – les NPC-meldingene på nytt, 40 per side.
- `/jul sak velg <kobling> <a|b|c>` – registrer en beviskobling.
- `/jul teori` – vis egen teori.
- `/jul teori <navn> <begrunnelse>` – lever en begrunnet teori når saken er komplett.
- `/jul tips` – kontekstuelt hint.
- `/jul leave` – avslutt aktiv modus; fremdriften beholdes.

## Administratoroppsett

Ta backup av verden først. Opprett de fem samtale-NPC-ene: Proxmiozz, NerdOmega, LFPSAS, Xapham og RockThatClock. Opprett sceneskikkelsen HMS separat i kontoret i fjerde etasje.

Plasser nøyaktig de ti bevisene i tabellen over med:

- `/jul admin evidence place <id> surface`
- `/jul admin evidence place <id> buried`

Bind NPC-er med `/jul admin npc bind-nearest`. Registrer dører spillerne må åpne med `/jul admin door add`. Kjør `/jul admin setup`; kontrollen skal vise 10/10 bevis og 5/5 samtale-NPC-er.

Blokkprops kan være vanlige fysiske blokker som vegger, bokhyller, glass, trapper og dekorblokker. De må ikke ha block entity eller være væskeblokker. Bygg mens `/jul` er av, start mysteriet og se på blokken før du kjører `/jul admin prop add`. Den virkelige blokken fjernes fra den delte verdenen og vises som en personlig blokk-overlay bare for spillere med aktiv `/jul`. Props er scenografi uten server-side kollisjon, redstone eller block entity; ikke bruk dem som gulv eller nødvendige mekanismer.

Se [administratorhåndboken](docs/ADMIN_HANDBOOK.md) for nøyaktig romfordeling, alle kommandoer, NPC-ruter og testrekkefølge.

## Oppgradering fra den gamle historien

Første oppstart med denne versjonen utfører en engangsmigrering av eldre SavedData:

- Gamle bevisplasseringer, NPC-følgeruter, spillerprogresjon og tidligere fasit nullstilles. De fem historiske NPC-ene får nye dialogtrær når de lastes/bindes.
- Gamle clue-ID-er og sesongoppdrag fjernes fra den aktive katalogen.
- Gamle bevisrammer ryddes bort når verden synkroniseres.
- Inventarbackup for gjenoppretting beholdes.
- Registrerte dører og blokkprops beholdes.
- Permanente bygg og vanlige verdensblokker slettes ikke automatisk; gammel scenografi må fjernes manuelt dersom den ikke skal brukes videre.

Etter migreringen må administratoren plassere de ti nye bevisene på nytt og eventuelt konfigurere NPC-ruter igjen.

## Testing

GitHub Actions kontrollerer kompilering, enhetstester, ressursseparasjon og NeoForge GameTests. Et grønt bygg bekrefter ikke en full spillerøkt. Før arrangementet må en testkonto gjennomføre hele historien fra ny progresjon, inkludert bevisplasseringer, NPC-leveringer, de fem koblingene, avbrutte chat-scener og finaletilståelsen.


### Version 1.0.04 — prop wand and expanded conversations

- Administrators can select prop cuboids with a wooden hoe and register eligible blocks with `/jul admin prop add` (maximum 8,192 blocks per selection).
- NPC interviews and evidence debriefs have been expanded into longer, character-led chat scenes, retaining the 4.5-second pacing and the existing spoiler gates.
