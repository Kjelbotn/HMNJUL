package no.bangerfabrikken.hmnsjulekalender;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Public-facing evidence catalogue. It deliberately contains no final solution. */
public final class EvidenceCatalog {
    public record Evidence(String id, String title, String location, String description, String nextStep) {}

    private static final Map<String, Evidence> EVIDENCE = Map.ofEntries(
        Map.entry("hms_logg", new Evidence("hms_logg", "Vedlikeholdsloggen", "HMS HQ",
            "En vedlikeholdslogg fra HMS HQ. Flere notater er skrevet med samme håndskrift, men tidspunkt og rekkefølge stemmer ikke helt overens. Ett av notatene er signert HMS.",
            "Ta vedlikeholdsloggen med til NerdOmega, som står utenfor fjøset sitt. Spør ham om tidslinjen. Du kan også undersøke vaktlisten på politistasjonen og spørre Proxmiozz om den.")),
        Map.entry("vaktliste", new Evidence("vaktliste", "Vaktlisten", "Politistasjonen",
            "En kopi av vaktlisten. En endring er ført inn etter at den opprinnelige listen ble skrevet ut. Det er ikke oppgitt hvem som ba om endringen.",
            "Gå til politistasjonen og spør Proxmiozz hvem som hadde tilgang til å endre vaktlisten.")),
        Map.entry("vitne_notat", new Evidence("vitne_notat", "Det håndskrevne notatet", "LFPSAS og NerdOmegas base",
            "Et kort notat beskriver en samtale om HMS HQ. Notatet inneholder en detalj som ikke finnes i den første offentlige forklaringen.",
            "Oppsøk LFPSAS utenfor huset hennes. Vis henne notatet og spør hva hun selv husker, ikke hva hun har hørt fra andre.")),
        Map.entry("leveranse", new Evidence("leveranse", "Leveringskvitteringen", "Proxmiozz sin base",
            "En leveringskvittering viser at en umerket pakke ble levert i nærheten av HMS HQ. Mottakerfeltet er delvis uleselig.",
            "Gå til politistasjonen og spør Proxmiozz om leveransen og hvem som kunne ha mottatt pakken.")),
        Map.entry("skisse", new Evidence("skisse", "Skissen av HMS HQ", "Xapham sin base",
            "En detaljert skisse av HMS HQ. Ett rom er markert, men det finnes ingen forklaring på hvorfor.",
            "Oppsøk Xapham utenfor basen hans. Vis ham skissen og spør hvorfor akkurat dette rommet er markert.")),
        Map.entry("analyse", new Evidence("analyse", "Den uferdige analysen", "NerdOmega sin base",
            "Et ark med to konkurrerende tidslinjer. Begge kan forklare deler av hendelsesforløpet, men ingen av dem passer med alle opplysningene.",
            "Oppsøk NerdOmega utenfor fjøset sitt. Be ham forklare hvilke opplysninger i tidslinjene som ikke passer sammen.")),
        Map.entry("melding", new Evidence("melding", "Den avbrutte meldingen", "Politistasjonen",
            "En delvis bevart melding: «Ikke stol på det første klokkeslettet du får oppgitt. Sjekk hva klokken faktisk viser.» Avsenderen mangler.",
            "Finn også inventarlisten i HMS HQ. Når både meldingen og inventarlisten er registrert, låses siste kapittel opp. Gå da til 4. etasje i HMS HQ og oppsøk RockThatClock. Spør ham hvorfor klokkeslettene må kontrolleres.")),
        Map.entry("inventar", new Evidence("inventar", "Inventarlisten", "HMS HQ",
            "En inventarliste fra HMS HQ. En gjenstand er ført opp to ganger, mens en annen mangler i den siste kopien. Det er uklart om det skyldes en feil eller en bevisst endring.",
            "Vis inventarlisten til LFPSAS utenfor huset hennes og spør om hun kjenner til endringene. Du kan også ta den med til Xapham utenfor basen hans. Ikke anta at en manglende gjenstand betyr at noen har tatt den."))
    );

    private EvidenceCatalog() {}

    public static Optional<Evidence> get(String id) {
        return Optional.ofNullable(EVIDENCE.get(id));
    }

    public static List<Evidence> all() {
        return EVIDENCE.values().stream().sorted(java.util.Comparator.comparing(Evidence::id)).toList();
    }
}
