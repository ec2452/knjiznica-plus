package hr.knjiznica.util;

import hr.knjiznica.io.CsvIzvoz;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Stvara veliku CSV datoteku (u formatu koji čita CsvUvoz) za isprobavanje uvoza u pozadini.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class TestniPodaci {

    private TestniPodaci() {
    }

    /**
     * Zapisuje CSV sa zadanim brojem knjiga. Svaka ima jedinstven ISBN.
     *
     * @param putanja     odredišna datoteka
     * @param brojKnjiga  koliko knjiga zapisati
     * @throws java.io.IOException ako zapisivanje ne uspije
     */
    public static void napraviCsv(Path putanja, int brojKnjiga) throws IOException {
        try (Writer w = Files.newBufferedWriter(putanja, StandardCharsets.UTF_8)) {
            w.write(CsvIzvoz.ZAGLAVLJE + "\n");
            for (int i = 1; i <= brojKnjiga; i++) {
                // vrsta;naslov;godina;autor;isbn;brojStranica;zanr;brojIzdanja;mjesec;trajanje;redatelj
                w.write("KNJIGA;Testna knjiga " + i + ";" + (1950 + i % 70)
                        + ";Autor " + (i % 50) + ";isbn-" + i + ";" + (100 + i % 400)
                        + ";Roman;;;;\n");
            }
        }
    }
}