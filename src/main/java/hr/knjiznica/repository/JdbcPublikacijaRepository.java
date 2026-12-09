package hr.knjiznica.repository;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PristupBaziException;
import hr.knjiznica.model.Casopis;
import hr.knjiznica.model.DVD;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.Publikacija;
import hr.knjiznica.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static hr.knjiznica.repository.JdbcPomocnik.greska;
import static hr.knjiznica.repository.JdbcPomocnik.ponisti;
import static hr.knjiznica.repository.JdbcPomocnik.postaviCijeli;
import static hr.knjiznica.repository.JdbcPomocnik.zaLike;

/**
 * Pohrana publikacija u bazu. Nasljeđivanje (knjiga, časopis, DVD) čuva se u JEDNOJ tablici
 * s kolonom "vrsta"; stupci koji se ne odnose na vrstu ostaju prazni (NULL).
 *
 * <p>Pravilo: vrijednosti koje dolaze izvana UVIJEK idu kroz parametre (?).
 * Spajaju se samo konstante koje smo mi napisali.
 *
 * <p><b>Višenitnost:</b> klasa nema promjenjivo stanje, a svaka operacija otvara vlastitu vezu,
 * pa je sigurna za istodobno korištenje (SQLite sam serijalizira zapisivanje).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class JdbcPublikacijaRepository implements Repository<Publikacija, Integer> {

    private static final String SELECT =
            "SELECT id, vrsta, naslov, godina, dostupna, autor, isbn, broj_stranica, zanr, "
                    + "broj_izdanja, mjesec, trajanje, redatelj FROM publikacija";

    /** "Upsert": novi zapis se umeće, a postojeći (isti id) se ažurira. */
    private static final String UPSERT = """
            INSERT INTO publikacija (id, vrsta, naslov, godina, dostupna, autor, isbn, broj_stranica,
                                     zanr, broj_izdanja, mjesec, trajanje, redatelj)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                vrsta = excluded.vrsta, naslov = excluded.naslov, godina = excluded.godina,
                dostupna = excluded.dostupna, autor = excluded.autor, isbn = excluded.isbn,
                broj_stranica = excluded.broj_stranica, zanr = excluded.zanr,
                broj_izdanja = excluded.broj_izdanja, mjesec = excluded.mjesec,
                trajanje = excluded.trajanje, redatelj = excluded.redatelj
            """;

    private final DatabaseConnection baza;

    /**
     * Stvara repozitorij nad zadanom bazom.
     *
     * @param baza izvor veza prema bazi
     */
    public JdbcPublikacijaRepository(DatabaseConnection baza) {
        this.baza = baza;
    }

    // ---------- Sučelje Repository (svaka metoda otvara i zatvara vlastitu vezu) ----------

    @Override
    public Publikacija save(Publikacija publikacija) throws PristupBaziException {
        try (Connection veza = baza.otvori()) {
            return save(veza, publikacija);
        } catch (SQLException e) {
            throw greska("Zatvaranje veze nije uspjelo", e);
        }
    }

    @Override
    public Optional<Publikacija> findById(Integer id) throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement(SELECT + " WHERE id = ?")) {
            izjava.setInt(1, id);
            return procitaj(izjava).stream().findFirst();
        } catch (SQLException e) {
            throw greska("Čitanje publikacije " + id + " nije uspjelo", e);
        }
    }

    @Override
    public List<Publikacija> findAll() throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement(SELECT + " ORDER BY id")) {
            return procitaj(izjava);
        } catch (SQLException e) {
            throw greska("Čitanje publikacija nije uspjelo", e);
        }
    }

    @Override
    public boolean deleteById(Integer id) throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement("DELETE FROM publikacija WHERE id = ?")) {
            izjava.setInt(1, id);
            return izjava.executeUpdate() > 0;
        } catch (SQLException e) {
            throw greska("Brisanje publikacije " + id + " nije uspjelo", e);
        }
    }

    @Override
    public long count() throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement("SELECT COUNT(*) FROM publikacija");
             ResultSet rezultat = izjava.executeQuery()) {
            rezultat.next();
            return rezultat.getLong(1);
        } catch (SQLException e) {
            throw greska("Brojanje publikacija nije uspjelo", e);
        }
    }

    // ---------- Dodatni upiti ----------

    /**
     * Traži po dijelu naslova. Posebni znakovi (% i _) unutar pojma tretiraju se
     * kao obični znakovi. Napomena: SQLite razlikuje velika i mala slova izvan ASCII-ja
     * (npr. "Š" i "š"), pa je pretraga bez razlike veličine pouzdana samo za ASCII.
     *
     * @param dioNaslova traženi dio naslova; {@code null} ili prazan tekst vraća sve
     * @return popis pogodaka
     * @throws PristupBaziException ako čitanje ne uspije
     */
    public List<Publikacija> findByNaslov(String dioNaslova) throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement(
                     SELECT + " WHERE naslov LIKE ? ESCAPE '\\' ORDER BY naslov")) {
            izjava.setString(1, zaLike(dioNaslova));
            return procitaj(izjava);
        } catch (SQLException e) {
            throw greska("Pretraga po naslovu nije uspjela", e);
        }
    }

    /**
     * Traži knjigu po ISBN-u (točno podudaranje).
     *
     * @param isbn ISBN koji se traži
     * @return publikacija ili prazan {@code Optional}
     * @throws PristupBaziException ako čitanje ne uspije
     */
    public Optional<Publikacija> findByIsbn(String isbn) throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement(SELECT + " WHERE isbn = ?")) {
            izjava.setString(1, isbn);
            return procitaj(izjava).stream().findFirst();
        } catch (SQLException e) {
            throw greska("Pretraga po ISBN-u nije uspjela", e);
        }
    }

    // ---------- Metode za rad unutar tuđe veze (transakcije) ----------

    /**
     * Sprema publikaciju (umetanje ili izmjena) unutar tuđe veze.
     *
     * @param veza otvorena veza; transakciju vodi pozivatelj (metoda je ne zatvara)
     * @param publikacija publikacija za spremanje
     * @return spremljena publikacija
     * @throws PristupBaziException ako spremanje ne uspije
     */
    public Publikacija save(Connection veza, Publikacija publikacija) throws PristupBaziException {
        try (PreparedStatement izjava = veza.prepareStatement(UPSERT)) {
            popuni(izjava, publikacija);
            izjava.executeUpdate();
            return publikacija;
        } catch (SQLException e) {
            throw greska("Spremanje publikacije '" + publikacija.getNaslov() + "' nije uspjelo", e);
        }
    }

    /**
     * Sprema više publikacija grupnim izvršavanjem unutar tuđe veze.
     *
     * @param veza otvorena veza; transakciju vodi pozivatelj (metoda je ne zatvara)
     * @param publikacije publikacije za spremanje
     * @return broj spremljenih publikacija
     * @throws PristupBaziException ako spremanje ne uspije
     */
    public int saveAll(Connection veza, Collection<? extends Publikacija> publikacije)
            throws PristupBaziException {
        try (PreparedStatement izjava = veza.prepareStatement(UPSERT)) {
            for (Publikacija p : publikacije) {
                popuni(izjava, p);
                izjava.addBatch();
            }
            izjava.executeBatch();
            return publikacije.size();
        } catch (SQLException e) {
            throw greska("Skupno spremanje publikacija nije uspjelo", e);
        }
    }

    /**
     * Skupno spremanje u JEDNOJ transakciji: ili se spreme svi retci ili nijedan.
     *
     * @param publikacije publikacije za spremanje
     * @return broj spremljenih publikacija
     * @throws PristupBaziException ako spremanje ne uspije (tada se ništa ne sprema)
     */
    public int saveAll(Collection<? extends Publikacija> publikacije) throws PristupBaziException {
        try (Connection veza = baza.otvori()) {
            veza.setAutoCommit(false);
            try {
                int broj = saveAll(veza, publikacije);
                veza.commit();
                return broj;
            } catch (SQLException | PristupBaziException | RuntimeException e) {
                ponisti(veza, e);
                throw e;
            }
        } catch (SQLException e) {
            throw greska("Skupno spremanje nije uspjelo", e);
        }
    }

    /**
     * Mijenja dostupnost SAMO ako je trenutno stanje ono koje očekujemo.
     * Time se u bazi sprječava da dvije posudbe zauzmu istu publikaciju.
     *
     * @param veza otvorena veza (transakciju vodi pozivatelj)
     * @param id identifikator publikacije
     * @param ocekivana stanje dostupnosti koje se očekuje prije promjene
     * @param nova stanje dostupnosti koje se upisuje
     * @return true ako je točno jedan redak promijenjen
     * @throws PristupBaziException ako baza javi grešku
     */
    public boolean promijeniDostupnost(Connection veza, int id, boolean ocekivana, boolean nova)
            throws PristupBaziException {
        try (PreparedStatement izjava = veza.prepareStatement(
                "UPDATE publikacija SET dostupna = ? WHERE id = ? AND dostupna = ?")) {
            izjava.setInt(1, nova ? 1 : 0);
            izjava.setInt(2, id);
            izjava.setInt(3, ocekivana ? 1 : 0);
            return izjava.executeUpdate() == 1;
        } catch (SQLException e) {
            throw greska("Promjena dostupnosti publikacije " + id + " nije uspjela", e);
        }
    }

    // ---------- Mapiranje: objekt <-> redak ----------

    /** Postavlja parametre upita iz objekta. Stupci koji ne pripadaju vrsti ostaju NULL. */
    private void popuni(PreparedStatement izjava, Publikacija p) throws SQLException {
        String vrsta;
        String autor = null;
        String isbn = null;
        String zanr = null;
        String redatelj = null;
        Integer brojStranica = null;
        Integer brojIzdanja = null;
        Integer mjesec = null;
        Integer trajanje = null;

        // Zapečaćena hijerarhija: switch pokriva sve vrste, pa nije potrebna default grana
        switch (p) {
            case Knjiga k -> {
                vrsta = "KNJIGA";
                autor = k.getAutor();
                isbn = k.getIsbn();
                brojStranica = k.getBrojStranica();
                zanr = k.getZanr();
            }
            case Casopis c -> {
                vrsta = "CASOPIS";
                brojIzdanja = c.getBrojIzdanja();
                mjesec = c.getMjesecIzdanja();
            }
            case DVD d -> {
                vrsta = "DVD";
                trajanje = d.getTrajanjeMinuta();
                redatelj = d.getRedatelj();
            }
        }

        izjava.setInt(1, p.getId());
        izjava.setString(2, vrsta);
        izjava.setString(3, p.getNaslov());
        izjava.setInt(4, p.getGodinaIzdanja());
        izjava.setInt(5, p.isDostupna() ? 1 : 0);
        izjava.setString(6, autor);
        izjava.setString(7, isbn);
        postaviCijeli(izjava, 8, brojStranica);
        izjava.setString(9, zanr);
        postaviCijeli(izjava, 10, brojIzdanja);
        postaviCijeli(izjava, 11, mjesec);
        postaviCijeli(izjava, 12, trajanje);
        izjava.setString(13, redatelj);
    }

    private List<Publikacija> procitaj(PreparedStatement izjava) throws SQLException {
        List<Publikacija> lista = new ArrayList<>();
        try (ResultSet rezultat = izjava.executeQuery()) {
            while (rezultat.next()) {
                lista.add(uPublikaciju(rezultat));
            }
        }
        return lista;
    }

    /** Jedino mjesto na kojem se redak pretvara u objekt (nema ponavljanja). */
    private Publikacija uPublikaciju(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String vrsta = rs.getString("vrsta");
        String naslov = rs.getString("naslov");
        int godina = rs.getInt("godina");
        boolean dostupna = rs.getInt("dostupna") == 1;
        try {
            return switch (vrsta) {
                case "KNJIGA" -> new Knjiga(id, naslov, godina, rs.getString("autor"), rs.getString("isbn"),
                        rs.getInt("broj_stranica"), rs.getString("zanr"), dostupna);
                case "CASOPIS" -> new Casopis(id, naslov, godina,
                        rs.getInt("broj_izdanja"), rs.getInt("mjesec"), dostupna);
                case "DVD" -> new DVD(id, naslov, godina,
                        rs.getInt("trajanje"), rs.getString("redatelj"), dostupna);
                default -> throw new SQLException("Nepoznata vrsta publikacije u bazi: " + vrsta);
            };
        } catch (NeispravanUnosException e) {
            throw new SQLException("Neispravan zapis publikacije " + id + " u bazi: " + e.getMessage(), e);
        }
    }
}