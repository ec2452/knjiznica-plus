package hr.knjiznica.repository;

import hr.knjiznica.model.Posudba;

import java.util.List;

/**
 * Repozitorij posudbi s ključem tipa Integer.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class PosudbaRepository extends MemorijskiRepository<Posudba, Integer> {

    /** Stvara prazan repozitorij posudbi. */
    public PosudbaRepository() {
        super(Posudba::getId);
    }

    /**
     * Vraća nevraćene posudbe jednog člana.
     *
     * @param clanId identifikator člana
     * @return popis aktivnih posudbi tog člana
     */
    public List<Posudba> aktivnePosudbeClana(int clanId) {
        return findAll().stream()
                .filter(p -> p.getClan().getId() == clanId && !p.isVracena())
                .toList();
    }
}