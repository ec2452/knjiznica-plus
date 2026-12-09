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
 *   <li>{@link HashMap}: indeks id &rarr; publikacija, da provjera duplikata i pretraga po id-u
 *       budu brze (O(1)) umjesto da svaki put pregledavaju cijeli popis (O(n)). Bez njega
 *       uvoz od n publikacija traje O(n&sup2;).</li>
 *   <li>{@link HashSet}: ISBN-ovi, jer {@code add} vraća false za duplikat
 *       pa Set sam sprječava dvije knjige s istim ISBN-om.</li>
 *   <li>{@link TreeSet}: žanrovi, jer su jedinstveni i automatski poredani.</li>
 * </ul>
 *
 * <p><b>Višenitnost:</b> nije sigurna za istodobni pristup (obične kolekcije bez sinkronizacije).
 * Zato uvoz CSV-a u pozadini radi s privatnim katalogom, a u glavni se katalog prepisuje na jednoj niti.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class KatalogServis {

    private final List<Publikacija> katalog = new ArrayList<>();
    private final Map<Integer, Publikacija> poId = new HashMap<>();
    private final Set<String> isbnovi = new HashSet<>();
    private final Set<String> zanrovi = new TreeSet<>();
    /** Stvara prazan katalog. */
    public KatalogServis() {
    }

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
        if (poId.containsKey(publikacija.getId())) {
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
        poId.put(publikacija.getId(), publikacija);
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
        poId.remove(p.getId());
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

    /**
     * Traži publikaciju po id-u.
     *
     * @param id identifikator publikacije
     * @return publikacija ili prazan {@code Optional} ako je nema
     */
    public Optional<Publikacija> pronadiPoId(int id) {
        return Optional.ofNullable(poId.get(id));
    }

    /**
     * Traži publikacije čiji naslov sadrži zadani tekst (bez razlike veličine slova).
     *
     * @param dioNaslova traženi dio naslova; {@code null} ili prazan tekst vraća sve
     * @return nepromjenjiv popis pogodaka
     */
    public List<Publikacija> pronadiPoNaslovu(String dioNaslova) {
        String trazeno = dioNaslova == null ? "" : dioNaslova.trim().toLowerCase();
        return katalog.stream()
                .filter(p -> p.getNaslov().toLowerCase().contains(trazeno))
                .toList();
    }

    /**
     * Autora imaju samo knjige, pa se pretražuju samo one.
     *
     * @param dioAutora traženi dio imena autora; {@code null} ili prazan tekst vraća sve knjige
     * @return nepromjenjiv popis knjiga
     */
    public List<Knjiga> pronadiPoAutoru(String dioAutora) {
        String trazeno = dioAutora == null ? "" : dioAutora.trim().toLowerCase();
        return samoVrste(Knjiga.class).stream()
                .filter(k -> k.getAutor().toLowerCase().contains(trazeno))
                .toList();
    }

    /**
     * Traži knjigu po ISBN-u (točno podudaranje).
     *
     * @param isbn ISBN koji se traži
     * @return knjiga ili prazan {@code Optional} ako je nema ili je ISBN {@code null}
     */
    public Optional<Knjiga> pronadiPoIsbn(String isbn) {
        if (isbn == null) {
            return Optional.empty();
        }
        return samoVrste(Knjiga.class).stream()
                .filter(k -> k.getIsbn().equals(isbn.trim()))
                .findFirst();
    }

    // ---------- Filtriranje ----------

    /**
     * Vraća publikacije koje trenutno nisu posuđene.
     *
     * @return nepromjenjiv popis dostupnih publikacija
     */
    public List<Publikacija> dostupne() {
        return katalog.stream().filter(Publikacija::isDostupna).toList();
    }

    /**
     * Vraća publikacije izdane nakon zadane godine.
     *
     * @param godina godina (publikacije iz te godine se ne uključuju)
     * @return nepromjenjiv popis publikacija
     */
    public List<Publikacija> izdanePoslije(int godina) {
        return katalog.stream()
                .filter(p -> p.getGodinaIzdanja() > godina)
                .toList();
    }

    /**
     * Generička metoda: vraća samo publikacije zadane vrste
     * (npr. {@code samoVrste(Knjiga.class)} vraća {@code List<Knjiga>}).
     *
     * @param tip klasa tražene vrste, npr. {@code Knjiga.class}
     * @param <T> vrsta publikacije
     * @return nepromjenjiv popis publikacija te vrste
     */
    public <T extends Publikacija> List<T> samoVrste(Class<T> tip) {
        return katalog.stream()
                .filter(tip::isInstance)
                .map(tip::cast)
                .toList();
    }

    // ---------- Sortiranje (komparatori) ----------

    /**
     * Vraća katalog poredan po naslovu.
     *
     * @return nova poredana lista (katalog se ne mijenja)
     */
    public List<Publikacija> poNaslovu() {
        return katalog.stream()
                .sorted(Comparator.comparing(Publikacija::getNaslov, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /**
     * Vraća katalog poredan po godini izdanja.
     *
     * @return nova poredana lista (katalog se ne mijenja)
     */
    public List<Publikacija> poGodini() {
        return katalog.stream()
                .sorted(Comparator.comparingInt(Publikacija::getGodinaIzdanja))
                .toList();
    }

    /**
     * Ulančani komparator: prvo po autoru, a kod istog autora po godini.
     *
     * @return nova poredana lista knjiga
     */
    public List<Knjiga> knjigePoAutoruPaGodini() {
        return samoVrste(Knjiga.class).stream()
                .sorted(Comparator.comparing(Knjiga::getAutor, String.CASE_INSENSITIVE_ORDER)
                        .thenComparingInt(Knjiga::getGodinaIzdanja))
                .toList();
    }

    // ---------- Mapiranje i sažimanje ----------

    /**
     * Izvlači naslove svih publikacija.
     *
     * @return naslovi, redoslijedom kataloga
     */
    public List<String> sviNaslovi() {
        return katalog.stream().map(Publikacija::getNaslov).toList();
    }

    /**
     * TreeMap: ključevi (nazivi vrsta) su abecedno poredani.
     *
     * @return mapa naziv vrste, broj publikacija
     */
    public Map<String, Long> brojPoVrsti() {
        return katalog.stream().collect(Collectors.groupingBy(
                p -> p.getClass().getSimpleName(), TreeMap::new, Collectors.counting()));
    }

    // ---------- Neizmjenjivi prikazi ----------

    /**
     * Nepromjenjiva kopija: vanjski kod ne može mijenjati interni katalog.
     *
     * @return svi elementi kataloga
     */
    public List<Publikacija> getSve() {
        return List.copyOf(katalog);
    }

    /**
     * Vraća žanrove knjiga iz kataloga.
     *
     * @return abecedno poredan nepromjenjiv skup žanrova
     */
    public Set<String> getZanrovi() {
        return Collections.unmodifiableSet(zanrovi);
    }

    /**
     * Vraća broj publikacija u katalogu.
     *
     * @return broj publikacija
     */
    public int velicina() {
        return katalog.size();
    }

    /**
     * Briše cijeli katalog, neovisno o tome jesu li publikacije posuđene.
     * Koristi se pri vraćanju sigurnosne kopije.
     */
    public void isprazni() {
        katalog.clear();
        poId.clear();
        isbnovi.clear();
        zanrovi.clear();
    }
}