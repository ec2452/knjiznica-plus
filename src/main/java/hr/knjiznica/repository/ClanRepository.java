package hr.knjiznica.repository;

import hr.knjiznica.model.Clan;

import java.util.Optional;

/**
 * Repozitorij članova s ključem tipa Integer.
 */
public class ClanRepository extends MemorijskiRepository<Clan, Integer> {

    public ClanRepository() {
        super(Clan::getId);
    }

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