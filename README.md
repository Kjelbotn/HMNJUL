# HMNs Julekalender – Hvem drepte HMS?

**Versjon 1.0.0** · Minecraft 1.21.1 · NeoForge 21.1.265 · Java 21

Et spillerbasert julekrim-mysterium for FTB: HMN. Spillerne undersøker et dødsfall gjennom fysiske dokumenter, Easy NPC-samtaler, avhør, deduksjoner og en sammenhengende kjede av steder. Hele historien kan spilles på én dag. Den endelige fasiten er låst til **24. desember 2026, Europe/Oslo**.

Modden avslører ikke morderen gjennom vanlige NPC-dialoger eller spillerbøker. Spillerne må selv vurdere hva hvert dokument faktisk beviser, og hva det ikke beviser.

## Krav

- Minecraft 1.21.1
- NeoForge 21.1.265 (NeoForge 21.1+)
- Java 21
- Easy NPC Core 7.22.2 på server og klient
- Easy NPC Config UI 7.22.2 anbefales for administrasjon av NPC-ene
- FTB Chunks er valgfritt

Byggfilen heter **hmns_julekalender-1.0.0.jar**.

## Slik fungerer etterforskningen

1. Spilleren skriver /jul og oppsøker Proxmiozz på politistasjonen.
2. NPC-en gir kontekst og ber om ett konkret dokument.
3. Spilleren finner dokumentet i verden. Det kommer som en lesbar, signert bok og lagres i spillerens personlige saksmappe.
4. Spilleren leser dokumentet, leverer det til riktig NPC gjennom samtalemenyen og får en reaksjon med neste steg.
5. Når to relevante dokumenter er funnet, får spilleren et klikkbart deduksjonsspørsmål i chatten. Feil svar gir et hint og nytt forsøk.
6. Etterforskningen fortsetter først når den aktuelle leveringen og deduksjonen er registrert.

Fremdriften er personlig per spiller. Én spiller kan ikke fullføre en annens bevis, samtaler eller deduksjoner. Bevisrammene kan stå permanent i verden; hver spiller får sitt eget funn i sin egen saksmappe.

**Spillerkommandoer for å holde flyten tydelig:**

- /jul – start eller gjenoppta etterforskningen.
- /jul status – status, kapittel, antall funn og neste steg.
- /jul luke – vis aktivt kapittel og neste konkrete oppgave.
- /jul koordinater – vis koordinatene til neste tilgjengelige hovedbevis.
- /jul bevis – åpne listen over funn og se hvem hvert dokument er lagt fram for.
- /jul bevis <id> – les et funnet dokument i chatten.
- /jul sak – les den samlede saksoversikten.
- /jul sak velg <deduksjon> <a|b|c> – alternativ kommando; vanligvis klikker spilleren på svaret i chatten.
- /jul teori – se egen teori.
- /jul teori <navn> <begrunnelse> – lever endelig teori når alle krav er oppfylt.
- /jul leave – avslutt aktiv modus. Personlig fremdrift beholdes.

## Seks kapitler – én sammenhengende historie

### 1. Den endrede vaktlisten
Start hos Proxmiozz på politistasjonen. Finn vaktlisten på stasjonen og legg den fram for ham. Først da låses vedlikeholdsloggen ved HMS HQ opp. Ta loggen med til NerdOmega.

### 2. Den fjerde etasjen
NerdOmega ber spilleren finne den uferdige analysen i låven/basen. Deretter leter spilleren etter LFPSAS sitt vitnenotat mellom huset hennes og NerdOmegas bygg. Dokumentene må sammenlignes før notatet legges fram for LFPSAS.

### 3. Adgang og servicegang
LFPSAS ber spilleren undersøke inventarlisten ved HMS HQ. Deretter finner spilleren skissen hos Xapham og leverer den til ham. Skissen og inventarlisten peker mot en mulig adgangsrute, men identifiserer ikke personen som brukte den.

