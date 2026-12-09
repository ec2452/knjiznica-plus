package hr.knjiznica.io;

import hr.knjiznica.exception.DatotekaException;
import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.model.Casopis;
import hr.knjiznica.model.DVD;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.Publikacija;
import hr.knjiznica.service.KatalogServis;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;

/**
 * Uvoz kataloga iz CSV-a.
 *
 * <p>Redak s greškom se preskače i prijavljuje u rezultatu, a uvoz se nastavlja.
 * Cijeli uvoz pada samo kad se datoteka uopće ne može pročitati.
 *
 * <p><b>Višenitnost:</b> klasa nema stanja pa je sigurna za istodobno korištenje; ne smije se
 * zvati s JavaFX niti za velike datoteke (vidi {@code UvozKatalogaZadatak}).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class CsvUvoz {

    /**
     * Ishod uvoza.
     *
     * @param uvezeno broj uspješno uvezenih redaka
     * @param greske  poruke o preskočenim retcima (s brojem retka)
     */
    public record RezultatUvoza(int uvezeno, List<String> greske) {
        /**
         * Provjerava je li neki redak preskočen zbog greške.
         *
         * @return {@code true} ako postoji barem jedna poruka o grešci
         */
        public boolean imaGresaka() {
            return !greske.isEmpty();
        }
    }

    /** Javlja napredak uvoza. Poziva se iz niti koja radi uvoz (ne iz JavaFX niti). */
    @FunctionalInterface
    public interface NapredakListener {
        /**
         * Javlja napredak uvoza.
         *
         * @param obradeno koliko je redaka obrađeno
         * @param ukupno koliko redaka ukupno ima
         */
        void napredak(long obradeno, long ukupno);
    }

    /** Svakih koliko redaka se javlja napredak. */
    private static final int KORAK_NAPRETKA = 100;

    private CsvUvoz() {
    }

    /**
     * Čita CSV (UTF-8) i dodaje publikacije u katalog.
     *
     * @param datoteka CSV datoteka za uvoz
     * @param katalog katalog u koji se dodaju publikacije
     * @return broj uvezenih redaka i poruke o preskočenim retcima
     * @throws DatotekaException ako datoteka ne postoji, nije čitljiva, prazna je
     *                           ili nije u UTF-8 kodiranju
     */
    public static RezultatUvoza uvezi(Path datoteka, KatalogServis katalog)
            throws DatotekaException {
        return uvezi(datoteka, katalog, (obradeno, ukupno) -> { });
    }

    /**
     * Isto kao {@link #uvezi(Path, KatalogServis)}, ali javlja napredak i može se otkazati.
     *
     * <p>Otkazivanje: ako je nit koja uvozi prekinuta ({@code interrupt()}), uvoz baca
     * {@link CancellationException}. Provjera se radi svakih 100 redaka.
     *
     * @param listener prima (obrađeno redaka, ukupno redaka)
     * @param datoteka CSV datoteka za uvoz
     * @param katalog katalog u koji se dodaju publikacije
     * @return broj uvezenih redaka i poruke o preskočenim retcima
     * @throws CancellationException ako je uvoz otkazan
     * @throws DatotekaException ako datoteka ne postoji, nije čitljiva, prazna je ili nije u UTF-8
     */
    public static RezultatUvoza uvezi(Path datoteka, KatalogServis katalog,
                                      NapredakListener listener) throws DatotekaException {
        IoGreske.provjeriZaCitanje(datoteka);
        long ukupno = prebrojiRetke(datoteka);
        long obradeno = 0;

        int uvezeno = 0;
        List<String> greske = new ArrayList<>();

        try (BufferedReader citac = Files.newBufferedReader(datoteka, StandardCharsets.UTF_8)) {
            String redak = citac.readLine();
            if (redak == null) {
                throw new DatotekaException("Datoteka je prazna: " + datoteka);
            }
            if (redak.startsWith("\uFEFF")) { // Excel ponekad na početak dodaje BOM oznaku
                redak = redak.substring(1);
            }
            int brojRetka = 1;
            if (jeZaglavlje(redak)) {
                redak = citac.readLine();
                brojRetka++;
            }

            while (redak != null) {
                if (!redak.isBlank()) {
                    try {
                        katalog.dodaj(uPublikaciju(redak));
                        uvezeno++;
                    } catch (NeispravanUnosException e) {
                        greske.add("Redak " + brojRetka + ": " + e.getMessage());
                    }
                }
                redak = citac.readLine();
                brojRetka++;
                obradeno++;
                if (obradeno % KORAK_NAPRETKA == 0) {
                    provjeriPrekid();
                    listener.napredak(obradeno, ukupno);
                }
            }
            listener.napredak(ukupno, ukupno);
        } catch (IOException e) {
            throw IoGreske.pretvori(e, datoteka, "Uvoz kataloga");
        }
        return new RezultatUvoza(uvezeno, List.copyOf(greske));
    }

    private static long prebrojiRetke(Path datoteka) throws DatotekaException {
        try (var linije = Files.lines(datoteka, StandardCharsets.UTF_8)) {
            return linije.count();
        } catch (IOException | java.io.UncheckedIOException e) {
            // Pravu grešku (npr. kriva kodna stranica) prijavit će glavna petlja uvoza.
            return 0;
        }
    }

    private static void provjeriPrekid() {
        if (Thread.currentThread().isInterrupted()) {
            throw new CancellationException("Uvoz je otkazan.");
        }
    }

    private static boolean jeZaglavlje(String redak) {
        return redak.toLowerCase().startsWith("vrsta" + CsvPomocnik.RAZDVOJNIK);
    }

    private static Publikacija uPublikaciju(String redak) {
        List<String> p = CsvPomocnik.podijeli(redak);
        if (p.size() != CsvIzvoz.BROJ_POLJA) {
            throw new NeispravanUnosException("Očekivano " + CsvIzvoz.BROJ_POLJA
                    + " polja, a pronađeno " + p.size() + ".");
        }

        String vrsta = p.get(0).trim().toUpperCase();
        String naslov = p.get(1);
        int godina = broj(p.get(2), "godina");

        return switch (vrsta) {
            case "KNJIGA" -> new Knjiga(naslov, godina, p.get(3), p.get(4),
                    broj(p.get(5), "broj stranica"), p.get(6));
            case "CASOPIS" -> new Casopis(naslov, godina,
                    broj(p.get(7), "broj izdanja"), broj(p.get(8), "mjesec"));
            case "DVD" -> new DVD(naslov, godina,
                    broj(p.get(9), "trajanje"), p.get(10));
            default -> throw new NeispravanUnosException("Nepoznata vrsta '" + p.get(0) + "'.");
        };
    }

    private static int broj(String tekst, String nazivPolja) {
        try {
            return Integer.parseInt(tekst.trim());
        } catch (NumberFormatException e) {
            throw new NeispravanUnosException(
                    "Polje '" + nazivPolja + "' nije cijeli broj: '" + tekst + "'.", e);
        }
    }
}