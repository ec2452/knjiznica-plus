package hr.knjiznica.model;

import hr.knjiznica.exception.PublikacijaNedostupnaException;

/**
 * Ugovor za sve što se može posuditi i vratiti.
 */
public interface Zaduzivo {

    /**
     * Označava da je predmet posuđen.
     *
     * @throws PublikacijaNedostupnaException ako je predmet već posuđen
     */
    void posudi() throws PublikacijaNedostupnaException;

    /** Označava da je predmet vraćen. */
    void vrati();

    /** @return true ako je predmet trenutno slobodan za posudbu */
    boolean isDostupna();
}