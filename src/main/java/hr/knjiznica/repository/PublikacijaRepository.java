package hr.knjiznica.repository;

import hr.knjiznica.model.Publikacija;

import java.util.List;

/**
 * Repozitorij publikacija s ključem tipa Integer.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class PublikacijaRepository extends MemorijskiRepository<Publikacija, Integer> {

    /** Stvara prazan repozitorij publikacija. */
    public PublikacijaRepository() {
        super(Publikacija::getId);
    }

    /**
     * Traži publikacije čiji naslov sadrži zadani tekst (bez razlike veličine slova).
     *
     * @param dioNaslova traženi dio naslova; {@code null} ili prazan tekst vraća sve
     * @return popis pogodaka
     */
    public List<Publikacija> findByNaslov(String dioNaslova) {
        String trazeno = dioNaslova == null ? "" : dioNaslova.trim().toLowerCase();
        return findAll().stream()
                .filter(p -> p.getNaslov().toLowerCase().contains(trazeno))
                .toList();
    }

    /**
     * Generička metoda: vraća samo publikacije zadane vrste,
     * npr. {@code findByVrsta(DVD.class)} vraća {@code List<DVD>}.
     *
     * @param tip klasa tražene vrste, npr. {@code DVD.class}
     * @param <P> vrsta publikacije
     * @return popis publikacija te vrste
     */
    public <P extends Publikacija> List<P> findByVrsta(Class<P> tip) {
        return findAll().stream()
                .filter(tip::isInstance)
                .map(tip::cast)
                .toList();
    }
}