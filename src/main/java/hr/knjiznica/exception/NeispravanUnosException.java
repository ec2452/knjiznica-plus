package hr.knjiznica.exception;

/**
 * Baca se za neispravan unos (prazan naslov, loša e-pošta, negativna godina...).
 * Neprovjerena je jer označava grešku u pozivu, a ne očekivanu situaciju.
 */
public class NeispravanUnosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NeispravanUnosException(String poruka) {
        super(poruka);
    }

    public NeispravanUnosException(String poruka, Throwable uzrok) {
        super(poruka, uzrok);
    }
}