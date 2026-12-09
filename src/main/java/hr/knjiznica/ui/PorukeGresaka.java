package hr.knjiznica.ui;

import hr.knjiznica.exception.DatotekaException;
import hr.knjiznica.exception.KnjiznicaException;
import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PristupBaziException;

import java.util.concurrent.CancellationException;

/**
 * Pretvara iznimke u poruke razumljive korisniku (bez tehničkog traga).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class PorukeGresaka {

    private PorukeGresaka() {
    }

    /**
     * Pretvara iznimku u poruku razumljivu korisniku (bez tehničkih detalja).
     *
     * @param e iznimka koja se prikazuje
     * @return poruka za dijalog
     */
    public static String uPoruku(Throwable e) {
        if (e instanceof PristupBaziException) {
            return "Došlo je do problema s bazom podataka. Zadnja radnja možda nije spremljena.";
        }
        if (e instanceof DatotekaException || e instanceof KnjiznicaException
                || e instanceof NeispravanUnosException) {
            return e.getMessage();
        }
        if (e instanceof CancellationException) {
            return "Radnja je otkazana.";
        }
        return "Dogodila se neočekivana greška. Pokušajte ponovno.";
    }
}