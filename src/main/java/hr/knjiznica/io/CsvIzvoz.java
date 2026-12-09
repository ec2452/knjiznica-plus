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
 *
 * <p><b>Višenitnost:</b> klasa nema stanja pa je sigurna za istodobno korištenje; poziva se iz pozadinske niti.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class CsvIzvoz {

    /** Zaglavlje CSV datoteke: nazivi svih jedanaest stupaca, odvojeni točkom-zarezom. */
    public static final String ZAGLAVLJE =
            "vrsta;naslov;godina;autor;isbn;brojStranica;zanr;brojIzdanja;mjesec;trajanje;redatelj";

    /** Broj polja u svakom retku (jednak broju stupaca u zaglavlju). */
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

    /** Pretvara publikaciju u polja retka. Sealed hijerarhija: nije potrebna default grana. */
    private static List<String> uPolja(Publikacija p) {
        String[] polja = new String[BROJ_POLJA];
        Arrays.fill(polja, "");
        polja[1] = p.getNaslov();
        polja[2] = String.valueOf(p.getGodinaIzdanja());

        switch (p) {
            case Knjiga k -> {
                polja[0] = "KNJIGA";
                polja[3] = k.getAutor();
                polja[4] = k.getIsbn();
                polja[5] = String.valueOf(k.getBrojStranica());
                polja[6] = k.getZanr();
            }
            case Casopis c -> {
                polja[0] = "CASOPIS";
                polja[7] = String.valueOf(c.getBrojIzdanja());
                polja[8] = String.valueOf(c.getMjesecIzdanja());
            }
            case DVD d -> {
                polja[0] = "DVD";
                polja[9] = String.valueOf(d.getTrajanjeMinuta());
                polja[10] = d.getRedatelj();
            }
        }
        return Arrays.asList(polja);
    }
}