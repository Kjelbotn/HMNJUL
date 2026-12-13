# Julemysteriet: Hvem drepte HMS?

Et spillerbasert julekrim-mysterium for Minecraft 1.21.1 / NeoForge og FTB: HMN.

Skattejakt, skattekister, tilfeldige koordinater, kalenderdager og gaver er droppet. Dette prosjektet handler om en etterforskning med fysiske spor, vitneforklaringer, dokumentasjon og en avsløring på julaften.

## Grunnreglene

- Hver spiller har sin egen etterforskningsmappe og personlige progresjon.
- Bevis, avhør og teorier lagres i verdenens SavedData og overlever logout, død og omstart.
- Spillere kan bare se og samle mysteriets innhold når de har aktivert mysteriet med `/jul`.
- Mysteriets bevismarkører er virtuelle klient-overlay. De sendes bare til den aktuelle spilleren, og ingen ekte verdensblokk blir plassert, erstattet eller fjernet.
- Virtuelle bevis vises bare innen 48 blokker av spilleren, i riktig dimensjon, og bare hvis spilleren ikke allerede har funnet beviset.
- Når et bevis er samlet, fjernes markøren umiddelbart fra spillerens visning.
- `/jul leave` fjerner spillerens aktive markører, men beholder etterforskningsmappen.
- Ved logout avsluttes den midlertidige sesjonen. Pålogging starter ikke automatisk mysteriet igjen.
- NPC-er som er bundet til mysteriet, bruker Easy NPC sin spillerbaserte synlighetsbetingelse og skal være skjult for spillere uten aktiv mysterimodus.
- Fasiten er sperret til 24. desember 2026 i tidssonen Europe/Oslo. Ingen spillerkommando eller NPC-dialog skal bekrefte løsningen før dette.

## Hvordan de virtuelle bevisene fungerer

Administrator ser på en solid blokk og bruker `/jul admin evidence place <id>`. Den valgte blokken er ankeret; en virtuell lectern med bok vises én blokk over ankeret for aktive spillere som kommer innenfor 48 blokker.

Markøren sendes som en blokkoppdateringspakke til den enkelte klienten. Serverens faktiske blokktilstand endres ikke. Når spilleren høyreklikker markøren, kansellerer modden vanlig blokkinteraksjon, registrerer beviset i spillerens mappe og sender den faktiske blokktilstanden tilbake til klienten. Det betyr at ingen kiste, maskin, dekorasjon eller spillerbygning blir overskrevet.

Markørene synkroniseres periodisk mens historien er aktiv, slik at de kan vises igjen etter at en chunk er sendt på nytt. Når spilleren går ut av rekkevidde, finner beviset, avslutter historien eller logger ut, blir markøren fjernet fra den aktive visningen. Hvis en administrator flytter eller fjerner en plassering, oppdateres aktive spillere.

Dette er en visuell og interaktiv klient-overlay, ikke en ekte lectern eller fysisk bok i verden.

## Slik fungerer bevis og overlevering

Et bevis blir først registrert når spilleren høyreklikker den virtuelle bokmarkøren. Deretter kan spilleren åpne en samtale med riktig NPC. Når et bevis er funnet, vises en egen dialogknapp, for eksempel **«Legg fram: Vedlikeholdsloggen»**. Knappen finnes ikke før beviset er funnet.

Når spilleren legger fram beviset:
- NPC-en gir sin egen, skrevne reaksjon på akkurat dette dokumentet, etterfulgt av en tydelig «Neste steg»-beskjed.
- Modden lagrer at denne spilleren har vist akkurat dette beviset til akkurat denne NPC-en.
- Neste konkrete oppgave vises også i chatten, selv når overleveringen ikke åpner et nytt kapittel.
- Beviset blir liggende i spillerens etterforskningsmappe.
- Et nytt dialogvalg vises for å ta opp igjen beviset senere.
- `/jul status` viser alltid det samme neste steget hvis spilleren trenger påminnelse.

Det er altså ikke nok å samle alle dokumentene. Spilleren må også oppsøke de rette personene og legge fram de relevante bevisene. To spillere kan derfor få ulik dialog og ulik progresjon.

