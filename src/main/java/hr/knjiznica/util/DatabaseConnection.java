package hr.knjiznica.util;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PristupBaziException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * Jedino mjesto koje zna kako se otvara veza prema bazi i kako izgleda shema.
 *
 * <p>Ovo je mala pomoćna klasa, a ne singleton: svaki objekt drži svoj URL, pa testovi
 * mogu koristiti zasebnu privremenu bazu. Aplikacija jednostavno napravi jedan objekt
 * i dijeli ga među repozitorijima.
 *
 * <p>Svaka operacija otvara svoju vezu i zatvara je (try-with-resources). SQLite je
 * datoteka, pa je otvaranje veze jeftino.
 *
 * <p><b>Višenitnost:</b> objekt je nepromjenjiv (samo URL), a svaka veza je zasebna,
 * pa je siguran za istodobno korištenje iz više niti.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class DatabaseConnection {

    /** Shema se stvara samo ako tablice ne postoje (IF NOT EXISTS), pa je poziv uvijek siguran. */
    private static final List<String> SHEMA = List.of(
            """
            CREATE TABLE IF NOT EXISTS publikacija (
                id            INTEGER PRIMARY KEY,
                vrsta         TEXT    NOT NULL CHECK (vrsta IN ('KNJIGA', 'CASOPIS', 'DVD')),
                naslov        TEXT    NOT NULL CHECK (length(trim(naslov)) > 0),
                godina        INTEGER NOT NULL CHECK (godina >= 1000),
                dostupna      INTEGER NOT NULL DEFAULT 1 CHECK (dostupna IN (0, 1)),
                autor         TEXT,
                isbn          TEXT UNIQUE,
                broj_stranica INTEGER,
                zanr          TEXT,
                broj_izdanja  INTEGER,
                mjesec        INTEGER,
                trajanje      INTEGER,
                redatelj      TEXT,
                CHECK (vrsta <> 'KNJIGA' OR (autor IS NOT NULL AND isbn IS NOT NULL
                                             AND broj_stranica IS NOT NULL AND zanr IS NOT NULL)),
                CHECK (vrsta <> 'CASOPIS' OR (broj_izdanja IS NOT NULL AND mjesec IS NOT NULL)),
                CHECK (vrsta <> 'DVD' OR (trajanje IS NOT NULL AND redatelj IS NOT NULL))
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS clan (
                id               INTEGER PRIMARY KEY,
                ime              TEXT NOT NULL CHECK (length(trim(ime)) > 0),
                prezime          TEXT NOT NULL CHECK (length(trim(prezime)) > 0),
                email            TEXT NOT NULL UNIQUE COLLATE NOCASE,
                vrsta            TEXT NOT NULL CHECK (vrsta IN ('STUDENT', 'UMIROVLJENIK', 'REDOVNI')),
                datum_uclanjenja TEXT NOT NULL
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS posudba (
                id             INTEGER PRIMARY KEY,
                publikacija_id INTEGER NOT NULL REFERENCES publikacija (id),
                clan_id        INTEGER NOT NULL REFERENCES clan (id),
                datum_posudbe  TEXT    NOT NULL,
                rok            TEXT    NOT NULL,
                datum_vracanja TEXT,
                CHECK (datum_vracanja IS NULL OR datum_vracanja >= datum_posudbe)
            )
            """,
            "CREATE INDEX IF NOT EXISTS idx_posudba_clan ON posudba (clan_id)",
            "CREATE INDEX IF NOT EXISTS idx_posudba_publikacija ON posudba (publikacija_id)"
    );

    private final String url;

    /**
     * Stvara objekt koji otvara veze prema zadanoj bazi.
     *
     * @param url JDBC URL, npr. {@code jdbc:sqlite:knjiznica.db} (vrijednost iz Postavke)
     * @throws NeispravanUnosException ako je URL {@code null} ili prazan
     */
    public DatabaseConnection(String url) {
        if (url == null || url.isBlank()) {
            throw new NeispravanUnosException("URL baze ne smije biti prazan.");
        }
        this.url = url.trim();
    }

    /**
     * Priprema vezu za bazu u zadanoj datoteci; mapa se stvara ako ne postoji.
     *
     * @param datoteka datoteka baze (stvara se pri prvom otvaranju)
     * @return objekt koji otvara veze prema toj datoteci
     * @throws PristupBaziException ako se mapa ne može stvoriti
     */
    public static DatabaseConnection zaDatoteku(Path datoteka) throws PristupBaziException {
        Path apsolutna = datoteka.toAbsolutePath();
        try {
            Path roditelj = apsolutna.getParent();
            if (roditelj != null) {
                Files.createDirectories(roditelj);
            }
        } catch (IOException e) {
            throw new PristupBaziException("Ne mogu pripremiti mapu za bazu: " + apsolutna, e);
        }
        return new DatabaseConnection("jdbc:sqlite:" + apsolutna);
    }

    /**
     * Vraća JDBC adresu baze.
     *
     * @return adresa baze
     */
    public String getUrl() {
        return url;
    }

    /**
     * Otvara novu vezu. Pozivatelj je MORA zatvoriti (try-with-resources).
     *
     * <p>SQLite po zadanome NE provjerava strane ključeve, pa ih moramo uključiti
     * na svakoj novoj vezi.
     *
     * @return nova veza s uključenim stranim ključevima
     * @throws PristupBaziException ako se veza ne može otvoriti
     */
    public Connection otvori() throws PristupBaziException {
        Connection veza = null;
        try {
            veza = DriverManager.getConnection(url);
            try (Statement izjava = veza.createStatement()) {
                izjava.execute("PRAGMA foreign_keys = ON");
            }
            return veza;
        } catch (SQLException e) {
            if (veza != null) {
                try {
                    veza.close();
                } catch (SQLException zatvaranje) {
                    e.addSuppressed(zatvaranje);
                }
            }
            throw new PristupBaziException("Ne mogu otvoriti vezu s bazom (" + url + "): " + e.getMessage(), e);
        }
    }

    /**
     * Stvara tablice ako ne postoje. Siguran je za svako pokretanje programa.
     *
     * @throws PristupBaziException ako stvaranje tablica ne uspije
     */
    public void inicijaliziraj() throws PristupBaziException {
        try (Connection veza = otvori(); Statement izjava = veza.createStatement()) {
            for (String naredba : SHEMA) {
                izjava.execute(naredba);
            }
        } catch (SQLException e) {
            throw new PristupBaziException("Stvaranje tablica nije uspjelo: " + e.getMessage(), e);
        }
    }
}