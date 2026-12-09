package hr.knjiznica.service;

import hr.knjiznica.exception.ClanNePostojiException;
import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PrekoracenLimitPosudbiException;
import hr.knjiznica.exception.PublikacijaNedostupnaException;
import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.Publikacija;
import hr.knjiznica.util.Par;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Poslovna pravila posudbe: limit posudbi, red čekanja, zakasnine i izvještaji.
 *
 * <p>Odabir zbirki:
 * <ul>
 *   <li>{@link ArrayList}: povijest svih posudbi (redoslijed nastanka je bitan).</li>
 *   <li>{@link Deque} ({@link ArrayDeque}): red čekanja po publikaciji. Prvi koji
 *       se javi prvi dobije publikaciju (FIFO), a dodaje se na kraj, uzima s početka.</li>
 *   <li>{@link HashMap}: veza id publikacije i njezinog reda čekanja.</li>
 *   <li>{@link TreeMap}: izvještaji s poredanim ključevima.</li>
 * </ul>
 *
 * <p><b>Višenitnost:</b> klasa je sigurna za korištenje iz više niti. Cijelo stanje
 * (popis posudbi, redovi čekanja, limit) štiti jedna {@link ReentrantLock} brava. Metode
 * koje mijenjaju stanje drže bravu cijelo vrijeme (provjera i izmjena su jedna nedjeljiva
 * cjelina), a upiti vraćaju kopije, nikad internu kolekciju.
 */
public class PosudbaServis {

    /** Najviše aktivnih posudbi po članu. */
    public static final int MAX_POSUDBI = 5;
    private int maxPosudbi = MAX_POSUDBI;

    private final KatalogServis katalogServis;
    private final ClanServis clanServis;

    private final List<Posudba> posudbe = new ArrayList<>();
    private final Map<Integer, Deque<Clan>> redoviCekanja = new HashMap<>();

    /** Jedna brava za cijelo stanje. Reentrant: ista nit je smije uzeti više puta. */
    private final ReentrantLock brava = new ReentrantLock();

    /** Redak izvještaja o zakašnjelim posudbama (nepromjenjiv, siguran za predaju drugoj niti). */
    public record Zakasnjenje(int posudbaId, String naslov, String clan,
                              String email, int dana, double iznos) {
    }

    public PosudbaServis(KatalogServis katalogServis, ClanServis clanServis) {
        this.katalogServis = katalogServis;
        this.clanServis = clanServis;
    }

    // ---------- Posudba i vraćanje ----------

    public Posudba posudi(int clanId, int publikacijaId)
            throws ClanNePostojiException, PublikacijaNedostupnaException,
            PrekoracenLimitPosudbiException {
        return posudi(clanId, publikacijaId, LocalDate.now());
    }

    /**
     * Posuđuje publikaciju članu na zadani datum (koristan za testiranje kašnjenja).
     *
     * @throws ClanNePostojiException ako član ne postoji
     * @throws PublikacijaNedostupnaException ako je publikacija posuđena ili je član
     *         ne prvi u redu čekanja
     * @throws PrekoracenLimitPosudbiException ako član ima već {@value #MAX_POSUDBI} posudbi
     */
    public Posudba posudi(int clanId, int publikacijaId, LocalDate datum)
            throws ClanNePostojiException, PublikacijaNedostupnaException,
            PrekoracenLimitPosudbiException {

        brava.lock();
        try {
            Clan clan = clanServis.dohvati(clanId);
            Publikacija publikacija = dohvatiPublikaciju(publikacijaId);

            if (aktivnePosudbe(clanId).size() >= maxPosudbi) {
                throw new PrekoracenLimitPosudbiException(maxPosudbi);
            }

            Deque<Clan> red = redoviCekanja.get(publikacijaId);
            boolean imaRed = red != null && !red.isEmpty();
            if (imaRed && !red.peekFirst().equals(clan)) {
                throw new PublikacijaNedostupnaException("Publikacija '" + publikacija.getNaslov()
                        + "' ima red čekanja, a član nije prvi u redu.");
            }

            Posudba posudba = new Posudba(publikacija, clan, datum); // baca ako je posuđena
            if (imaRed) {
                red.pollFirst(); // prvi u redu je dobio publikaciju
            }
            posudbe.add(posudba);
            return posudba;
        } finally {
            brava.unlock();
        }
    }

