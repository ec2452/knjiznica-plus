package hr.knjiznica.repository;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PristupBaziException;
import hr.knjiznica.model.Clan;
import hr.knjiznica.model.VrstaClana;
import hr.knjiznica.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static hr.knjiznica.repository.JdbcPomocnik.greska;
import static hr.knjiznica.repository.JdbcPomocnik.ponisti;

/**
 * Pohrana članova u bazu. Datum se zapisuje kao tekst u ISO obliku (2026-12-05),
 * a vrsta člana kao naziv konstante iz enuma.
 *
 * <p><b>Višenitnost:</b> klasa nema promjenjivo stanje, a svaka operacija otvara vlastitu vezu,
 * pa je sigurna za istodobno korištenje.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class JdbcClanRepository implements Repository<Clan, Integer> {

    private static final String SELECT =
            "SELECT id, ime, prezime, email, vrsta, datum_uclanjenja FROM clan";

    private static final String UPSERT = """
            INSERT INTO clan (id, ime, prezime, email, vrsta, datum_uclanjenja)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                ime = excluded.ime, prezime = excluded.prezime, email = excluded.email,
                vrsta = excluded.vrsta, datum_uclanjenja = excluded.datum_uclanjenja
            """;

    private final DatabaseConnection baza;

    /**
     * Stvara repozitorij nad zadanom bazom.
     *
     * @param baza izvor veza prema bazi
     */
    public JdbcClanRepository(DatabaseConnection baza) {
        this.baza = baza;
    }

    @Override
    public Clan save(Clan clan) throws PristupBaziException {
        try (Connection veza = baza.otvori()) {
            return save(veza, clan);
        } catch (SQLException e) {
            throw greska("Zatvaranje veze nije uspjelo", e);
        }
    }

    @Override
    public Optional<Clan> findById(Integer id) throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement(SELECT + " WHERE id = ?")) {
            izjava.setInt(1, id);
            return procitaj(izjava).stream().findFirst();
        } catch (SQLException e) {
            throw greska("Čitanje člana " + id + " nije uspjelo", e);
        }
    }

    @Override
    public List<Clan> findAll() throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement(SELECT + " ORDER BY id")) {
            return procitaj(izjava);
        } catch (SQLException e) {
            throw greska("Čitanje članova nije uspjelo", e);
        }
    }

    @Override
    public boolean deleteById(Integer id) throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement("DELETE FROM clan WHERE id = ?")) {
            izjava.setInt(1, id);
            return izjava.executeUpdate() > 0;
        } catch (SQLException e) {
            throw greska("Brisanje člana " + id + " nije uspjelo", e);
        }
    }

    @Override
    public long count() throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement("SELECT COUNT(*) FROM clan");
             ResultSet rezultat = izjava.executeQuery()) {
            rezultat.next();
            return rezultat.getLong(1);
        } catch (SQLException e) {
            throw greska("Brojanje članova nije uspjelo", e);
        }
    }

    /**
     * Traži člana po e-adresi (bez razlike veličine slova).
     *
     * @param email e-pošta koja se traži
     * @return član ili prazan {@code Optional}
     * @throws PristupBaziException ako čitanje ne uspije
     */
    public Optional<Clan> findByEmail(String email) throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement(SELECT + " WHERE email = ?")) {
            izjava.setString(1, email == null ? null : email.trim());
            return procitaj(izjava).stream().findFirst();
        } catch (SQLException e) {
            throw greska("Pretraga po e-pošti nije uspjela", e);
        }
    }

    /**
     * Sprema člana (umetanje ili izmjena) unutar tuđe veze.
     *
     * @param veza otvorena veza; transakciju vodi pozivatelj (metoda je ne zatvara)
     * @param clan član za spremanje
     * @return spremljeni član
     * @throws PristupBaziException ako spremanje ne uspije
     */
    public Clan save(Connection veza, Clan clan) throws PristupBaziException {
        try (PreparedStatement izjava = veza.prepareStatement(UPSERT)) {
            popuni(izjava, clan);
            izjava.executeUpdate();
            return clan;
        } catch (SQLException e) {
            throw greska("Spremanje člana '" + clan.getPunoIme() + "' nije uspjelo", e);
        }
    }

    /**
     * Sprema više članova grupnim izvršavanjem unutar tuđe veze.
     *
     * @param veza otvorena veza; transakciju vodi pozivatelj (metoda je ne zatvara)
     * @param clanovi članovi za spremanje
     * @return broj spremljenih članova
     * @throws PristupBaziException ako spremanje ne uspije
     */
    public int saveAll(Connection veza, Collection<? extends Clan> clanovi) throws PristupBaziException {
        try (PreparedStatement izjava = veza.prepareStatement(UPSERT)) {
            for (Clan clan : clanovi) {
                popuni(izjava, clan);
                izjava.addBatch();
            }
            izjava.executeBatch();
            return clanovi.size();
        } catch (SQLException e) {
            throw greska("Skupno spremanje članova nije uspjelo", e);
        }
    }

    /**
     * Sprema više članova u jednoj transakciji: ili se spreme svi ili nijedan.
     *
     * @param clanovi članovi za spremanje
     * @return broj spremljenih članova
     * @throws PristupBaziException ako spremanje ne uspije
     */
    public int saveAll(Collection<? extends Clan> clanovi) throws PristupBaziException {
        try (Connection veza = baza.otvori()) {
            veza.setAutoCommit(false);
            try {
                int broj = saveAll(veza, clanovi);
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

    private void popuni(PreparedStatement izjava, Clan clan) throws SQLException {
        izjava.setInt(1, clan.getId());
        izjava.setString(2, clan.getIme());
        izjava.setString(3, clan.getPrezime());
        izjava.setString(4, clan.getEmail());
        izjava.setString(5, clan.getVrsta().name());
        izjava.setString(6, clan.getDatumUclanjenja().toString());
    }

    private List<Clan> procitaj(PreparedStatement izjava) throws SQLException {
        List<Clan> lista = new ArrayList<>();
        try (ResultSet rezultat = izjava.executeQuery()) {
            while (rezultat.next()) {
                lista.add(uClana(rezultat));
            }
        }
        return lista;
    }

    private Clan uClana(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        try {
            return new Clan(id, rs.getString("ime"), rs.getString("prezime"), rs.getString("email"),
                    VrstaClana.valueOf(rs.getString("vrsta")),
                    LocalDate.parse(rs.getString("datum_uclanjenja")));
        } catch (NeispravanUnosException | IllegalArgumentException | DateTimeException e) {
            throw new SQLException("Neispravan zapis člana " + id + " u bazi: " + e.getMessage(), e);
        }
    }
}