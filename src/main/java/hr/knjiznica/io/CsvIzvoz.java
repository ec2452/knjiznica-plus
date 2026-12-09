package hr.knjiznica.io;

import hr.knjiznica.exception.DatotekaException;
import hr.knjiznica.model.Casopis;
import hr.knjiznica.model.DVD;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.Publikacija;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/**
 * Izvoz kataloga u CSV. Isti format čita {@link CsvUvoz}, pa se izvezeno može ponovno uvesti.
 *
 * <p>Jedan redak = jedna publikacija. Stupci koji se ne odnose na vrstu ostaju prazni.
 */
public final class CsvIzvoz {

    public static final String ZAGLAVLJE =
            "vrsta;naslov;godina;autor;isbn;brojStranica;zanr;brojIzdanja;mjesec;trajanje;redatelj";

    public static final int BROJ_POLJA = 11;

    private CsvIzvoz() {
    }

    /**
     * Zapisuje publikacije u CSV datoteku (UTF-8). Postojeća datoteka se prepisuje.
     *
     * @param datoteka    odredišna datoteka
     * @param publikacije što se izvozi
     * @return broj zapisanih redaka s podacima
     * @throws DatotekaException ako zapisivanje ne uspije
     */
    public static int izvezi(Path datoteka, List<? extends Publikacija> publikacije)
            throws DatotekaException {
        if (datoteka == null) {
            throw new DatotekaException("Putanja datoteke nije zadana.");
        }
        try {
            IoGreske.osigurajMapu(datoteka);
            try (BufferedWriter pisac = Files.newBufferedWriter(datoteka, StandardCharsets.UTF_8)) {
                pisac.write(ZAGLAVLJE);
                pisac.newLine();
                for (Publikacija p : publikacije) {
                    pisac.write(CsvPomocnik.spoji(uPolja(p)));
                    pisac.newLine();
                }
            }
        } catch (IOException e) {
            throw IoGreske.pretvori(e, datoteka, "Izvoz kataloga");
        }
        return publikacije.size();
    }

    private static List<String> uPolja(Publikacija p) {
        String[] polja = new String[BROJ_POLJA];
        Arrays.fill(polja, "");
        polja[1] = p.getNaslov();
        polja[2] = String.valueOf(p.getGodinaIzdanja());

        if (p instanceof Knjiga k) {
            polja[0] = "KNJIGA";
            polja[3] = k.getAutor();
            polja[4] = k.getIsbn();
            polja[5] = String.valueOf(k.getBrojStranica());
            polja[6] = k.getZanr();
        } else if (p instanceof Casopis c) {
            polja[0] = "CASOPIS";
            polja[7] = String.valueOf(c.getBrojIzdanja());
            polja[8] = String.valueOf(c.getMjesecIzdanja());
        } else if (p instanceof DVD d) {
            polja[0] = "DVD";
            polja[9] = String.valueOf(d.getTrajanjeMinuta());
            polja[10] = d.getRedatelj();
        } else {
            throw new IllegalArgumentException(
                    "Nepoznata vrsta publikacije: " + p.getClass().getSimpleName());
        }
        return Arrays.asList(polja);
    }
}