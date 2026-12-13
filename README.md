# Julemysteriet: Hvem drepte HMS?

Et spillerbasert, vinterlig julekrim-mysterium for Minecraft 1.21.1 / NeoForge og FTB: HMN.

Målet er å lage en liten, stemningsfull etterforskningsopplevelse i den eksisterende serververdenen. Administratoren trenger ikke bygge nye rom, hus, kister eller gåter. NPC-er plasseres i eksisterende bygninger, og alle spor legges inn ved å velge blokker som ankerpunkter. Synlige dokumenter og avdekkede cacher er virtuelle klientmarkører – de endrer ikke den faktiske verdenen.

Historien kombinerer snø, julelys, varme små øyeblikk og en sak som blir stadig mer urovekkende. Ingen enkeltperson eller enkeltbevis gir svaret. Spilleren må lete etter dokumenter, legge dem fram for NPC-er og sammenligne sporene før en begrunnet teori kan leveres.

## Krav

- Minecraft 1.21.1
- NeoForge 21.1.265
- Java 21
- Easy NPC Core 7.22.2
- Easy NPC Config UI 7.22.2

Installer HMNs Julekalender, Easy NPC Core og Easy NPC Config UI på både server og klient. Ta backup av verden og NPC-data før oppdatering. Easy NPC er en separat runtime-avhengighet og pakkes ikke inn i Julemysteriet-JAR-filen.

## Grunnregler

- Hver spiller har sin egen etterforskningsmappe og personlige progresjon.
- Bevis, avhør, cache-søk, deduksjoner og teorier lagres i verdensdata.
- Spilleren starter mysteriet med `/jul`. Innholdet er personlig og vises bare for spillere med aktiv mysterimodus.
- Administratoren velger selv nøyaktig plassering for alle åtte bevis.
- Hvert bevis kan være enten en synlig bokmarkør (`surface`) eller en skjult cache (`buried`).
- Ingen ekte blokk, kiste, lectern, tønne eller dekorasjon blir plassert, erstattet eller fjernet av bevismekanikken.
- To spillere kan være på ulike kapitler samtidig, og en skjult cache avdekkes separat for hver spiller.
- Mysteriets virtuelle markører vises bare i riktig dimensjon og innenfor 48 blokker.
- NPC-ene som er bundet til mysteriet, er skjult for spillere som ikke har aktivert `/jul`, og låses opp individuelt etter spillerens progresjon.
- Den hemmelige løsningen er sperret til 24. desember 2026, Europe/Oslo.

## Ingen bygging nødvendig

Du trenger ikke lage nye rom, bygge en etterforskningsstasjon eller plassere ekte beviskister. Du bruker eksisterende steder i verden:

- Politistasjonen for Proxmiozz og noen av papirsporene.
- HMS HQ for vedlikeholdslogg, inventar og varemottak.
- NerdOmegas eksisterende låve/base.
- LFPSAS sitt eksisterende hus.
- Xaphams eksisterende base.
- Fjerde etasje i HMS HQ for RockThatClock.

Administrator plasserer hver bevisreferanse ved å se på en eksisterende blokk og kjøre en kommando. Hvis beviset skal være nedgravd, velger administrator et passende område med jord, sand, grus eller snø. Spilleren leter deretter aktivt etter cachen med spade.

## Easy NPC-oppsett

Opprett fem Easy NPC-figurer med disse nøyaktige navnene:

1. `Proxmiozz` – inne på politistasjonen.
2. `NerdOmega` – utenfor låven/baseområdet sitt.
3. `LFPSAS` – utenfor huset sitt.
4. `Xapham` – utenfor basen sin.
5. `RockThatClock` – i fjerde etasje i HMS HQ.

Skin og utseende velges av administrator. NPC-ene kan stå i eksisterende rom eller uteområder; det er ikke nødvendig å bygge noe rundt dem.

La Dialog-seksjonen i Easy NPC-editoren være helt tom før NPC-en bindes. Julemysteriet lager sin egen samtalestruktur. Eksisterende manuelt lagde dialoger overskrives ikke automatisk.

Bind NPC-ene én og én mens du står tett på riktig figur. Pass på at ingen annen entitet er nærmere enn NPC-en:

```mcfunction
/jul admin npc bind @e[type=!player,distance=..3,limit=1,sort=nearest]
```

Kommandoen skal bekrefte at én Easy NPC ble koblet til Julemysteriet. Gjenta for alle fem. Det finnes ingen unbind-kommando i denne versjonen, så kontroller målvalget før du kjører den.

## Plassering av bevis – administratoren bestemmer

Alle åtte bevis må få en plassering. Du velger selv hvilken blokk hvert bevis skal knyttes til. Det finnes ingen tilfeldig koordinatgenerator.

### Se alle bevisplasseringene

```mcfunction
/jul admin evidence list
```

Listen viser om hvert bevis mangler eller er registrert, hvilken modus det bruker, koordinater og dimensjon. Dermed kan du kontrollere nøyaktig hvor du har lagt dem.

### Synlig bokmarkør

1. Gå til ønsket sted.
2. Se på en solid blokk.
3. Sørg for at blokken rett over er luft.
4. Kjør:

```mcfunction
/jul admin evidence place vaktliste surface
```

En virtuell lectern med bok vises én blokk over ankerblokken for spillere som har låst opp beviset. Spilleren høyreklikker boken for å samle det.

Du kan også utelate modus; standard er `surface`:

```mcfunction
/jul admin evidence place vaktliste
```

### Nedgravd cache

1. Finn et naturlig område med jord, gressblokk, sand, grus eller snø.
2. Se på en slik blokk – den blir sentrum for søkeområdet.
3. Sørg for at blokken rett over er luft.
4. Kjør:

```mcfunction
/jul admin evidence place hms_logg buried
```

Spilleren får ikke se en markør med en gang. Når beviset er låst opp, må spilleren:

- Holde en spade. Hvis spilleren ikke har noen spade i inventaret når `/jul` startes, får vedkommende en navngitt etterforskerspade automatisk.
- Høyreklikke på oversiden av tre forskjellige jord-, sand-, grus- eller snøblokker.
- Søke innenfor et område på omtrent 7×7 blokker rundt ankeret.
- Når tre ulike blokker er undersøkt, avdekkes en virtuell tretønne én blokk over ankeret.
- Høyreklikk tønnen for å hente beviset.

Samme blokk teller bare én gang per spiller. `/jul status` viser hvor mange av de tre søkeblokkene som er undersøkt. Søket lagres, så det kan fortsettes etter logout eller serverrestart. Å flytte eller fjerne plasseringen nullstiller delvis cache-søk for den aktuelle cachen.

**Viktig:** Søket bruker høyreklikk med spade som en undersøkelseshandling. Modden avbryter vanlig spadebruk på akkurat disse søkeblokkene, slik at bakken ikke blir gjort om til stier eller ødelagt. Den faktiske verdenen forblir urørt.

To nedgravde søkeområder kan ikke overlappe. Dette hindrer at samme spadetak teller for to forskjellige bevis. Velg derfor minst sju blokker mellom cache-sentre i X eller Z.

### Flytte eller fjerne et bevis

Se på en ny ankerblokk og kjør samme plassering med ønsket modus. For å fjerne plasseringen:

```mcfunction
/jul admin evidence remove hms_logg
```

Dette fjerner bare bevismarkøren/cache-plasseringen. Et bevis som en spiller allerede har samlet, forblir i spillerens etterforskningsmappe. Bruk spiller-reset hvis du vil teste det funnet på nytt.

## NPC-dialog, banter og koordinathint

NPC-samtalene har flere personlige spørsmål og små kommentarer om de andre karakterene. Proxmiozz er tørr, nøyaktig og litt oppgitt over NerdOmegas teorier. NerdOmega er mer spontan og skråsikker, og de to har en vennskapelig, småfrekk tone når spilleren spør om dem.

Noen dialogvalg kan også sende et konkret søkepunkt direkte i spillerens chat. Koordinatene hentes fra administratorens eksisterende bevisplassering – det finnes ikke et separat eller tilfeldig koordinatsystem.