## Etterforskningsløpet

1. **Proxmiozz – politistasjonen:** Snakk med ham og velg hva du skal gjøre først. Finn vaktlisten på politistasjonen og legg den fram for ham. Finn deretter vedlikeholdsloggen på HMS HQ.
2. **NerdOmega – utenfor fjøset:** Legg fram vedlikeholdsloggen. Finn den uferdige analysen og legg også den fram. Finn det håndskrevne vitnenotatet. NerdOmega sammenligner dokumentene, men kan ikke avgjøre tidslinjen alene.
3. **LFPSAS – utenfor huset:** Legg fram vitnenotatet og inventarlisten. Hun forklarer hva hun selv så, og hva inventarlisten ikke kan bevise. Finn skissen av HMS HQ.
4. **Xapham – utenfor basen:** Legg fram skissen og leveringskvitteringen. Han må forklare markeringen på kartet og hvorfor han hjalp til med pakken. Finn den avbrutte meldingen.
5. **RockThatClock – 4. etasje i HMS HQ:** Legg fram meldingen og vedlikeholdsloggen. Han kan forklare bakgrunnen for klokkeslettene, men spilleren må kontrollere dette mot vitneforklaringene og de andre dokumentene.

Spilleren kan bruke `/jul status` for å få ett konkret neste steg. `/jul bevis` viser funnene og hvem de allerede er lagt fram for. `/jul bevis <id>` viser hele dokumentet, hvem det bør vises til og neste anbefalte handling.

## Slik fungerer etterforskningen

### 1. Start

Spilleren skriver `/jul`. Etterforskningen aktiveres personlig, og mysteriets virtuelle spor blir synlige når spilleren nærmer seg dem. Snakk med Proxmiozz for å få introduksjonen.

### 2. Finn fysiske bevis

Bevis er knyttet til bestemte ankerblokker i verden. Når en spiller med aktiv mysterimodus høyreklikker den virtuelle bok-lecternen, registreres beviset automatisk i spillerens mappe. Det kan bare samles én gang per spiller.

### 3. Les bevismappen

- `/jul bevis` viser alle bevis spilleren har funnet.
- `/jul bevis <id>` viser hele teksten, funnstedet og et forslag til neste etterforskningssteg.
- `/jul status` viser hvor mange bevis og avhørstemaer spilleren har registrert.
- `/jul sak` viser spillerens etterforskningsbilde: hva sporene om tilgang, tid og bevegelse faktisk viser, og hva som fortsatt er usikkert.
- `/jul teori <navn> <begrunnelse>` låser inn den endelige anklagen først når alle åtte bevis er funnet og lagt fram for riktige NPC-er. Begrunnelsen lagres privat i spillerens etterforskningsmappe. Ingen får vite om teorien er riktig før finalen.

Spillerne trenger ikke bære fysiske papirer eller gjenstander i inventaret. Etterforskningsmappen er den autoritative loggen.

### 4. Bruk bevisene i avhør

NPC-ene har vanlige samtaletemaer. Når et relevant bevis er funnet, dukker et ekstra spørsmål opp i dialogen. Valget registreres som et avhørstema i spillerens mappe. NPC-en gir en oppfølgende forklaring. Spilleren må selv vurdere om forklaringen støttes av andre spor.

Dette er første dialog- og bevisramme. Det finnes foreløpig ikke en fullstendig automatisk deduksjonsmotor, et fritt kombinasjonsbrett eller en poengbasert skyldberegning.

## Kapittelstyrt NPC-progresjon

NPC-ene låses opp individuelt per spiller. En spiller kan derfor være kommet lenger enn en annen. En bundet historie-NPC er skjult for spilleren frem til både mysteriet er aktivt og kapittelkravet er oppfylt.

