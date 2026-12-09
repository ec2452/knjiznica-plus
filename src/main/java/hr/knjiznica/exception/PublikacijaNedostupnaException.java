package hr.knjiznica.exception;

/**
 * Baca se kad se pokuša posuditi publikacija koja je već posuđena.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class PublikacijaNedostupnaException extends KnjiznicaException {

    private static final long serialVersionUID = 1L;

    /**
     * Stvara iznimku s porukom.
     *
     * @param poruka zašto publikacija nije dostupna
     */
    public PublikacijaNedostupnaException(String poruka) {
        super(poruka);
    }
}