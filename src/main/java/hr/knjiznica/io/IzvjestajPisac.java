package hr.knjiznica.io;

import hr.knjiznica.exception.DatotekaException;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.service.PosudbaServis;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Piše tekstualni izvještaj o posudbama. Naziv datoteke sadrži današnji datum,
 * npr. {@code izvjestaj_posudbe_2026-12-05.txt}.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class IzvjestajPisac {

    private static final Locale HR = Locale.forLanguageTag("hr-HR");
    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final String CRTA = "-".repeat(94);

    private IzvjestajPisac() {
    }

    /**
     * Naziv datoteke za zadani datum.
     *
     * @param datum datum izvještaja
     * @return naziv oblika {@code izvjestaj_posudbe_GGGG-MM-DD.txt}
     */
    public static String imeDatoteke(LocalDate datum) {
        return "izvjestaj_posudbe_" + datum + ".txt";
    }

    /**
     * Zapisuje izvještaj u zadanu mapu.
     *
     * @param mapa    mapa u kojoj nastaje datoteka (stvara se ako ne postoji)
     * @param posudbe servis iz kojeg se čitaju podaci
     * @return putanja napisane datoteke
     * @throws DatotekaException ako zapisivanje ne uspije
     */
    public static Path napisi(Path mapa, PosudbaServis posudbe) throws DatotekaException {
        if (mapa == null) {
            throw new DatotekaException("Mapa za izvještaj nije zadana.");
        }
        Path datoteka = mapa.resolve(imeDatoteke(LocalDate.now())); // Path.resolve, bez ručnog spajanja
        try {
            IoGreske.osigurajMapu(datoteka);
            try (BufferedWriter pisac = Files.newBufferedWriter(datoteka, StandardCharsets.UTF_8)) {
                napisiSadrzaj(pisac, posudbe);
            }
        } catch (IOException e) {
            throw IoGreske.pretvori(e, datoteka, "Pisanje izvještaja");
        }
        return datoteka;
    }

    private static void napisiSadrzaj(BufferedWriter w, PosudbaServis posudbe) throws IOException {
        List<Posudba> aktivne = posudbe.sveAktivnePosudbe();
        List<Posudba> kasne = posudbe.posudbeUKasnjenju();

        red(w, "IZVJEŠTAJ O POSUDBAMA");
        red(w, "Datum izvještaja: %s", LocalDate.now().format(DATUM));
        red(w, "");

        red(w, "AKTIVNE POSUDBE (%d)", aktivne.size());
        napisiTablicu(w, aktivne);
        red(w, "");

        red(w, "POSUDBE U KAŠNJENJU (%d)", kasne.size());
        napisiTablicu(w, kasne);
        double ukupno = kasne.stream().mapToDouble(Posudba::iznosZakasnine).sum();
        red(w, "Ukupna zakasnina: %.2f EUR", ukupno);
        red(w, "");

        red(w, "SAŽETAK");
        red(w, "Prosječan broj dana posudbe (vraćene): %.1f", posudbe.prosjecanBrojDanaPosudbe());
        red(w, "Najposuđivaniji naslovi:");
        List<Map.Entry<String, Long>> top = posudbe.topNajposudivanijih(3);
        if (top.isEmpty()) {
            red(w, "  (nema podataka)");
        }
        for (Map.Entry<String, Long> unos : top) {
            red(w, "  %s: %d", unos.getKey(), unos.getValue());
        }
    }

    private static void napisiTablicu(BufferedWriter w, List<Posudba> popis) throws IOException {
        red(w, CRTA);
        red(w, "%-4s %-28s %-20s %-10s %-10s %9s %10s",
                "ID", "Naslov", "Član", "Posuđeno", "Rok", "Kašnjenje", "Zakasnina");
        red(w, CRTA);
        if (popis.isEmpty()) {
            red(w, "(nema)");
            return;
        }
        for (Posudba p : popis) {
            red(w, "%-4d %-28.28s %-20.20s %-10s %-10s %9d %10.2f",
                    p.getId(), p.getPublikacija().getNaslov(), p.getClan().getPunoIme(),
                    p.getDatumPosudbe(), p.getRok(), p.brojDanaKasnjenja(), p.iznosZakasnine());
        }
    }

    /** Piše jedan redak; format se primjenjuje samo kad ima argumenata. */
    private static void red(BufferedWriter w, String format, Object... argumenti) throws IOException {
        w.write(argumenti.length == 0 ? format : String.format(HR, format, argumenti));
        w.newLine();
    }
}