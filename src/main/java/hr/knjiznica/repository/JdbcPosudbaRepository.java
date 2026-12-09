package hr.knjiznica.repository;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PristupBaziException;
import hr.knjiznica.exception.PublikacijaNedostupnaException;
import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.Publikacija;
import hr.knjiznica.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static hr.knjiznica.repository.JdbcPomocnik.greska;
import static hr.knjiznica.repository.JdbcPomocnik.ponisti;

/**
 * Pohrana posudbi u bazu, uključujući TRANSAKCIJE koje obuhvaćaju više tablica.
 *
 * <p><b>Višenitnost:</b> klasa nema promjenjivo stanje, a svaka operacija otvara vlastitu vezu.
 * Dvostruko posuđivanje iste publikacije sprječava uvjetno ažuriranje u transakciji.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class JdbcPosudbaRepository implements Repository<Posudba, Integer> {

    private static final String SELECT =
            "SELECT id, publikacija_id, clan_id, datum_posudbe, rok, datum_vracanja FROM posudba";

    private static final String UPSERT = """
            INSERT INTO posudba (id, publikacija_id, clan_id, datum_posudbe, rok, datum_vracanja)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                publikacija_id = excluded.publikacija_id, clan_id = excluded.clan_id,
                datum_posudbe = excluded.datum_posudbe, rok = excluded.rok,
                datum_vracanja = excluded.datum_vracanja
            """;

    /** Sirovi redak iz tablice, prije nego se poveže s objektima publikacije i člana. */
    private record Redak(int id, int publikacijaId, int clanId,
                         LocalDate datumPosudbe, LocalDate rok, LocalDate datumVracanja) {
    }

    private final DatabaseConnection baza;
    private final JdbcPublikacijaRepository publikacije;
    private final JdbcClanRepository clanovi;

    /**
     * Stvara repozitorij posudbi.
     *
     * @param baza izvor veza prema bazi
     * @param publikacije repozitorij iz kojeg se čitaju posuđene publikacije
     * @param clanovi repozitorij iz kojeg se čitaju članovi
     */
    public JdbcPosudbaRepository(DatabaseConnection baza, JdbcPublikacijaRepository publikacije,
                                 JdbcClanRepository clanovi) {
        this.baza = baza;
        this.publikacije = publikacije;
        this.clanovi = clanovi;
    }

    // ---------- Sučelje Repository ----------

    @Override
    public Posudba save(Posudba posudba) throws PristupBaziException {
        try (Connection veza = baza.otvori()) {
            return save(veza, posudba);
        } catch (SQLException e) {
            throw greska("Zatvaranje veze nije uspjelo", e);
        }
    }

    @Override
    public Optional<Posudba> findById(Integer id) throws PristupBaziException {
        List<Redak> reci = redci(SELECT + " WHERE id = ?", id);
        if (reci.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(uPosudbu(reci.get(0)));
    }

    @Override
    public List<Posudba> findAll() throws PristupBaziException {
        Map<Integer, Publikacija> pubPoId = new HashMap<>();
        for (Publikacija p : publikacije.findAll()) {
            pubPoId.put(p.getId(), p);
        }
        Map<Integer, Clan> clanPoId = new HashMap<>();
        for (Clan c : clanovi.findAll()) {
            clanPoId.put(c.getId(), c);
        }
        return findAll(pubPoId, clanPoId);
    }

    /**
     * Čita sve posudbe i veže ih uz VEĆ UČITANE objekte publikacija i članova.
     * Tako posudba i katalog dijele isti objekt (a ne dvije kopije).
     *
     * @param publikacijePoId već učitane publikacije po id-u
     * @param clanoviPoId već učitani članovi po id-u
     * @return posudbe vezane uz zadane objekte
     * @throws PristupBaziException ako čitanje ne uspije ili posudba pokazuje na nepoznatu publikaciju ili člana
     */
    public List<Posudba> findAll(Map<Integer, Publikacija> publikacijePoId, Map<Integer, Clan> clanoviPoId)
            throws PristupBaziException {
        List<Posudba> rezultat = new ArrayList<>();
        for (Redak redak : redci(SELECT + " ORDER BY id")) {
            Publikacija p = publikacijePoId.get(redak.publikacijaId());
            Clan c = clanoviPoId.get(redak.clanId());
            if (p == null || c == null) {
                throw new PristupBaziException("Posudba " + redak.id()
                        + " upućuje na publikaciju ili člana koji nisu učitani.", null);
            }
            rezultat.add(sastavi(redak, p, c));
        }
        return rezultat;
    }

    @Override
    public boolean deleteById(Integer id) throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement("DELETE FROM posudba WHERE id = ?")) {
            izjava.setInt(1, id);
            return izjava.executeUpdate() > 0;
        } catch (SQLException e) {
            throw greska("Brisanje posudbe " + id + " nije uspjelo", e);
        }
    }

    @Override
    public long count() throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement("SELECT COUNT(*) FROM posudba");
             ResultSet rezultat = izjava.executeQuery()) {
            rezultat.next();
            return rezultat.getLong(1);
        } catch (SQLException e) {
            throw greska("Brojanje posudbi nije uspjelo", e);
        }
    }

    /**
     * Vraća nevraćene posudbe jednog člana.
     *
     * @param clanId identifikator člana
     * @return popis aktivnih posudbi
     * @throws PristupBaziException ako čitanje ne uspije
     */
    public List<Posudba> aktivnePosudbeClana(int clanId) throws PristupBaziException {
        List<Posudba> rezultat = new ArrayList<>();
        for (Redak redak : redci(SELECT + " WHERE clan_id = ? AND datum_vracanja IS NULL ORDER BY id", clanId)) {
            rezultat.add(uPosudbu(redak));
        }
        return rezultat;
    }

    // ---------- Transakcije ----------

    /**
     * Zabilježba posudbe je JEDNA logička cjelina od dva koraka:
     * (1) upis posudbe, (2) označavanje publikacije nedostupnom.
     * Ili uspiju oba ili se poništava sve (rollback).
     *
     * @param posudba posudba koja se upisuje
     * @throws PublikacijaNedostupnaException ako je netko drugi u međuvremenu već posudio publikaciju
     * @throws PristupBaziException           ako baza javi grešku
     */
    public void zabiljeziPosudbu(Posudba posudba)
            throws PristupBaziException, PublikacijaNedostupnaException {
        try (Connection veza = baza.otvori()) {
            veza.setAutoCommit(false); // od sada ništa nije trajno dok ne pozovemo commit
            try {
                save(veza, posudba); // korak 1
                boolean uspjelo = publikacije.promijeniDostupnost( // korak 2
                        veza, posudba.getPublikacija().getId(), true, false);
                if (!uspjelo) {
                    throw new PublikacijaNedostupnaException("Publikacija '"
                            + posudba.getPublikacija().getNaslov() + "' nije dostupna u bazi.");
                }
                veza.commit();
            } catch (SQLException | PristupBaziException | PublikacijaNedostupnaException
                     | RuntimeException e) {
                ponisti(veza, e);
                throw e;
            }
        } catch (SQLException e) {
            throw greska("Zabilježba posudbe nije uspjela", e);
        }
    }

    /**
     * Zabilježba vraćanja, također u jednoj transakciji:
     * (1) upis datuma vraćanja, (2) označavanje publikacije dostupnom.
     *
     * @param posudba vraćena posudba
     * @throws PristupBaziException ako baza javi grešku (tada se ništa ne mijenja)
     */
    public void zabiljeziVracanje(Posudba posudba) throws PristupBaziException {
        if (!posudba.isVracena()) {
            throw new NeispravanUnosException("Posudba još nije vraćena.");
        }
        try (Connection veza = baza.otvori()) {
            veza.setAutoCommit(false);
            try {
                save(veza, posudba); // korak 1
                boolean uspjelo = publikacije.promijeniDostupnost( // korak 2
                        veza, posudba.getPublikacija().getId(), false, true);
                if (!uspjelo) {
                    throw new PristupBaziException("Stanje u bazi nije usklađeno: publikacija '"
                            + posudba.getPublikacija().getNaslov() + "' nije bila označena kao posuđena.", null);
                }
                veza.commit();
            } catch (SQLException | PristupBaziException | RuntimeException e) {
                ponisti(veza, e);
                throw e;
            }
        } catch (SQLException e) {
            throw greska("Zabilježba vraćanja nije uspjela", e);
        }
    }

    // ---------- Metode za rad unutar tuđe veze ----------

    /**
     * Sprema posudbu (umetanje ili izmjena) unutar tuđe veze.
     *
     * @param veza otvorena veza; transakciju vodi pozivatelj (metoda je ne zatvara)
     * @param posudba posudba za spremanje
     * @return spremljena posudba
     * @throws PristupBaziException ako spremanje ne uspije
     */
    public Posudba save(Connection veza, Posudba posudba) throws PristupBaziException {
        try (PreparedStatement izjava = veza.prepareStatement(UPSERT)) {
            popuni(izjava, posudba);
            izjava.executeUpdate();
            return posudba;
        } catch (SQLException e) {
            throw greska("Spremanje posudbe " + posudba.getId() + " nije uspjelo", e);
        }
    }

    /**
     * Sprema više posudbi grupnim izvršavanjem unutar tuđe veze.
     *
     * @param veza otvorena veza; transakciju vodi pozivatelj (metoda je ne zatvara)
     * @param posudbe posudbe za spremanje
     * @return broj spremljenih posudbi
     * @throws PristupBaziException ako spremanje ne uspije
     */
    public int saveAll(Connection veza, Collection<? extends Posudba> posudbe) throws PristupBaziException {
        try (PreparedStatement izjava = veza.prepareStatement(UPSERT)) {
            for (Posudba posudba : posudbe) {
                popuni(izjava, posudba);
                izjava.addBatch();
            }
            izjava.executeBatch();
            return posudbe.size();
        } catch (SQLException e) {
            throw greska("Skupno spremanje posudbi nije uspjelo", e);
        }
    }

    // ---------- Mapiranje ----------

    private void popuni(PreparedStatement izjava, Posudba posudba) throws SQLException {
        izjava.setInt(1, posudba.getId());
        izjava.setInt(2, posudba.getPublikacija().getId());
        izjava.setInt(3, posudba.getClan().getId());
        izjava.setString(4, posudba.getDatumPosudbe().toString());
        izjava.setString(5, posudba.getRok().toString());
        if (posudba.getDatumVracanja() == null) {
            izjava.setNull(6, Types.VARCHAR);
        } else {
            izjava.setString(6, posudba.getDatumVracanja().toString());
        }
    }

    /** Izvršava upit i vraća sirove retke. Parametri su cijeli brojevi (id-evi). */
    private List<Redak> redci(String sql, Object... parametri) throws PristupBaziException {
        try (Connection veza = baza.otvori();
             PreparedStatement izjava = veza.prepareStatement(sql)) {
            for (int i = 0; i < parametri.length; i++) {
                izjava.setInt(i + 1, (Integer) parametri[i]);
            }
            List<Redak> lista = new ArrayList<>();
            try (ResultSet rs = izjava.executeQuery()) {
                while (rs.next()) {
                    lista.add(procitajRedak(rs));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw greska("Čitanje posudbi nije uspjelo", e);
        }
    }

    private Redak procitajRedak(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        try {
            String vracanje = rs.getString("datum_vracanja");
            return new Redak(id, rs.getInt("publikacija_id"), rs.getInt("clan_id"),
                    LocalDate.parse(rs.getString("datum_posudbe")),
                    LocalDate.parse(rs.getString("rok")),
                    vracanje == null ? null : LocalDate.parse(vracanje));
        } catch (DateTimeException e) {
            throw new SQLException("Neispravan datum u zapisu posudbe " + id + ": " + e.getMessage(), e);
        }
    }

    /** Dohvaća povezanu publikaciju i člana pa sastavlja objekt. */
    private Posudba uPosudbu(Redak redak) throws PristupBaziException {
        Publikacija p = publikacije.findById(redak.publikacijaId()).orElseThrow(() ->
                new PristupBaziException("Posudba " + redak.id() + " upućuje na nepostojeću publikaciju.", null));
        Clan c = clanovi.findById(redak.clanId()).orElseThrow(() ->
                new PristupBaziException("Posudba " + redak.id() + " upućuje na nepostojećeg člana.", null));
        return sastavi(redak, p, c);
    }

    private Posudba sastavi(Redak redak, Publikacija p, Clan c) throws PristupBaziException {
        try {
            return new Posudba(redak.id(), p, c, redak.datumPosudbe(), redak.rok(), redak.datumVracanja());
        } catch (NeispravanUnosException e) {
            throw new PristupBaziException("Neispravan zapis posudbe " + redak.id() + ": " + e.getMessage(), e);
        }
    }
}