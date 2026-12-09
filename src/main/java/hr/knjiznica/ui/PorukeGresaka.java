package hr.knjiznica.ui;

import hr.knjiznica.exception.DatotekaException;
import hr.knjiznica.exception.KnjiznicaException;
import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PristupBaziException;

import java.util.concurrent.CancellationException;

/** Pretvara iznimke u poruke razumljive korisniku (bez tehničkog traga). */
public final class PorukeGresaka {

    private PorukeGresaka() {
    }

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