package hr.knjiznica.exception;

/**
 * Omotač za greške baze podataka. Čuva izvornu iznimku (uzrok),
 * da se ne izgubi informacija o tome što je stvarno pošlo po zlu.
 */
public class PristupBaziException extends KnjiznicaException {

    private static final long serialVersionUID = 1L;

    public PristupBaziException(String poruka, Throwable uzrok) {
        super(poruka, uzrok);
    }
}