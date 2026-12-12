package no.bangerfabrikken.hmnsjulekalender;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Public-facing evidence catalogue. Clues are deliberately ambiguous before the finale:
 * each one adds a verifiable fact, but none identifies the culprit on its own.
 */
public final class EvidenceCatalog {
    public record Evidence(
        String id, String title, String location, String recipients,
        String description, String nextStep) {}

    private static final Map<String, Evidence> EVIDENCE = Map.ofEntries(
        Map.entry("hms_logg", new Evidence(
            "hms_logg", "Vedlikeholdsloggen", "HMS HQ", "NerdOmega og RockThatClock",
            "En vedlikeholdslogg fra HMS HQ. En oppføring plasserer HMS i bygget etter at vaktlisten sier at området skulle være tomt. To notater bruker nesten identisk formulering, men ble skrevet med forskjellig blekk. Nederst står signaturen HMS. Loggen viser hva som ble registrert – ikke nødvendigvis når det faktisk skjedde.",
            "Legg loggen fram for NerdOmega utenfor fjøset. Når du har kommet langt nok, bør også RockThatClock i 4. etasje få se den.")),
        Map.entry("vaktliste", new Evidence(
            "vaktliste", "Vaktlisten", "Politistasjonen", "Proxmiozz",
            "Dette er en kopi av vaktlisten fra den aktuelle kvelden. En adgangsperiode er endret etter at listen ble skrevet ut. Endringen mangler initialer, og kopien viser ikke hvem som ba om den. Det dokumenterer at oversikten ble endret – ikke hvem som endret den.",
            "Legg vaktlisten fram for Proxmiozz på politistasjonen. Be ham kontrollere originalen mot kopien.")),
        Map.entry("vitne_notat", new Evidence(
            "vitne_notat", "Det håndskrevne vitnenotatet", "Området ved LFPSAS og NerdOmegas bygg", "LFPSAS",
            "Et håndskrevet notat beskriver lys i fjerde etasje etter at HMS HQ skulle ha vært tomt. Forfatteren noterte også at klokken i gangen ikke var til å stole på etter et strømblink. Det står ikke noe navn på personen som ble sett ved trappen.",
            "Oppsøk LFPSAS utenfor huset hennes. Hun kan forklare hva hun faktisk observerte – og hvorfor hun lot være å identifisere personen.")),
        Map.entry("leveranse", new Evidence(
            "leveranse", "Leveringskvitteringen", "Varemottaket ved HMS HQ", "Xapham",
            "Kvitteringen gjelder en umerket pakke levert ved HMS HQ. Mottakerfeltet er smurt utover. Vekten er ført inn, men beskrivelsen av innholdet mangler. En signatur ser ut til å være avbrutt før den ble fullført.",
            "Oppsøk Xapham utenfor basen hans. Han har tidligere nevnt at han hjalp til med å flytte en pakke. Be ham forklare hva han faktisk gjorde.")),
        Map.entry("skisse", new Evidence(
            "skisse", "Skissen av HMS HQ", "Xaphams base", "Xapham",
            "En skisse av HMS HQ viser rom, korridorer og adkomst. En rød rute er tegnet over den opprinnelige blyantskissen. Linjene har ulik tykkelse, som om markeringen ble lagt til senere. Det er ikke forklart hvem som la den til.",
            "Vis skissen til Xapham utenfor basen hans. Spør hvem som la til den røde ruten, og sammenlign svaret med leveringskvitteringen.")),
        Map.entry("analyse", new Evidence(
            "analyse", "Den uferdige analysen", "NerdOmegas fjøs/base", "NerdOmega",
            "Et ark med to konkurrerende tidslinjer. Den første bygger på vedlikeholdsloggen, den andre på vitneobservasjonene. NerdOmega har ringet rundt klokkeslettene, men skrevet «ikke uavhengig bekreftet» i margen. Ingen av tidslinjene er konkludert.",
            "Legg analysen fram for NerdOmega utenfor fjøset. Be ham forklare hva som må bekreftes av en uavhengig kilde.")),
        Map.entry("melding", new Evidence(
            "melding", "Den avbrutte meldingen", "Politistasjonen", "RockThatClock",
            "En delvis bevart melding lyder: «Ikke stol på det første klokkeslettet du får oppgitt. Sjekk hva klokken faktisk viser.» Avsenderen mangler, og meldingen stopper midt i en setning. Den forklarer ikke hvorfor klokkeslettene avviker.",
            "Gå til 4. etasje i HMS HQ og vis meldingen til RockThatClock. Spør hva han vet om klokkesystemet, men krev også at forklaringen kan kontrolleres mot andre spor.")),
        Map.entry("inventar", new Evidence(
            "inventar", "Inventarlisten", "HMS HQ", "LFPSAS",
            "Inventarlisten har en adgangsbrikke ført tilbake uten signatur. I en senere kopi er en annen brikke ført opp to ganger. Det kan skyldes en gammel utskrift, men det betyr at listen ikke alene kan bevise hvem som hadde tilgang.",
            "Oppsøk LFPSAS utenfor huset hennes. Spør hva hun husker om inventarendringene, og sammenlign svaret med vaktlisten."))
    );

    private EvidenceCatalog() {}

    public static Optional<Evidence> get(String id) {
        return Optional.ofNullable(EVIDENCE.get(id));
    }

    public static List<Evidence> all() {
        return EVIDENCE.values().stream()
            .sorted(java.util.Comparator.comparing(Evidence::id)).toList();
    }
}
