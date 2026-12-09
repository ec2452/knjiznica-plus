package hr.knjiznica.exception;

/**
 * Baca se kad rad s datotekom ne uspije (ne postoji, nema prava, loš format...).
 * Provjerena je jer je očekivana situacija od koje se korisnik može oporaviti.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class DatotekaException extends KnjiznicaException {

    private static final long serialVersionUID = 1L;

    /**
     * Stvara iznimku s porukom.
     *
     * @param poruka opis problema, razumljiv korisniku
     */
    public DatotekaException(String poruka) {
        super(poruka);
    }

    /**
     * Stvara iznimku koja čuva izvorni uzrok.
     *
     * @param poruka opis problema, razumljiv korisniku
     * @param uzrok izvorna iznimka (npr. {@code IOException})
     */
    public DatotekaException(String poruka, Throwable uzrok) {
        super(poruka, uzrok);
    }
}