- Koordinatvalget vises først når det aktuelle beviset er tilgjengelig for spilleren og administratoren har plassert det.
- Synlige spor sender koordinatene til den virtuelle bokmarkøren.
- Nedgravde cacher sender koordinatene til søkesenteret, sammen med instruksjoner om spadesøket.
- Hintet er personlig. Andre spillere får ikke koordinatene automatisk.
- Når beviset er samlet inn, forsvinner det tilhørende koordinatvalget fra samtalen.

Dette lar spilleren be en NPC om hjelp uten at alle spor avsløres med én gang, og gjør at administratoren fortsatt bestemmer nøyaktig hvor alle bevisene skal ligge.

## De åtte bevisene

| ID | Bevis | Foreslått område | Hvem skal få se det? |
|---|---|---|---|
| `vaktliste` | Vaktlisten | Politistasjonen | Proxmiozz |
| `hms_logg` | Vedlikeholdsloggen | HMS HQ | NerdOmega og RockThatClock |
| `analyse` | Den uferdige analysen | NerdOmegas låve/base | NerdOmega |
| `vitne_notat` | Det håndskrevne vitnenotatet | Mellom LFPSAS og NerdOmegas bygg | LFPSAS |
| `inventar` | Inventarlisten | HMS HQ | LFPSAS |
| `skisse` | Skissen av HMS HQ | Xaphams base | Xapham |
| `leveranse` | Leveringskvitteringen | Varemottaket ved HMS HQ | Xapham |
| `melding` | Den avbrutte meldingen | Politistasjonen | RockThatClock |

Forslagene over er narrative steder, ikke tvungne koordinater. Du kan plassere for eksempel `vaktliste` som en synlig bok og `hms_logg` som en nedgravd cache, eller gjøre motsatt. Spilleren får en generell områdebeskrivelse og instruksjoner for søkemåten, men ikke administratorens eksakte koordinater.

## Den aktive etterforskningen

Spilleren gjør mer enn å hente dokumenter:

1. **Finn sporene.** Noen kan ligge synlig som bøker. Andre kan være gjemt under bakken og krever aktiv leting med spade.
2. **Les og vurder bevisene.** `/jul bevis <id>` viser hva dokumentet sier, hva det faktisk støtter, hva det ikke beviser og hvilke andre kilder som bør kontrolleres.
3. **Legg fram dokumenter.** Riktige NPC-er reagerer på konkrete bevis. Overleveringer registreres separat for hver spiller.
4. **Sammenlign dokumenter.** Spilleren må selv oppdage fem viktige koblinger før historien kan gå videre.
5. **Lever en begrunnet teori.** Først når alle åtte bevis er funnet, riktige overleveringer er gjort og de fem deduksjonene er registrert, kan spilleren levere en endelig anklage.

### De fem påkrevde deduksjonene

Disse dokumentparene må sammenlignes. Spilleren må ha funnet begge dokumentene før kombinasjonen kan registreres.

| Første bevis | Andre bevis | Hva spilleren oppdager |
|---|---|---|
| `vaktliste` | `hms_logg` | Planlagt vakt stemmer ikke med registrert aktivitet. |
| `hms_logg` | `vitne_notat` | Systemtid og vitneobservasjon er to ulike tidskilder. |
| `inventar` | `skisse` | Adgangsbrikke og servicegang kan utgjøre en mulig adgangsvei. |
| `skisse` | `leveranse` | En pakke kan ha blitt flyttet via den markerte ruten. |
| `hms_logg` | `melding` | Advarselen i meldingen gjør tidsstempelet usikkert. |

Bruk:

```mcfunction
/jul koble vaktliste hms_logg
/jul koble hms_logg vitne_notat
/jul koble inventar skisse
/jul koble skisse leveranse
/jul koble hms_logg melding
```

Dette er ikke en kommando for å hoppe over historien. Begge bevisene må være funnet av spilleren, og bare de fem definerte koblingene registreres som deduksjoner. Feil kombinasjoner gir ingen fremdrift.

`/jul sak` viser etterforskningsbrettet og hvilke sammenhenger spilleren allerede har oppdaget. Hvis begge dokumentene i en kombinasjon er funnet, men koblingen mangler, viser saksoversikten hvilken kombinasjon spilleren kan undersøke.

## Historien og kapittelflyten

