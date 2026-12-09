package hr.knjiznica.exception;

/**
 * Baca se za neispravan unos (prazan naslov, loša e-pošta, negativna godina...).
 * Neprovjerena je jer označava grešku u pozivu, a ne očekivanu situaciju.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class NeispravanUnosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Stvara iznimku s porukom.
     *
     * @param poruka što je neispravno, razumljivo korisniku
     */
    public NeispravanUnosException(String poruka) {
        super(poruka);
    }

    /**
     * Stvara iznimku koja čuva izvorni uzrok.
     *
     * @param poruka što je neispravno, razumljivo korisniku
     * @param uzrok izvorna iznimka
     */
    public NeispravanUnosException(String poruka, Throwable uzrok) {
        super(poruka, uzrok);
    }
}