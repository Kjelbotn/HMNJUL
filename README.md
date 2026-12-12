# HMNs Julekalender

Koselig, frittstående julekalender-mod for Minecraft 1.21.1 / NeoForge.

Fra 12. til 24. desember får hver spiller personlige skattejakter. Uavhentede skatter blir liggende tilgjengelig, også etter dagskifte. Skattene er unike per spiller og plasseres innenfor 2 000 blokker fra konfigurert sentrum.

## Kommandoer
- `/jul` – åpne kalenderen
- `/jul hint` – få neste konkrete ledetråd
- `/jul status` – se skattene dine
- `/jul hjelp` – hjelp

## Admin (permission level 2)
- `/jul admin debug generate` – generer alle 13 testskatter samme dag
- `/jul admin debug locate` – koordinater for testskattene
- `/jul admin debug tp <dag>` – teleporter til testskatt
- `/jul admin debug status` – diagnostikk
- `/jul admin debug reset` – nullstill testdata

Debugdata skal være helt adskilt fra ekte spillerprogresjon og belønninger.

## Bygg
Java 21 og Gradle 8.10.2. Kjør `gradle build --no-daemon`.

Prosjektet bruker NeoForge ModDev 2.0.148 og NeoForge 21.1.265.
