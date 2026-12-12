# Julemysteriet: Hvem drepte HMS?

Et spillerbasert julekrim-mysterium for Minecraft 1.21.1 / NeoForge og FTB: HMN.

Skattejakt, skattekister, tilfeldige koordinater, kalenderdager og gaver er droppet. Dette prosjektet handler om en etterforskning med fysiske spor, vitneforklaringer, dokumentasjon og en avsløring på julaften.

## Grunnreglene

- Hver spiller har sin egen etterforskningsmappe.
- Bevis og avhør lagres i verdenens SavedData og overlever logout, død og omstart.
- Spillere kan bare samle bevis når de har aktivert mysteriet med `/jul`.
- Bevis samles ved å høyreklikke blokken administratoren har registrert som bevissted.
- NPC-dialoger har vanlige spørsmål og egne oppfølgingsspørsmål som først blir tilgjengelige når spilleren har funnet riktig bevis.
- Spillere må sammenligne opplysninger. Et bevis er ikke automatisk en skylddom.
- Den endelige fasiten er sperret til 24. desember 2026 i tidssonen Europe/Oslo. Ingen spillerkommando eller NPC-dialog skal bekrefte løsningen før dette.

## Slik fungerer etterforskningen

### 1. Start

Spilleren skriver `/jul` og går til HMS HQ for å starte. Modusen gjør mysteriets Easy NPC-er synlige og interaktive for spilleren. `/jul leave` slår av mysterimodusen, men sletter ikke etterforskningsmappen.

### 2. Finn fysiske bevis

Bevis er knyttet til bestemte blokker i verden. Når en spiller med aktiv mysterimodus høyreklikker riktig blokk, registreres beviset automatisk i spillerens mappe. Det kan bare samles én gang per spiller.

### 3. Les bevismappen

- `/jul bevis` viser alle bevis spilleren har funnet.
- `/jul bevis <id>` viser hele teksten, funnstedet og et forslag til neste etterforskningssteg.
- `/jul status` viser hvor mange bevis og avhørstemaer spilleren har registrert.
- `/jul teori <navn>` lagrer spillerens egen anklage. Ingen får vite om teorien er riktig før administrator åpner fasiten på julaften.

Spillerne trenger ikke bære fysiske papirer eller gjenstander i inventaret. Etterforskningsmappen er den autoritative loggen.

### 4. Bruk bevisene i avhør

NPC-ene har vanlige samtaletemaer. Når et relevant bevis er funnet, dukker et ekstra spørsmål opp i dialogen, for eksempel «Jeg fant vaktlisten». Valget registreres som et avhørstema i spillerens mappe. NPC-en gir en oppfølgende forklaring. Spilleren må selv vurdere om forklaringen støttes av andre spor.

Dette er første fungerende dialog- og bevisramme. Det finnes foreløpig ikke en fullstendig automatisk deduksjonsmotor, et fritt kombinasjonsbrett eller en poengbasert skyldberegning. Spilleren bruker mappen, samtalene og egne vurderinger til å sette sammen tidslinjen.

## Beviskatalog og planlagte plasseringer

| ID | Bevis | Foreslått sted | Oppfølging |
|---|---|---|---|
| `hms_logg` | Vedlikeholdsloggen | HMS HQ | NerdOmega / HMS |
| `vaktliste` | Vaktlisten | Politistasjonen | Proximozz |
| `vitne_notat` | Håndskrevet notat | LFPSAS og NerdOmegas base | LFPSAS |
| `leveranse` | Leveringskvittering | Proximozz sin base | Proximozz / Xapham |
| `skisse` | Skisse av HMS HQ | Xapham sin base | Xapham |
| `analyse` | Uferdig analyse | NerdOmega sin base | NerdOmega |
| `melding` | Avbrutt melding | Politistasjonen | HMS / Proximozz |
| `inventar` | Inventarliste | HMS HQ | LFPSAS |

Dette er foreløpige sporbeskrivelser som bygger opp en etterforskning. De inneholder ikke den endelige løsningen.

## Easy NPC-oppsett

Easy NPC Core er nødvendig på server og klient. Easy NPC Configuration UI trengs på klienten som oppretter/redigerer NPC-er.

Bruk en versjon som er kompatibel med Minecraft 1.21.1 / NeoForge. Ta full backup av verden og NPC-data før installasjon eller oppgradering.

Opprett NPC-er med disse navnene:
- Proximozz
- NerdOmega
- LFPSAS
- Xapham
- RockThatClock

Bind NPC-ene én og én ved å se på dem og kjøre:
`/jul admin npc bind @e[type=!player,distance=..6,limit=1,sort=nearest]`

NPC-er som allerede har dialog, blir ikke overskrevet. Hvis en NPC mangler dialog, oppretter modden en grunnsamtale med klikkbare spørsmål, svar og tilbakeknapp. Oppfølgingsspørsmål er betinget av bevis spilleren har samlet.

## Admin: plassering av bevis

Stå i nærheten av en blokk, se direkte på den og kjør:
`/jul admin evidence place <id>`

Eksempel:
`/jul admin evidence place hms_logg`

Andre admin-kommandoer:
- `/jul admin evidence list` – viser alle bevis og om de er plassert.
- `/jul admin evidence remove <id>` – fjerner den aktive plasseringen for et bevis.
- `/jul admin fasit set <morder> <forklaring>` – lagrer den hemmelige løsningen i serverens verdensdata.
- `/jul admin fasit` – åpner og kringkaster den konfigurerte løsningen 24. desember 2026 eller senere. Den kan bare avsløres én gang.

Plasseringen lagres med dimensjon og blokkposisjon. Flere bevis kan ligge på ulike blokker, og samme bevis kan bare registreres én gang per spiller. Når en plassering fjernes, slettes ikke beviset fra spillernes mapper.

## Spillerkommandoer

- `/jul` – aktiver mysteriet
- `/jul leave` – avslutt mysterimodusen uten å slette fremdrift
- `/jul status` – vis fremdrift
- `/jul bevis` – åpne etterforskningsmappen
- `/jul bevis <id>` – les et bevis
- `/jul teori` – se egen innleverte teori
- `/jul teori <navn>` – lever eller endre anklagen din uten å få svar før finalen
- `/jul hjelp` – vis kommandohjelp

## Viktig om fasiten

Fasiten er låst til 24. desember 2026, Europe/Oslo. Før datoen skal ingen spillervendt dialog, bevistekst, status eller kommando avsløre morderen eller den egentlige forklaringen. Fasiten og forklaringen lagres i serverens verdensdata, ikke som tekst i spillerrettet dialog eller i klientens mod-kode. Administrator må konfigurere den med `/jul admin fasit set <morder> <forklaring>` før julaften. Dette lagrer både navnet og forklaringen i serverens verdensdata, ikke i klientens mod-kode. På selve dagen åpner `/jul admin fasit` avsløringen én gang. Spillerteorier blir da sammenlignet med fasiten.

## Bygg

Java 21, Gradle 8.10.2, NeoForge 21.1.265. Kjør `gradle build --no-daemon`.

Easy NPC er en separat runtime-avhengighet og pakkes ikke inn i HMNs Julekalender-jar.
