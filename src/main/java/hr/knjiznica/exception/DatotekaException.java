package hr.knjiznica.exception;

/**
 * Baca se kad rad s datotekom ne uspije (ne postoji, nema prava, loš format...).
 * Provjerena je jer je očekivana situacija od koje se korisnik može oporaviti.
 */
public class DatotekaException extends KnjiznicaException {

    private static final long serialVersionUID = 1L;

    public DatotekaException(String poruka) {
        super(poruka);
    }

    public DatotekaException(String poruka, Throwable uzrok) {
        super(poruka, uzrok);
    }
}