    public Posudba vrati(int posudbaId) {
        return vrati(posudbaId, LocalDate.now());
    }

    public Posudba vrati(int posudbaId, LocalDate datum) {
        brava.lock();
        try {
            Posudba posudba = posudbe.stream()
                    .filter(p -> p.getId() == posudbaId && !p.isVracena())
                    .findFirst()
                    .orElseThrow(() -> new NeispravanUnosException(
                            "Aktivna posudba s id-em " + posudbaId + " ne postoji."));
            posudba.vrati(datum);
            return posudba;
        } finally {
            brava.unlock();
        }
    }

    // ---------- Red čekanja ----------

    /**
     * Stavlja člana u red čekanja za publikaciju.
     *
     * @return član je na ovom mjestu u redu (1 = prvi)
     */
    public int staviURed(int clanId, int publikacijaId) throws ClanNePostojiException {
        brava.lock();
        try {
            Clan clan = clanServis.dohvati(clanId);
            Publikacija publikacija = dohvatiPublikaciju(publikacijaId);

            Deque<Clan> red = redoviCekanja.computeIfAbsent(publikacijaId, k -> new ArrayDeque<>());
            if (publikacija.isDostupna() && red.isEmpty()) {
                throw new NeispravanUnosException("Publikacija je dostupna, nije potrebno čekati.");
            }
            if (red.contains(clan)) {
                throw new NeispravanUnosException("Član je već u redu čekanja.");
            }
            red.offerLast(clan);
            return red.size();
        } finally {
            brava.unlock();
        }
    }

    public Optional<Clan> sljedeciURedu(int publikacijaId) {
        return zakljucano(() -> {
            Deque<Clan> red = redoviCekanja.get(publikacijaId);
            return red == null ? Optional.empty() : Optional.ofNullable(red.peekFirst());
        });
    }

    /** Nepromjenjiva kopija reda čekanja. */
    public List<Clan> redCekanja(int publikacijaId) {
        return zakljucano(() -> {
            Deque<Clan> red = redoviCekanja.get(publikacijaId);
            return red == null ? List.of() : List.copyOf(red);
        });
    }

    // ---------- Upiti ----------

    public List<Posudba> aktivnePosudbe(int clanId) {
        return zakljucano(() -> posudbe.stream()
                .filter(p -> p.getClan().getId() == clanId && !p.isVracena())
                .toList());
    }

    public List<Posudba> sveAktivnePosudbe() {
        return zakljucano(() -> posudbe.stream().filter(p -> !p.isVracena()).toList());
    }

    public List<Posudba> posudbeUKasnjenju() {
        return sveAktivnePosudbe().stream()
                .filter(p -> p.brojDanaKasnjenja() > 0)
                .toList();
    }

    /** Mapiranje: e-adrese članova koji kasne (bez ponavljanja). */
    public List<String> emailAdreseClanovaUKasnjenju() {
        return posudbeUKasnjenju().stream()
                .map(p -> p.getClan().getEmail())
                .distinct()
                .toList();
    }

    /** Zbroj zakasnina člana kroz sve njegove posudbe. */
    public double ukupnaZakasnina(int clanId) {
        return zakljucano(() -> posudbe.stream()
                .filter(p -> p.getClan().getId() == clanId)
                .mapToDouble(Posudba::iznosZakasnine)
                .sum());
    }

    // ---------- Izvještaji (Stream API) ----------

    /** Grupiranje posudbi po članu. */
    public Map<Clan, List<Posudba>> posudbePoClanu() {
        return zakljucano(() -> posudbe.stream().collect(Collectors.groupingBy(Posudba::getClan)));
    }

    /** Grupiranje po vrsti publikacije; TreeMap daje abecedni poredak ključeva. */
    public Map<String, Long> posudbePoVrstiPublikacije() {
        return zakljucano(() -> posudbe.stream().collect(Collectors.groupingBy(
                p -> p.getPublikacija().getClass().getSimpleName(),
                TreeMap::new, Collectors.counting())));
    }

    /** Naslovi s najviše posudbi, silazno; kod izjednačenja abecedno. */
    public List<Map.Entry<String, Long>> topNajposudivanijih(int n) {
        return zakljucano(() -> posudbe.stream()
                .collect(Collectors.groupingBy(
                        p -> p.getPublikacija().getNaslov(), Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.<String, Long>comparingByKey()))
                .limit(n)
                .toList());
    }