1. **Proxmiozz** er tilgjengelig fra starten. Spilleren må snakke med ham, finne vaktlisten, legge den fram for ham og finne vedlikeholdsloggen.
2. **NerdOmega** åpnes etter Proxmiozz-oppgaven. Spilleren må legge fram vedlikeholdsloggen og den uferdige analysen, og finne vitnenotatet.
3. **LFPSAS** åpnes etter NerdOmega-oppgaven. Spilleren må legge fram vitnenotatet og inventarlisten, og finne skissen.
4. **Xapham** åpnes etter LFPSAS-oppgaven. Spilleren må legge fram skissen og leveringskvitteringen, og finne den avbrutte meldingen.
5. **RockThatClock** åpnes når Xapham-oppgaven er gjennomført. Spilleren legger fram meldingen og vedlikeholdsloggen i 4. etasje i HMS HQ, sammenligner forklaringene og leverer sin egen teori.

Kapittelkravene lagres ikke som en egen global teller; de beregnes fra spillerens vedvarende bevis og avhør. Dette gjør at progresjonen overlever logout og serverrestart, og at man ikke kan hoppe frem ved å gå fysisk til en senere NPC. Ved opplåsing får spilleren en melding om hvem som nå er tilgjengelig.

NPC-er som har en eksisterende Easy NPC-dialog blir fremdeles ikke overskrevet. For at kapittellås og mysteriedialog skal virke, må de bundne mysterium-NPC-ene ha tom dialog når de bindes, slik at modden kan opprette sin egen samtale.

## Spillerens rute gjennom mysteriet

Spilleren skal få tydelige beskjeder i chatten når et nytt kapittel åpnes. Den tiltenkte ruten er:

1. **Politistasjonen – Proxmiozz:** Start her. Velg «Hva skal jeg gjøre?». Han sender spilleren til HMS HQ for å lete etter vedlikeholdsloggen.
2. **HMS HQ – første bevis:** Finn `hms_logg`. Gå deretter tilbake til Proxmiozz dersom du vil undersøke vaktlisten eller leveringskvitteringen.
3. **Utenfor fjøset – NerdOmega:** Når kapittel 2 åpnes, oppsøk NerdOmega utenfor fjøset hans. Spør om vedlikeholdsloggen og ta med `hms_logg`. Finn også `vitne_notat`.
4. **Utenfor huset – LFPSAS:** Når kapittel 3 åpnes, oppsøk LFPSAS utenfor huset hennes. Spør hva hun har observert, og vis henne `vitne_notat`. Finn `skisse`.
5. **Utenfor basen – Xapham:** Når kapittel 4 åpnes, oppsøk Xapham utenfor basen hans. Konfronter ham med `skisse`. Finn `melding` og `inventar`.
6. **HMS HQ, 4. etasje – RockThatClock:** Når kapittel 5 åpnes, gå til 4. etasje i HMS HQ og oppsøk RockThatClock. Legg fram den avbrutte meldingen og vedlikeholdsloggen. Sammenlign forklaringen hans med vitnenotatet og de andre registreringene. Når alle bevisene er behandlet, viser `/jul sak` den samlede etterforskningen, og spilleren kan levere en begrunnet anklage.

Spilleren kan når som helst bruke `/jul status` for å se kapittel og `/jul bevis` for å åpne etterforskningsmappen. Når et bevis er funnet, kan hele teksten, begrensningene og relevante kryssjekker leses med `/jul bevis <id>`. Bruk `/jul sak` for å se hvordan de tre sporene henger sammen.

## Beviskatalog og planlagte plasseringer

| ID | Bevis | Foreslått sted | Oppfølging |
|---|---|---|---|
| `hms_logg` | Vedlikeholdsloggen | HMS HQ | NerdOmega og RockThatClock |
| `vaktliste` | Vaktlisten | Politistasjonen | Proxmiozz |
| `vitne_notat` | Håndskrevet vitnenotat | Mellom LFPSAS og NerdOmegas bygg | LFPSAS |
| `leveranse` | Leveringskvittering | Varemottaket ved HMS HQ | Xapham |
| `skisse` | Skisse av HMS HQ | Xaphams base | Xapham |
| `analyse` | Uferdig analyse | NerdOmegas fjøs/base | NerdOmega |
| `melding` | Avbrutt melding | Politistasjonen | RockThatClock |
| `inventar` | Inventarliste | HMS HQ | LFPSAS |

