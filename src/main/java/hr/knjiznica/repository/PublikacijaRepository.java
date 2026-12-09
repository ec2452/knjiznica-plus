package hr.knjiznica.repository;

import hr.knjiznica.model.Publikacija;

import java.util.List;

/**
 * Repozitorij publikacija s ključem tipa Integer.
 */
public class PublikacijaRepository extends MemorijskiRepository<Publikacija, Integer> {

    public PublikacijaRepository() {
        super(Publikacija::getId);
    }

    public List<Publikacija> findByNaslov(String dioNaslova) {
        String trazeno = dioNaslova == null ? "" : dioNaslova.trim().toLowerCase();
        return findAll().stream()
                .filter(p -> p.getNaslov().toLowerCase().contains(trazeno))
                .toList();
    }

    /**
     * Generička metoda: vraća samo publikacije zadane vrste,
     * npr. {@code findByVrsta(DVD.class)} vraća {@code List<DVD>}.
     */
    public <P extends Publikacija> List<P> findByVrsta(Class<P> tip) {
        return findAll().stream()
                .filter(tip::isInstance)
                .map(tip::cast)
                .toList();
    }
}