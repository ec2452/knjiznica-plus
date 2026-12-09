package hr.knjiznica.io;

import hr.knjiznica.exception.DatotekaException;
import hr.knjiznica.service.PosudbaServis;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Postavke aplikacije iz konfiguracijske datoteke (format .properties).
 * Ako datoteka ne postoji, koriste se zadane vrijednosti.
 */
public final class Postavke {

    public static final String KLJUC_LIMIT = "limit.posudbi";
    public static final String KLJUC_URL_BAZE = "baza.url";
    public static final String KLJUC_MAPA = "mapa.izvjestaja";

    private static final String ZADANI_URL_BAZE = "jdbc:sqlite:knjiznica.db";
    private static final String ZADANA_MAPA = "podaci";

    private final int limitPosudbi;
    private final String urlBaze;
    private final Path mapaIzvjestaja;

    private Postavke(int limitPosudbi, String urlBaze, Path mapaIzvjestaja) {
        this.limitPosudbi = limitPosudbi;
        this.urlBaze = urlBaze;
        this.mapaIzvjestaja = mapaIzvjestaja;
    }

    public static Postavke zadane() {
        return new Postavke(PosudbaServis.MAX_POSUDBI, ZADANI_URL_BAZE, Path.of(ZADANA_MAPA));
    }

    /**
     * Čita postavke. Nedostajući ključevi dobivaju zadane vrijednosti,
     * a neispravne vrijednosti bacaju iznimku.
     *
     * @throws DatotekaException ako se datoteka ne može pročitati ili ima neispravnu vrijednost
     */
    public static Postavke ucitaj(Path datoteka) throws DatotekaException {
        if (datoteka == null || !Files.exists(datoteka)) {
            return zadane();
        }
        Properties svojstva = new Properties();
        try (BufferedReader citac = Files.newBufferedReader(datoteka, StandardCharsets.UTF_8)) {
            svojstva.load(citac);
        } catch (IOException e) {
            throw IoGreske.pretvori(e, datoteka, "Čitanje postavki");
        } catch (IllegalArgumentException e) {
            throw new DatotekaException("Postavke sadrže neispravan znak: " + datoteka, e);
        }

        int limit = PosudbaServis.MAX_POSUDBI;
        String tekstLimita = svojstva.getProperty(KLJUC_LIMIT);
        if (tekstLimita != null) {
            try {
                limit = Integer.parseInt(tekstLimita.trim());
            } catch (NumberFormatException e) {
                throw new DatotekaException("Postavka '" + KLJUC_LIMIT
                        + "' mora biti cijeli broj, a piše '" + tekstLimita + "'.", e);
            }
            if (limit < 1) {
                throw new DatotekaException("Postavka '" + KLJUC_LIMIT + "' mora biti barem 1.");
            }
        }
        String url = svojstva.getProperty(KLJUC_URL_BAZE, ZADANI_URL_BAZE).trim();
        Path mapa = Path.of(svojstva.getProperty(KLJUC_MAPA, ZADANA_MAPA).trim());
        return new Postavke(limit, url, mapa);
    }

    /** Stvara datoteku sa zadanim vrijednostima, kao predložak koji korisnik može mijenjati. */
    public static void spremiZadane(Path datoteka) throws DatotekaException {
        try {
            IoGreske.osigurajMapu(datoteka);
            try (BufferedWriter pisac = Files.newBufferedWriter(datoteka, StandardCharsets.UTF_8)) {
                pisac.write("# Postavke aplikacije Knjižnica+");
                pisac.newLine();
                pisac.write(KLJUC_LIMIT + "=" + PosudbaServis.MAX_POSUDBI);
                pisac.newLine();
                pisac.write(KLJUC_URL_BAZE + "=" + ZADANI_URL_BAZE);
                pisac.newLine();
                pisac.write(KLJUC_MAPA + "=" + ZADANA_MAPA);
                pisac.newLine();
            }
        } catch (IOException e) {
            throw IoGreske.pretvori(e, datoteka, "Spremanje postavki");
        }
    }

    public int getLimitPosudbi() {
        return limitPosudbi;
    }

    public String getUrlBaze() {
        return urlBaze;
    }

    public Path getMapaIzvjestaja() {
        return mapaIzvjestaja;
    }

    @Override
    public String toString() {
        return "Postavke[limit=" + limitPosudbi + ", baza=" + urlBaze + ", izvjestaji=" + mapaIzvjestaja + "]";
    }
}