Dette er de åtte sporene i etterforskningen. De er plassert manuelt av administrator med /jul admin evidence place <id>. De inneholder motstridende opplysninger som må sammenlignes, men ingen av dem avslører alene den endelige løsningen.

## Easy NPC-oppsett

Easy NPC Core er nødvendig på server og klient. Easy NPC Configuration UI trengs på klienten som oppretter/redigerer NPC-er.

Bruk en versjon som er kompatibel med Minecraft 1.21.1 / NeoForge. Ta full backup av verden og NPC-data før installasjon eller oppgradering.

Opprett NPC-er med disse navnene:
- Proxmiozz
- NerdOmega
- LFPSAS
- Xapham
- RockThatClock

Bind NPC-ene én og én ved å se på dem og kjøre:
`/jul admin npc bind @e[type=!player,distance=..6,limit=1,sort=nearest]`

NPC-er som allerede har dialog, blir ikke overskrevet. Hvis en NPC mangler dialog, oppretter modden en grunnsamtale med klikkbare spørsmål, svar og tilbakeknapp. Oppfølgingsspørsmål er betinget av bevis spilleren har samlet.

## Admin: plassering av bevis

1. Stå ved ønsket sted.
2. Se på en solid blokk som skal være ankeret.
3. Kontroller at blokken rett over ankeret er luft.
4. Kjør `/jul admin evidence place <id>`.

Eksempel:
`/jul admin evidence place hms_logg`

Den virtuelle bok-lecternen vises én blokk over ankeret, kun for aktive spillere innenfor 48 blokker. Den faktiske verdenen blir ikke endret.

Andre admin-kommandoer:
- `/jul admin evidence list` – viser alle bevis og om de er registrert.
- `/jul admin evidence remove <id>` – fjerner plasseringen og rydder opp virtuelle markører hos aktive spillere.
- `/jul admin fasit set <morder> <forklaring>` – lagrer den hemmelige løsningen i serverens verdensdata.
- `/jul admin fasit` – åpner og kringkaster den konfigurerte løsningen 24. desember 2026 eller senere. Den kan bare avsløres én gang.

Plasseringen lagres med dimensjon og ankerposisjon. Flere bevis kan ligge på ulike blokker, og samme bevis kan bare registreres én gang per spiller. Når en plassering fjernes, slettes ikke allerede innsamlede bevis fra spillernes mapper.

## Spillerkommandoer

- `/jul` – aktiver mysteriet
- `/jul leave` – avslutt mysterimodusen og fjern dine virtuelle spor
- `/jul status` – vis fremdrift
- `/jul bevis` – åpne etterforskningsmappen
- `/jul bevis <id>` – les et funnet bevis
- `/jul teori` – se egen innleverte teori
- `/jul teori <navn>` – lever eller endre anklagen din uten å få svar før finalen
- `/jul hjelp` – vis kommandohjelp

## Viktig om fasiten

Fasiten er låst til 24. desember 2026, Europe/Oslo. Før datoen skal ingen spillervendt dialog, bevistekst, status eller kommando avsløre morderen eller den egentlige forklaringen. Fasiten og forklaringen lagres i serverens verdensdata, ikke som tekst i spillerrettet dialog eller i klientens mod-kode. Administrator må konfigurere den med `/jul admin fasit set <morder> <forklaring>` før julaften. På selve dagen åpner `/jul admin fasit` avsløringen én gang. Spillere som har fullført hele etterforskningen og levert en begrunnet teori, får et personlig etterforskermerke når fasiten åpnes. Riktig teori gir en egen mesteretterforsker-variant. Belønningen gis én gang og kan også hentes når spilleren logger inn etter avsløringen.

## Bygg

Java 21, Gradle 8.10.2, NeoForge 21.1.265. Kjør `gradle build --no-daemon`.

Easy NPC er en separat runtime-avhengighet og pakkes ikke inn i HMNs Julekalender-jar.
