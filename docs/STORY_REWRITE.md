# Ny historie: Hvem drepte HMS?

## Kanon
RockThatClock drepte HMS. RockThatClock var selv HMS; han tok livet av HMS-identiteten/personen som kunne avsløre maktmisbruket, iscenesatte åstedet og skjulte forbindelsen for å beholde rettigheter og kontroll. Dette er et faktisk drap i historien, ikke bare en profiloverføring. I finalen skal han si rett ut: «Jeg drepte HMS.»

## Premiss og tone
HMS var korrupt. Han brukte administratorrettigheter som privat politi: ugyldige inspeksjoner, teleportering inn i spilleres baser, gjennomgang av kister og inventar, trusler om å stenge tilganger og selektiv håndheving av regler. En varslet gjennomgang av gamle inspeksjonslogger truet med å avsløre ham. RockThatClock valgte å drepe HMS og skjule hvem han var.

NerdOmega hadde rett i hovedsaken, men ikke i alle teoriene sine. Proxmiozz visste om maktmisbruket og lot det skje; han er selv korrupt. Han sendte raketter mot HMS HQ og forsøkte å skjule det. Xapham flyttet en pakke uten å vite hva den inneholdt. LFPSAS, som er kvinne, observerte lys, en skikkelse og en metallport, men kan ikke identifisere noen.

## Karakterbuer
- **HMS:** autoritær, manipulerende, overbevist om at maktmisbruk var nødvendig orden.
- **RockThatClock:** rolig og beregnende; forsvarer HMS fordi han forsvarer seg selv. I finalen tilstår han drapet uten anger.
- **NerdOmega:** paranoid, konspiratorisk, grov i språket, men skarp og med reelle bevis. Spilleren må skille fakta fra teorier. Han innrømmer å ha hentet logger ulovlig.
- **Proxmiozz:** selvhøytidelig, litt dum og glad i store ord; misbruker politimakten, dekker over rakettangrepet og lot HMS fortsette.
- **LFPSAS:** varm, forsiktig og observant. HMS gjorde også små, ydmykende «inspeksjoner» hos henne. Hun forteller bare det hun faktisk så.
- **Xapham:** teknisk, nøktern og samvittighetsfull. Han ble brukt som uvitende mellomledd og må velge å fortelle sannheten.

## Historie i sju akter
1. **Et dødsfall med hull:** Proxmiozz presenterer saken, men en endret vaktliste og en lukket klage viser at politiets versjon ikke er pålitelig.
2. **Mannen ingen trodde:** NerdOmega viser en konkret ugyldig inspeksjon. En uavhengig logg bekrefter at den fant sted. Han skiller mellom det han kan bevise og det han mistenker.
3. **Politiet var ikke uskyldig:** Proxmiozz innrømmer at han lot HMS fortsette og manipulerte rapporter. Rakettangrepet var ikke en legitim operasjon.
4. **Vitnet i snøen:** LFPSAS beskriver lys, skikkelse, metallport og usikkert klokkeslett. Hun gir retning og tidsrom, aldri et ansikt.
5. **Forsendelsen:** Xaphams skisse, kvittering, manifest og delbetalinger viser en planlagt skjult transport. Xapham var uvitende; Proxmiozz kjente til deler av den.
6. **Den gamle identiteten:** Nøkkel 04-17, R.K.-merket, profiloverføringen og klokkekretsen peker mot RockThatClock. Han forsøker å så tvil og skyve mistanken mot NerdOmega.
7. **Tilståelsen:** Spillerne legger fram tidslinjen. RockThatClock innrømmer at han drepte HMS for å hindre at inspeksjonene ble avslørt og for å beholde kontrollen. Han mener fortsatt at HMS hadde rett i måten serveren ble styrt på.

Siste linje: **«HMS er død. Men makten han bygde, døde ikke med ham.»**

## Foreslått kjernebevis (maks 12)
1. NerdOmegas inspeksjonsklage – konkret overtramp.
2. Original serverlogg – bekrefter inspeksjonen og viser endringer i rapporten.
3. Proxmiozz sin lukkede politisak – viser at klagen ble lagt bort.
4. LFPSAS sitt vitnenotat – lys, lyd og retning, ingen identifikasjon.
5. Xaphams endrede plantegning – servicegangsruten ble lagt til senere.
6. Forsendelseskvittering og manifest – samme pakke via vekt, tau og rute.
7. Casinoets delbetalinger – transporten ble skjult fra ordinær protokoll.
8. Proxmiozz sin rakettrapport/fjernede rester – viser hans korrupsjon og tilstedeværelse.
9. Klokkekretsens kalibreringsnotat – forklarer hvordan tidslinjen kunne manipuleres.
10. Operatørprotokoll 04-17 – knytter HMS-profilen til R.K. og overføringen før kontrollen.
11. NerdOmegas backup med endringshistorikk – viser hva som ble fjernet, men også hans ulovlige innhenting.
12. RockThatClocks siste motsetning/melding – lukker identitets- og motivkjeden; tilståelsen kommer i scenen.

Gamle ID-er kan gjenbrukes, men ubrukte gamle funn må gjøres valgfrie eller fjernes fra setup-kravene.

## Bevisjournal
- Funn registreres automatisk per spiller.
- `/jul bevis` grupperer bevis etter tema: maktmisbruk, politi, vitner, transport og identitet.
- `/jul bevis <id>` viser hva dokumentet beviser, hva det ikke beviser og mulige koblinger.
- NPC-leveringer registreres i journalen og gir karakterspesifikke reaksjoner.
- Spilleren kobler bevis i en «Sammenhenger»-del. Systemet gir tilbakemelding på støttet, mulig eller spekulativ forbindelse.
- Feil teori sletter ingenting og låser ikke spilleren ute.
- Viktig informasjon skal kunne leses på nytt; den skal ikke bare finnes i forbigående chat.

## Sekvensiell chat
Dialogscener skal vises som separate chatmeldinger i fast rekkefølge, spiller-spesifikt, med **4 500 ms** mellom meldingene. Bruk serverens tick-planlegging, aldri Thread.sleep eller blokkering av servertråden. Bare én scene per spiller kan kjøre om gangen. Avbryt trygt ved logout, dimensjonsbytte, for stor avstand eller /jul leave. Ingen kø skal overleve en avbrutt scene. Spilleren må kunne lese siste scene på nytt fra journal/kommando.

Eksempel NerdOmega:
1. «Lukk døra. Helt igjen. Jeg vil ikke at den jævla korridoren skal høre dette.»
2. «HMS kalte det inspeksjoner. Jeg kaller det at en fyr med OP gikk gjennom livet mitt som om han eide det.»
3. «Han teleporterte meg inn, åpnet kistene mine og krevde at jeg forklarte ting som ikke var regelbrudd.»
4. «Og da jeg klagde? Proxmiozz lukket saken. To korrupte idioter som passet på hverandre.»
5. «Jeg har bevis. Jeg har også teorier. Ikke bland de to, for faen.»

## Akseptanse
Maks 12 obligatoriske hovedbevis; alle leder til en konkret handling. LFPSAS omtales konsekvent som kvinne. RockThatClock tilstår eksplisitt drapet. Chat bruker fast rekkefølge og 4,5 sekunders pause, kan avbrytes og gjenopptas trygt. Journalen viser funn, leveringer og uløste koblinger. Alt kan fullføres samme dag.
