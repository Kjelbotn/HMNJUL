# Julemysteriet: Hvem drepte HMS?

Spillerbasert julekrim for Minecraft 1.21.1 / NeoForge og FTB: HMN.

Dette prosjektet er et interaktivt mysterium med NPC-avhør, bevis, alibier, motstridende forklaringer og en avsløring på julaften. Den tidligere skattejakten og kalender-/gavefunksjonene er droppet fullstendig.

## Den viktigste spillregelen

**Den endelige fasiten skal ikke være tilgjengelig før 24. desember (Europe/Oslo).**

Før denne datoen skal ingen spillerrettet NPC-dialog, status, kommando eller hint avsløre morderen eller den egentlige løsningen. Spillere kan samle spor og danne teorier, men den endelige forklaringen holdes tilbake til finalen.

Administratorens fasitverktøy skal også håndheve datogrensen. Det skal ikke finnes noen vanlig spillerkommando som omgår den.

## NPC-integrasjon

Mysteriet bruker Easy NPC Core til NPC-er, skins og dialoger. Bruk Easy NPC 7.22.2 eller nyere som er kompatibel med Minecraft 1.21.1 / NeoForge. Easy NPC Configuration UI trengs på klienten som skal opprette og redigere NPC-er.

### Oppsett

1. Ta full backup av verden og NPC-data.
2. Installer Easy NPC Core på serveren og klientene.
3. Installer Easy NPC Configuration UI på klienten som skal redigere NPC-er.
4. Opprett NPC-ene med Easy NPC, gi dem riktige skins og navn: Proximozz, NerdOmega, LFPSAS, Xapham og RockThatClock.
5. Plasser dem i FTB: HMN-byen.
6. Som administrator, velg NPC-er med en entity selector og kjør:
   `/jul admin npc bind @e[distance=..6,limit=1,sort=nearest]`

Kommandoen hopper over vanlige mobs og spillere. Den legger en egen tag på Easy NPC-ene og konfigurerer dem som del av mysteriet. Eksisterende dialoger blir ikke overskrevet.

### Dialoger

Easy NPC har et innebygd dialogsystem med dialogknapper, forgreninger, betingelser og handlinger. Spilleren snakker med NPC-en ved å interagere med den og velger blant forhåndsskrevne svaralternativer. Dialoger kan åpne nye dialoger og låse opp spørsmål basert på spillerens fremdrift.

Når en bundet NPC ikke har en dialog fra før, oppretter modden en enkel, klikkbar samtale med flere spørsmål og svar. Hvert svar åpnes som en egen Easy NPC-dialog, med en knapp for å gå tilbake til spørsmålene. NPC-dialoger som allerede er laget av administrator, blir ikke overskrevet. Dette er første dialogfundament – bevisavhengige svar, fullstendige avhørsforløp, bevisregister og persistent spillerprogresjon er fortsatt under utvikling. En enkel åpningsreplikk er ikke det samme som et ferdig avhørssystem. Ikke betrakt historien eller NPC-dialogene som ferdig før alle dialoggrener, betingelser og spillerindividuell progresjon er implementert og testet i spillet.

## Spillerkommandoer

- `/jul` – aktiver mysteriet for deg selv
- `/jul leave` – avslutt mysterimodusen
- `/jul status` – se status for etterforskningen
- `/jul hjelp` – vis kommandohjelp

## Admin-kommandoer

- `/jul admin npc bind <targets>` – koble valgte Easy NPC-er til mysteriet
- `/jul admin fasit` – kontroller om den endelige fasiten er tilgjengelig; avsløring er sperret før 24. desember i Europe/Oslo

## Bygg

Java 21 og Gradle 8.10.2. Kjør `gradle build --no-daemon`.

Prosjektet bruker NeoForge ModDev 2.0.148 og NeoForge 21.1.265. Easy NPC er en separat runtime-avhengighet og pakkes ikke inn i HMNs Julekalender-jar.
