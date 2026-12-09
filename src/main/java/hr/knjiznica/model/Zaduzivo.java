package hr.knjiznica.model;

import hr.knjiznica.exception.PublikacijaNedostupnaException;

/**
 * Ugovor za sve što se može posuditi i vratiti.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public interface Zaduzivo {

    /**
     * Označava da je predmet posuđen.
     *
     * @throws PublikacijaNedostupnaException ako je predmet već posuđen
     */
    void posudi() throws PublikacijaNedostupnaException;

    /**
     * Označava da je predmet vraćen.
     *
     * @throws IllegalStateException ako predmet nije bio posuđen
     */
    void vrati();

    /**
     * Provjerava je li predmet slobodan za posudbu.
     *
     * @return {@code true} ako je predmet trenutno slobodan
     */
    boolean isDostupna();
}