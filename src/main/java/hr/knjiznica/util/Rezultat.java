package hr.knjiznica.util;

import java.util.function.Function;

/**
 * Omotač koji nosi ili vrijednost (uspjeh) ili poruku o grešci.
 * Koristan kad neuspjeh nije izuzetak nego očekivan ishod.
 *
 * @param <T> tip vrijednosti u slučaju uspjeha
 */
public final class Rezultat<T> {

    private final T vrijednost;
    private final String poruka; // null znači uspjeh

    private Rezultat(T vrijednost, String poruka) {
        this.vrijednost = vrijednost;
        this.poruka = poruka;
    }

    public static <T> Rezultat<T> uspjeh(T vrijednost) {
        return new Rezultat<>(vrijednost, null);
    }

    public static <T> Rezultat<T> greska(String poruka) {
        if (poruka == null || poruka.isBlank()) {
            throw new IllegalArgumentException("Poruka o grešci je obavezna.");
        }
        return new Rezultat<>(null, poruka);
    }

    public boolean isUspjeh() {
        return poruka == null;
    }

    /** @throws IllegalStateException ako je rezultat greška */
    public T getVrijednost() {
        if (!isUspjeh()) {
            throw new IllegalStateException("Rezultat je greška: " + poruka);
        }
        return vrijednost;
    }

    /** @return poruka o grešci, ili null ako je rezultat uspjeh */
    public String getPoruka() {
        return poruka;
    }

    public T orElse(T zamjena) {
        return isUspjeh() ? vrijednost : zamjena;
    }

    /** Pretvara vrijednost (ako postoji); greška se prenosi nepromijenjena. */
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