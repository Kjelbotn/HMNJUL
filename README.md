# HMNs Julekalender

Spillerbasert julekrim-mysterium for Minecraft 1.21.1 / NeoForge og FTB: HMN.

## NPC-integrasjon

Mysteriet bruker **Easy NPC Core** til NPC-er, spiller-skins og dialoger. Easy NPC 7.22.2 eller nyere for Minecraft 1.21.1 / NeoForge må være installert på serveren. Easy NPCs Configuration UI er nyttig for å redigere dialoger i spillet.

### Koble NPC-er til mysteriet

1. Opprett NPC-ene med Easy NPC, sett riktig spiller-skin og gi dem navnene Proximozz, NerdOmega, LFPSAS, Xapham og RockThatClock. Navnene brukes til å velge riktig startreplikk.
2. Plasser dem på de aktuelle stedene i byen.
3. Som administrator: velg NPC-ene med en entity selector og kjør:
   `/jul admin npc bind @e[distance=..6,limit=1,sort=nearest]`
4. Gjenta for hver av mysteriets NPC-er.

Kommandoen hopper over vanlige mobs og spillere. Den legger en egen persistent tag på Easy NPC-ene, aktiverer spillerbasert synlighet og oppretter en kort startdialog dersom NPC-en ikke allerede har en dialog. Eksisterende dialoger blir ikke overskrevet.

### Spilleropplevelse

- `/jul` aktiverer julemodus for spilleren som skrev kommandoen.
- Bare spillere med aktiv julemodus ser de registrerte mysteriets NPC-er.
- Usynlige mysteriets NPC-er kan heller ikke interageres med.
- Når spilleren snakker med en NPC, åpnes Easy NPC-dialogen.
- `/jul leave` avslutter modusen og skjuler NPC-ene igjen.
- Frakobling avslutter den midlertidige modusen. Ved neste innlogging starter vanlig gameplay som normalt.
- Mysteriets NPC-er er usårbare og verken skyver på spillere eller dytter andre entiteter. De andre Easy NPC-ene på serveren påvirkes ikke.

## Kommandoer

- `/jul` – aktiver mysteriet
- `/jul leave` – avslutt mysteriet
- `/jul hint` – få neste ledetråd
- `/jul status` – se kalenderstatus
- `/jul hjelp` – hjelp
- `/jul admin npc bind <targets>` – koble valgte Easy NPC-er til mysteriet

## Bygg

Java 21 og Gradle 8.10.2. Kjør `gradle build --no-daemon`.

Prosjektet bruker NeoForge ModDev 2.0.148 og NeoForge 21.1.265. Easy NPC er en ekstern runtime-avhengighet og pakkes ikke inn i HMNs Julekalender-jar.
