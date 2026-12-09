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
 */
public interface Repository<T, ID> {

    /** Sprema entitet (novi ili postojeći s istim ključem) i vraća ga. */
    T save(T entitet) throws PristupBaziException;

    /** Traži entitet po ključu; prazan Optional ako ga nema. */
    Optional<T> findById(ID id) throws PristupBaziException;

    /** Vraća sve entitete. */
    List<T> findAll() throws PristupBaziException;

    /** Briše entitet po ključu; true ako je nešto obrisano. */
    boolean deleteById(ID id) throws PristupBaziException;

    /** Broj spremljenih entiteta. */
    default long count() throws PristupBaziException {
        return findAll().size();
    }

    /** Postoji li entitet s tim ključem. */
    default boolean existsById(ID id) throws PristupBaziException {
        return findById(id).isPresent();
    }
}