### 4. Lasten som forsvant
Finn leveringskvitteringen ved varemottaket på HMS HQ og vis den til Xapham. Gå tilbake til Proxmiozz, som sender spilleren til sjørøverskipet. Manifestet leder videre til casinoets regnskap. Regnskapssiden skal legges fram for NerdOmega.

### 5. Klokken og den gamle operatøren
Finn kalibreringslappen bak veggklokken i fjerde etasje og ta den til NerdOmega. Deretter finner spilleren operatørprotokollen i det låste tekniske rommet og legger den fram for RockThatClock. Etter avhøret finner spilleren den avbrutte meldingen i politistasjonens arkiv og viser den til RockThatClock. Til slutt skal også vedlikeholdsloggen legges fram for ham.

### 6. Den siste kontrollkjeden
Når den opprinnelige saken er ferdig behandlet, åpnes åtte obligatoriske oppfølgingssteder. Disse er en del av hovedhistorien – ikke valgfrie ekstramål:

1. **Politistasjonen – fengselscellene:** Finn avhørsnotatet og legg det fram for Proxmiozz.
2. **NerdOmegas lab:** Finn sammenligningsarket og legg det fram for NerdOmega.
3. **Xaphams reaktorkontrollrom:** Ta heisen ned, finn strøm- og heisrapporten og legg den fram for Xapham.
4. **Proxmiozz Militærmuseum:** Finn katalogen over gamle operatørmerker og vis den til Proxmiozz.
5. **Proxmiozz bryggeri:** Bruk jetpack for å komme til kjelleren. Finn fraktboken og legg den fram for Proxmiozz.
6. **NerdOmegas pub:** Finn advarselsnotatet og legg det fram for NerdOmega.
7. **BlockParty XMAS-lobbyen:** Finn symbolkortet og ta det med til NerdOmega.
8. **BlockParty CLASSIC-lobbyen:** Finn operatørkortet og ta det med til NerdOmega. Hvis /bp tvinger spilleren inn i en kamp eller kortet ikke kan tas med ut, bruker arrangøren reservekopien i NerdOmegas lab.

Hvert av de åtte siste funnene har en egen obligatorisk deduksjon. Spilleren må løse den før neste sted låses opp, og deretter levere dokumentet til riktig NPC. Etter siste levering skal spilleren ha behandlet alle 20 hovedbevis, gjort 21 nødvendige NPC-leveringer og løst 20 deduksjoner. Først da kan en endelig teori leveres. Fasiten forblir låst til julaften.

## De 20 hovedbevisene

| ID | Hvor beviset finnes | Leveres til |
|---|---|---|
| vaktliste | Politistasjonen, vaktkontoret | Proxmiozz |
| hms_logg | HMS HQ | NerdOmega og senere RockThatClock |
| analyse | NerdOmegas arbeidsbord i låven/basen | NerdOmega |
| vitne_notat | Mellom LFPSAS sitt hus og NerdOmegas bygg | LFPSAS |
| inventar | Lager-/inventarområdet på HMS HQ | LFPSAS |
| skisse | Xaphams planleggingsbord | Xapham |
| leveranse | Varemottaket ved HMS HQ | Xapham |
| sjopiratskip_manifest | Lasterommet på sjørøverskipet | Proxmiozz |
| casino_regnskap | Casinoets interne regnskapsområde | NerdOmega |
| clockwork_note | Bak veggklokken i fjerde etasje | NerdOmega |
| operator_ledger | Låst teknisk rom ved fjerde etasje | RockThatClock |
| melding | Politistasjonens arkiv | RockThatClock |
| cell_report | Politistasjonens fengselsceller | Proxmiozz |
| lab_samples | NerdOmegas lab | NerdOmega |
| reactor_report | Xaphams kontrollrom ved reaktoren | Xapham |
| museum_catalog | Proxmiozz Militærmuseum | Proxmiozz |
| brewery_ledger | Kjelleren i Proxmiozz bryggeri | Proxmiozz |
| pub_note | NerdOmegas pub | NerdOmega |
| xmas_symbol | BlockParty XMAS-lobbyen | NerdOmega |
| classic_token | BlockParty CLASSIC-lobbyen eller reservekopi i labben | NerdOmega |