### Kapittel 1 – Politistasjonen

Proxmiozz introduserer dødsfallet og ber spilleren starte med vaktlisten. Finn den og legg den fram. Vedlikeholdsloggen blir deretter tilgjengelig på HMS HQ. Sammenlign vaktlisten med loggen før du går videre.

### Kapittel 2 – NerdOmega

Legg fram vedlikeholdsloggen for NerdOmega. Finn den uferdige analysen og presenter den. Let deretter etter vitnenotatet. Sammenlign notatet med loggen før LFPSAS åpnes.

### Kapittel 3 – LFPSAS

Legg fram vitnenotatet. Finn inventarlisten og presenter den. Når spilleren også har skissen, må inventarlisten sammenlignes med plantegningen før Xapham åpnes.

### Kapittel 4 – Xapham

Legg fram skissen og finn leveringskvitteringen. Sammenlign kvitteringen med skissen før leveransen presenteres. Deretter blir den avbrutte meldingen tilgjengelig.

### Kapittel 5 – RockThatClock

Finn meldingen, sammenlign den med vedlikeholdsloggen, og oppsøk RockThatClock i fjerde etasje. Legg fram både meldingen og loggen. Les `/jul sak`, vurder de tre sporene og lever din begrunnede teori.

NPC-er er personlige og låses opp per spiller. Det er derfor mulig at to spillere står ved samme NPC, men bare én av dem kan se eller snakke med vedkommende.

## Spillerkommandoer

- `/jul` – start eller gjenoppta mysteriet for denne spilløkten.
- `/jul leave` – avslutt mysterimodusen; etterforskningsmappen beholdes.
- `/jul status` – vis kapittel, funn, overleveringer, deduksjoner og neste konkrete oppgave.
- `/jul bevis` – åpne etterforskningsmappen.
- `/jul bevis <id>` – les et funnet dokument.
- `/jul sak` – se etterforskningsbrettet og de tre hovedsporene.
- `/jul koble <bevis1> <bevis2>` – sammenlign to funn.
- `/jul teori` – se egen teori og begrunnelse.
- `/jul teori <navn> <begrunnelse>` – lever eller endre endelig anklage når etterforskningen er komplett.
- `/jul hjelp` – vis kommandohjelp.

## Admin-kommandoer

Alle admin-kommandoer krever permission level 2.

- `/jul admin npc bind <targets>` – koble valgte Easy NPC-figurer til mysteriet.
- `/jul admin evidence list` – vis alle bevis, modus og koordinater.
- `/jul admin evidence place <id> surface` – sett synlig bokmarkør ved blokken du ser på.
- `/jul admin evidence place <id> buried` – sett skjult cache ved blokken du ser på.
- `/jul admin evidence remove <id>` – fjern en plassering.
- `/jul admin reset <spiller>` – nullstill én pålogget spillers progresjon, cache-søk og deduksjoner. Plasseringer og andres progresjon beholdes.
- `/jul admin fasit set <morder> <forklaring>` – konfigurer den hemmelige løsningen.
- `/jul admin fasit` – åpne fasiten på eller etter 24. desember 2026. Dette kan bare gjøres én gang.

### Test på nytt

For å spille fra begynnelsen med en pålogget testspiller:

```mcfunction
/jul admin reset @s
/jul
```

Reset fjerner funn, avhør, overleveringer, cache-søkeprogress, deduksjoner og teori for den spilleren. Den sletter ikke bevisplasseringer i verden, andre spilleres mapper eller den globale fasiten.

## Fasiten

Fasiten skal ikke avsløres før 24. desember 2026 i tidssonen Europe/Oslo. Ingen NPC-dialog, bevistekst, spillerkommando eller statusmelding skal gi spilleren riktig svar før avsløringen. Løsningen og forklaringen lagres i serverens verdensdata.

Når fasiten åpnes, får spillere som har fullført etterforskningen og levert en begrunnet teori et personlig etterforskermerke. Riktig teori gir en egen mesteretterforsker-variant. Belønningen gis én gang.

## Bygg

Java 21, Gradle 8.10.2 og NeoForge 21.1.265.

```bash
gradle build --no-daemon
```
