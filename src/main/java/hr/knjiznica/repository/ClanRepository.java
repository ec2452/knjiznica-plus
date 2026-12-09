package hr.knjiznica.repository;

import hr.knjiznica.model.Clan;

import java.util.Optional;

/**
 * Repozitorij članova s ključem tipa Integer.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class ClanRepository extends MemorijskiRepository<Clan, Integer> {

    /** Stvara prazan repozitorij članova. */
    public ClanRepository() {
        super(Clan::getId);
    }

    /**
     * Traži člana po e-adresi (bez razlike veličine slova).
     *
     * @param email e-pošta koja se traži; {@code null} nikoga ne pronalazi
     * @return član ili prazan {@code Optional}
     */
    public Optional<Clan> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        String trazeni = email.trim();
        return findAll().stream()
                .filter(c -> c.getEmail().equalsIgnoreCase(trazeni))
                .findFirst();
    }
}