package hr.knjiznica.repository;

import hr.knjiznica.model.Posudba;

import java.util.List;

/**
 * Repozitorij posudbi s ključem tipa Integer.
 */
public class PosudbaRepository extends MemorijskiRepository<Posudba, Integer> {

    public PosudbaRepository() {
        super(Posudba::getId);
    }

    public List<Posudba> aktivnePosudbeClana(int clanId) {
        return findAll().stream()
                .filter(p -> p.getClan().getId() == clanId && !p.isVracena())
                .toList();
    }
}