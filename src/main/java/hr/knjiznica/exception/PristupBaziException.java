package hr.knjiznica.exception;

/**
 * Omotač za greške baze podataka. Čuva izvornu iznimku (uzrok),
 * da se ne izgubi informacija o tome što je stvarno pošlo po zlu.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class PristupBaziException extends KnjiznicaException {

    private static final long serialVersionUID = 1L;

    /**
     * Stvara iznimku koja čuva izvornu grešku baze.
     *
     * @param poruka opis problema
     * @param uzrok izvorna iznimka (obično {@code SQLException})
     */
    public PristupBaziException(String poruka, Throwable uzrok) {
        super(poruka, uzrok);
    }
}