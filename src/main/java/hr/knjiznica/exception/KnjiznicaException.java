package hr.knjiznica.exception;

/**
 * Zajednička osnova svih provjerenih iznimki aplikacije.
 * Hvatanjem ove iznimke hvata se svaka poslovna greška knjižnice.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class KnjiznicaException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Stvara iznimku s porukom.
     *
     * @param poruka opis problema
     */
    public KnjiznicaException(String poruka) {
        super(poruka);
    }

    /**
     * Stvara iznimku koja čuva izvorni uzrok.
     *
     * @param poruka opis problema
     * @param uzrok izvorna iznimka
     */
    public KnjiznicaException(String poruka, Throwable uzrok) {
        super(poruka, uzrok);
    }
}