## De 20 deduksjonene

Når begge dokumentene i et par er funnet, vises et spørsmål med tre klikkbare svar i spillerens chat. Alle 20 må besvares riktig.

| # | Dokumenter som kobles | Hva spilleren skal forstå |
|---:|---|---|
| 1 | Vaktliste + vedlikeholdslogg | Planlagt adgang er ikke det samme som faktisk aktivitet. |
| 2 | Vedlikeholdslogg + vitnenotat | Tidskildene spriker; vitnet identifiserer ikke skikkelsen. |
| 3 | Inventarliste + skisse | En brikke kan ha vært ute av kontroll, og servicegangen er en mulig rute. |
| 4 | Skisse + leveringskvittering | Pakken kan ha blitt flyttet via servicegangen. |
| 5 | Leveringskvittering + skipsmanifest | Vekt og emballasjespor peker mot samme forsendelse. |
| 6 | Skipsmanifest + casino-regnskap | NORDLYS-17 er knyttet til en skjult betaling; R.K. er ikke et navn. |
| 7 | Vedlikeholdslogg + casino-regnskap | HMS undersøkte samme referanse; det gir en mulig motivlinje. |
| 8 | Vedlikeholdslogg + kalibreringslapp | Veggklokken kunne vise en annen tid enn serverloggen. |
| 9 | Casino-regnskap + kalibreringslapp | Pengesporet og klokkemekanismen deler et merke, men ingen sikker identitet. |
| 10 | Vedlikeholdslogg + operatørprotokoll | HMS-identiteten ble administrativt overført, og en gammel nøkkel besto. |
| 11 | Kalibreringslapp + operatørprotokoll | Det samme merket knytter tekniske spor sammen, men identifiserer ikke brukeren. |
| 12 | Vedlikeholdslogg + avbrutt melding | Noen advarte om tidsavvik; avsenderen er ukjent. |
| 13 | Avhørsnotat + inventarliste | En administrativt lukket sak beviser ikke fysisk retur av brikken. |
| 14 | Laboratorieark + vedlikeholdslogg | Flere detaljer støtter samme spor, men analysen identifiserer ingen person. |
| 15 | Strøm-/heisrapport + kalibreringslapp | Strømfallet gir kontekst, mens kretsen viser en mulig manuell metode. |
| 16 | Museumskatalog + casino-regnskap | R.K. er en kode som kan brukes av flere. |
| 17 | Fraktbok + skipsmanifest | Transporten kan ha vært planlagt på forhånd; betaleren er ukjent. |
| 18 | Pubnotat + analyse | NerdOmega advarte HMS, men det er ikke bekreftet at meldingen ble lest. |
| 19 | XMAS-symbolkort + kalibreringslapp | Tre-strek-symbolet var i bruk før overføringen. |
| 20 | CLASSIC-kort + operatørprotokoll | Serienummeret knytter kortet til en eldre nøkkel, ikke til en bestemt person. |

## NPC-er

De fem nødvendige samtaleidentitetene er:

- **Proxmiozz** – politistasjonen.
- **NerdOmega** – låven/basen.
- **LFPSAS** – utenfor huset hennes.
- **Xapham** – serverbasen.
- **RockThatClock** – fjerde etasje på HMS HQ.

NPC-er kan ha flere kopier med samme navn ved relevante steder. Alle kopiene bruker den samme personlige fremdriften for spilleren. For minst mulig unødvendig reising anbefales Proxmiozz-kopier på sjørøverskipet, militærmuseet og bryggeriet; NerdOmega-kopier ved casinoet, i labben og på puben; og en Xapham-kopi i reaktorkontrollrommet. La gjerne labben være returpunkt etter BlockParty-lobbyene. Kopier er valgfrie, men gjør leveringsløpet mer naturlig. NPC-ruter er valgfrie; en kopi som står langt fra hovedrutas startpunkt, skal brukes stasjonært. Ikke bind lik-propen som en samtale-NPC. En taus HMS-figur kan stå ved åstedet som dekorasjon.