    /** Isti izvještaj kao topNajposudivanijih, ali kao popis generičkih parova (naslov, broj). */
    public List<Par<String, Long>> topNajposudivanijihPar(int n) {
        return topNajposudivanijih(n).stream()
                .map(e -> Par.of(e.getKey(), e.getValue()))
                .toList();
    }

    /** Prosječan broj dana koliko su publikacije bile posuđene (samo vraćene posudbe). */
    public double prosjecanBrojDanaPosudbe() {
        return zakljucano(() -> posudbe.stream()
                .filter(Posudba::isVracena)
                .mapToLong(p -> ChronoUnit.DAYS.between(p.getDatumPosudbe(), p.getDatumVracanja()))
                .average()
                .orElse(0.0));
    }

    // ---------- Pomoćno ----------

    private Publikacija dohvatiPublikaciju(int id) {
        return katalogServis.pronadiPoId(id).orElseThrow(() ->
                new NeispravanUnosException("Publikacija s id-em " + id + " ne postoji."));
    }

    /** Najveći dopušteni broj aktivnih posudbi po članu. */
    public int getMaxPosudbi() {
        return zakljucano(() -> maxPosudbi);
    }

    /**
     * Mijenja limit posudbi (npr. iz konfiguracijske datoteke).
     *
     * @throws NeispravanUnosException ako limit nije barem 1
     */
    public void setMaxPosudbi(int maxPosudbi) {
        if (maxPosudbi < 1) {
            throw new NeispravanUnosException("Limit posudbi mora biti barem 1.");
        }
        zakljucanoBezPovrata(() -> this.maxPosudbi = maxPosudbi);
    }

    /** Nepromjenjiv popis SVIH posudbi (aktivnih i vraćenih). */
    public List<Posudba> svePosudbe() {
        return zakljucano(() -> List.copyOf(posudbe));
    }

    /** Kopija redova čekanja: id publikacije -> članovi po redu. Prazni redovi se izostavljaju. */
    public Map<Integer, List<Clan>> sviRedoviCekanja() {
        return zakljucano(() -> {
            Map<Integer, List<Clan>> kopija = new HashMap<>();
            redoviCekanja.forEach((id, red) -> {
                if (!red.isEmpty()) {
                    kopija.put(id, new ArrayList<>(red));
                }
            });
            return kopija;
        });
    }

    /** Zamjenjuje cijelo stanje posudbi i redova čekanja (vraćanje sigurnosne kopije). */
    public void obnovi(List<Posudba> sve, Map<Integer, List<Clan>> redovi) {
        zakljucanoBezPovrata(() -> {
            posudbe.clear();
            posudbe.addAll(sve);
            redoviCekanja.clear();
            redovi.forEach((id, lista) -> redoviCekanja.put(id, new ArrayDeque<>(lista)));
        });
    }

    // ---------- Izvještaj za pozadinsku provjeru kašnjenja ----------

    /**
     * Trenutni popis zakašnjelih aktivnih posudbi kao nepromjenjiva "fotografija".
     * Izračunava se pod bravom, pa je cijeli popis konzistentan i siguran za predaju
     * drugoj niti (npr. JavaFX niti kroz {@code Platform.runLater}).
     */
    public List<Zakasnjenje> izvjestajKasnjenja() {
        return zakljucano(() -> posudbe.stream()
                .filter(p -> !p.isVracena() && p.brojDanaKasnjenja() > 0)
                .map(p -> new Zakasnjenje(p.getId(), p.getPublikacija().getNaslov(),
                        p.getClan().getPunoIme(), p.getClan().getEmail(),
                        p.brojDanaKasnjenja(), p.iznosZakasnine()))
                .toList());
    }

    // ---------- Pomoćne metode za zaključavanje ----------

    private <T> T zakljucano(Supplier<T> posao) {
        brava.lock();
        try {
            return posao.get();
        } finally {
            brava.unlock();
        }
    }

    private void zakljucanoBezPovrata(Runnable posao) {
        brava.lock();
        try {
            posao.run();
        } finally {
            brava.unlock();
        }
    }
}