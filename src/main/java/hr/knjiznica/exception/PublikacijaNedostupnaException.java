package hr.knjiznica.exception;

/**
 * Baca se kad se pokuša posuditi publikacija koja je već posuđena.
 */
public class PublikacijaNedostupnaException extends KnjiznicaException {

    private static final long serialVersionUID = 1L;

    public PublikacijaNedostupnaException(String poruka) {
        super(poruka);
    }
}