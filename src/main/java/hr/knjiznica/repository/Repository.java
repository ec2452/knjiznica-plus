package hr.knjiznica.repository;

import hr.knjiznica.exception.PristupBaziException;

import java.util.List;
import java.util.Optional;

/**
 * Generičko sučelje za pohranu entiteta: jedan ugovor, više tipova.
 *
 * <p>Isto sučelje implementiraju repozitoriji za knjige, članove i posudbe,
 * a kasnije i verzije koje rade s bazom. Zato metode deklariraju
 * {@link PristupBaziException}: memorijska implementacija je ne baca,
 * ali JDBC implementacija hoće.
 *
 * @param <T>  tip entiteta koji se pohranjuje
 * @param <ID> tip ključa kojim se entitet identificira
 * @author Ema Čurla
 * @version 1.0
 */
public interface Repository<T, ID> {

    /**
     * Sprema entitet (novi ili postojeći s istim ključem).
     *
     * @param entitet entitet za spremanje
     * @return spremljeni entitet
     * @throws PristupBaziException ako spremanje ne uspije (kod memorijske implementacije se ne događa)
     */
    T save(T entitet) throws PristupBaziException;

    /**
     * Traži entitet po ključu.
     *
     * @param id ključ entiteta
     * @return entitet ili prazan {@code Optional} ako ga nema
     * @throws PristupBaziException ako čitanje ne uspije
     */
    Optional<T> findById(ID id) throws PristupBaziException;

    /**
     * Vraća sve spremljene entitete.
     *
     * @return popis svih entiteta (prazan ako ih nema)
     * @throws PristupBaziException ako čitanje ne uspije
     */
    List<T> findAll() throws PristupBaziException;

    /**
     * Briše entitet po ključu.
     *
     * @param id ključ entiteta
     * @return {@code true} ako je nešto obrisano
     * @throws PristupBaziException ako brisanje ne uspije (npr. entitet je referenciran stranim ključem)
     */
    boolean deleteById(ID id) throws PristupBaziException;

    /**
     * Broji spremljene entitete.
     *
     * @return broj entiteta
     * @throws PristupBaziException ako čitanje ne uspije
     */
    default long count() throws PristupBaziException {
        return findAll().size();
    }

    /**
     * Provjerava postoji li entitet s tim ključem.
     *
     * @param id ključ entiteta
     * @return {@code true} ako postoji
     * @throws PristupBaziException ako čitanje ne uspije
     */
    default boolean existsById(ID id) throws PristupBaziException {
        return findById(id).isPresent();
    }
}