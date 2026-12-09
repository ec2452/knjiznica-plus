package hr.knjiznica.exception;

/**
 * Zajednička osnova svih provjerenih iznimki aplikacije.
 * Hvatanjem ove iznimke hvata se svaka poslovna greška knjižnice.
 */
public class KnjiznicaException extends Exception {

    private static final long serialVersionUID = 1L;

    public KnjiznicaException(String poruka) {
        super(poruka);
    }

    public KnjiznicaException(String poruka, Throwable uzrok) {
        super(poruka, uzrok);
    }
}