package hr.knjiznica.util;

import java.util.function.Function;

/**
 * Omotač koji nosi ili vrijednost (uspjeh) ili poruku o grešci.
 * Koristan kad neuspjeh nije izuzetak nego očekivan ishod.
 *
 * <p><b>Višenitnost:</b> objekt je nepromjenjiv pa je siguran za predaju drugoj niti.
 *
 * @param <T> tip vrijednosti u slučaju uspjeha
 * @author Ema Čurla
 * @version 1.0
 */
public final class Rezultat<T> {

    private final T vrijednost;
    private final String poruka; // null znači uspjeh

    private Rezultat(T vrijednost, String poruka) {
        this.vrijednost = vrijednost;
        this.poruka = poruka;
    }

    /**
     * Stvara uspješan rezultat.
     *
     * @param vrijednost vrijednost koju rezultat nosi
     * @param <T> tip vrijednosti
     * @return rezultat s vrijednošću
     */
    public static <T> Rezultat<T> uspjeh(T vrijednost) {
        return new Rezultat<>(vrijednost, null);
    }

    /**
     * Stvara rezultat koji nosi grešku.
     *
     * @param poruka opis greške
     * @param <T> tip vrijednosti koja bi bila u slučaju uspjeha
     * @return rezultat s porukom
     */
    public static <T> Rezultat<T> greska(String poruka) {
        if (poruka == null || poruka.isBlank()) {
            throw new IllegalArgumentException("Poruka o grešci je obavezna.");
        }
        return new Rezultat<>(null, poruka);
    }

    /**
     * Provjerava je li rezultat uspješan.
     *
     * @return {@code true} ako rezultat nosi vrijednost
     */
    public boolean isUspjeh() {
        return poruka == null;
    }

    /**
     * Vraća vrijednost uspješnog rezultata.
     *
     * @return vrijednost
     * @throws IllegalStateException ako je rezultat greška
     */
    public T getVrijednost() {
        if (!isUspjeh()) {
            throw new IllegalStateException("Rezultat je greška: " + poruka);
        }
        return vrijednost;
    }

    /**
     * Vraća poruku o grešci.
     *
     * @return poruka o grešci, ili {@code null} ako je rezultat uspjeh
     */
    public String getPoruka() {
        return poruka;
    }

    /**
     * Vraća vrijednost ili zamjenu ako je rezultat greška.
     *
     * @param zamjena vrijednost koja se vraća kod greške
     * @return vrijednost rezultata ili zamjena
     */
    public T orElse(T zamjena) {
        return isUspjeh() ? vrijednost : zamjena;
    }

    /**
     * Pretvara vrijednost (ako postoji); greška se prenosi nepromijenjena.
     *
     * @param funkcija funkcija koja pretvara vrijednost
     * @param <R> tip pretvorene vrijednosti
     * @return novi rezultat s pretvorenom vrijednošću ili ista greška
     */
    public <R> Rezultat<R> map(Function<? super T, ? extends R> funkcija) {
        if (!isUspjeh()) {
            return Rezultat.greska(poruka);
        }
        return Rezultat.uspjeh(funkcija.apply(vrijednost));
    }

    @Override
    public String toString() {
        return isUspjeh() ? "Uspjeh(" + vrijednost + ")" : "Greska(" + poruka + ")";
    }
}