## Administratoroppsett

Ta backup av verden før du plasserer bevis eller bygger om områder.

1. Opprett de fem Easy NPC-ene med nøyaktig navn som over.
2. Bind hver NPC ved å stå nær figuren og kjøre /jul admin npc bind-nearest.
3. Plasser alle 20 hovedbevisene med /jul admin evidence place <id> surface eller /jul admin evidence place <id> buried.
4. Kjør /jul admin setup. Kontrollen skal vise **20/20 hovedbevis** og **5/5 samtale-NPC-er**.
5. Test hele spillerløpet med en vanlig spillerkonto før arrangementet starter.

### Bevisplassering

**Surface:** Plasser en tom item frame, stå nær den og kjør /jul admin evidence place <id> surface. Spilleren høyreklikker rammen for å registrere dokumentet. Rammen forblir i verden, og hvert funn er spillerbasert.

**Buried:** Se direkte på en egnet jord-/sand-/snøblokk og kjør /jul admin evidence place <id> buried. Spilleren må grave opp nøyaktig denne blokken med spade. En personlig cache vises i hullet; den virkelige blokken gjenopprettes når spilleren går unna, avslutter modusen eller logger ut.

Bruk /jul admin evidence list for å se alle plasseringer. Bruk /jul admin setup for å finne manglende hovedbevis.

### Viktige praktiske forhold

- **Jetpack:** Sørg for at spillerne har tilgang til jetpack før bryggerikjelleren åpnes i historien.
- **Reaktor/heis:** Test at heisen faktisk fører til kontrollrommet og at spillerne kan komme seg trygt ut igjen.
- **BlockParty CLASSIC:** Test /bp-flyten på en vanlig spiller. Hvis spilleren blir låst i en kamp eller ikke kan ta med kortet ut, plasser classic_token som reservekopi i NerdOmegas lab og bruk labben som hentested.
- **NPC-kopier:** Kopier må ha samme nøyaktige NPC-navn og bindes med moddens bind-kommando.
- **NPC-ruter:** Pathfinding og dørregistrering er valgfrie. Historien fungerer uten dem. Ikke vis spillerne en følge-rute som ikke er satt opp.
- **Claims:** Test overflatebevis, nedgravde cacher og eventuelle NPC-ruter i den faktiske FTB Chunks-konfigurasjonen.

### Admin- og testkommandoer

- /jul admin bok handling – regibok.
- /jul admin bok oppsett – oppsettmanual.
- /jul admin setup – kontroller hovedbevis og NPC-bindinger.
- /jul admin evidence list – list alle bevisplasseringer.
- /jul admin evidence place <id> surface|buried – plasser bevis.
- /jul admin reset <spiller> – nullstill én spillers etterforskning.
- /jul admin fasit – se fasitstatus.
- /jul admin fasit reveal – åpne fasiten når datoen tillater det.
- /jul admin npc path ... – konfigurer valgfrie NPC-ruter.

## Valgfrie oppdrag

To ekstra dokumenter på sjørøverskipet og casinoet gir mer bakgrunn, men teller ikke i de 20 hovedbevisene. LFPSAS har også et separat julebjelleoppdrag med tre bjeller og en liten belønning. Ingen av disse er nødvendige for å fullføre drapssaken.

## Bygg fra kildekode

Kjør ./gradlew build. JAR-filen opprettes under build/libs/ med navnet hmns_julekalender-1.0.0.jar.

CI bygger prosjektet på GitHub Actions. Et grønt bygg bekrefter kompilering og pakking, men erstatter ikke en faktisk spilltest i den aktuelle Minecraft-verdenen.
