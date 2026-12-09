package hr.knjiznica.service;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PublikacijaNedostupnaException;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.Publikacija;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Upravlja katalogom publikacija.
 *
 * <p>Odabir zbirki:
 * <ul>
 *   <li>{@link ArrayList}: katalog, jer je redoslijed bitan i često se iterira.</li>
 *   <li>{@link HashSet}: ISBN-ovi, jer {@code add} vraća false za duplikat
 *       pa Set sam sprječava dvije knjige s istim ISBN-om.</li>
 *   <li>{@link TreeSet}: žanrovi, jer su jedinstveni i automatski poredani.</li>
 * </ul>
 */
public class KatalogServis {

    private final List<Publikacija> katalog = new ArrayList<>();
    private final Set<String> isbnovi = new HashSet<>();
    private final Set<String> zanrovi = new TreeSet<>();

    // ---------- Dodavanje i uklanjanje ----------

    /**
     * Dodaje publikaciju u katalog.
     *
     * @param publikacija publikacija za dodavanje
     * @throws NeispravanUnosException ako je prazna, već postoji ili ISBN nije jedinstven
     */
    public void dodaj(Publikacija publikacija) {
        if (publikacija == null) {
            throw new NeispravanUnosException("Publikacija ne smije biti prazna.");
        }
        if (katalog.contains(publikacija)) {
            throw new NeispravanUnosException("Publikacija je već u katalogu.");
        }
        if (publikacija instanceof Knjiga knjiga) {
            // Set.add vraća false ako element već postoji
            if (!isbnovi.add(knjiga.getIsbn())) {
                throw new NeispravanUnosException(
                        "Knjiga s ISBN-om " + knjiga.getIsbn() + " već postoji.");
            }
            zanrovi.add(knjiga.getZanr());
        }
        katalog.add(publikacija);
    }

    /**
     * Uklanja publikaciju iz kataloga.
     *
     * @param id identifikator publikacije
     * @throws PublikacijaNedostupnaException ako je publikacija trenutno posuđena
     * @throws NeispravanUnosException ako publikacija ne postoji
     */
    public void ukloni(int id) throws PublikacijaNedostupnaException {
        Publikacija p = pronadiPoId(id).orElseThrow(() ->
                new NeispravanUnosException("Publikacija s id-em " + id + " ne postoji."));
        if (!p.isDostupna()) {
            throw new PublikacijaNedostupnaException(
                    "Publikacija '" + p.getNaslov() + "' je posuđena i ne može se ukloniti.");
        }
        katalog.remove(p);
        if (p instanceof Knjiga knjiga) {
            isbnovi.remove(knjiga.getIsbn());
            boolean zanrJosKoristen = samoVrste(Knjiga.class).stream()
                    .anyMatch(k -> k.getZanr().equals(knjiga.getZanr()));
            if (!zanrJosKoristen) {
                zanrovi.remove(knjiga.getZanr());
            }
        }
    }

    // ---------- Pretraga ----------

    public Optional<Publikacija> pronadiPoId(int id) {
        return katalog.stream().filter(p -> p.getId() == id).findFirst();
    }

    public List<Publikacija> pronadiPoNaslovu(String dioNaslova) {
        String trazeno = dioNaslova == null ? "" : dioNaslova.trim().toLowerCase();
        return katalog.stream()
                .filter(p -> p.getNaslov().toLowerCase().contains(trazeno))
                .toList();
    }

    /** Autora imaju samo knjige, pa se pretražuju samo one. */
    public List<Knjiga> pronadiPoAutoru(String dioAutora) {
        String trazeno = dioAutora == null ? "" : dioAutora.trim().toLowerCase();
        return samoVrste(Knjiga.class).stream()
                .filter(k -> k.getAutor().toLowerCase().contains(trazeno))
                .toList();
    }

    public Optional<Knjiga> pronadiPoIsbn(String isbn) {
        if (isbn == null) {
            return Optional.empty();
        }
        return samoVrste(Knjiga.class).stream()
                .filter(k -> k.getIsbn().equals(isbn.trim()))
                .findFirst();
    }

    // ---------- Filtriranje ----------

    public List<Publikacija> dostupne() {
        return katalog.stream().filter(Publikacija::isDostupna).toList();
    }

    public List<Publikacija> izdanePoslije(int godina) {
        return katalog.stream()
                .filter(p -> p.getGodinaIzdanja() > godina)
                .toList();
    }

    /**
     * Generička metoda: vraća samo publikacije zadane vrste
     * (npr. {@code samoVrste(Knjiga.class)} vraća {@code List<Knjiga>}).
     */
    public <T extends Publikacija> List<T> samoVrste(Class<T> tip) {
        return katalog.stream()
                .filter(tip::isInstance)
                .map(tip::cast)
                .toList();
    }

    // ---------- Sortiranje (komparatori) ----------

    public List<Publikacija> poNaslovu() {
        return katalog.stream()
                .sorted(Comparator.comparing(Publikacija::getNaslov, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public List<Publikacija> poGodini() {
        return katalog.stream()
                .sorted(Comparator.comparingInt(Publikacija::getGodinaIzdanja))
                .toList();
    }

    /** Ulančani komparator: prvo po autoru, a kod istog autora po godini. */
    public List<Knjiga> knjigePoAutoruPaGodini() {
        return samoVrste(Knjiga.class).stream()
                .sorted(Comparator.comparing(Knjiga::getAutor, String.CASE_INSENSITIVE_ORDER)
                        .thenComparingInt(Knjiga::getGodinaIzdanja))
                .toList();
    }

    // ---------- Mapiranje i sažimanje ----------

    public List<String> sviNaslovi() {
        return katalog.stream().map(Publikacija::getNaslov).toList();
    }

    /** TreeMap: ključevi (nazivi vrsta) su abecedno poredani. */
    public Map<String, Long> brojPoVrsti() {
        return katalog.stream().collect(Collectors.groupingBy(
                p -> p.getClass().getSimpleName(), TreeMap::new, Collectors.counting()));
    }

    // ---------- Neizmjenjivi prikazi ----------

    /** Nepromjenjiva kopija: vanjski kod ne može mijenjati interni katalog. */
    public List<Publikacija> getSve() {
        return List.copyOf(katalog);
    }

    public Set<String> getZanrovi() {
        return Collections.unmodifiableSet(zanrovi);
    }

    public int velicina() {
        return katalog.size();
    }

    /**
     * Briše cijeli katalog, neovisno o tome jesu li publikacije posuđene.
     * Koristi se pri vraćanju sigurnosne kopije.
     */
    public void isprazni() {
        katalog.clear();
        isbnovi.clear();
        zanrovi.clear();
}
}