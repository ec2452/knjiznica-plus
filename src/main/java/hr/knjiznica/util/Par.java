package hr.knjiznica.util;

import java.util.Objects;
import java.util.function.Function;

/**
 * Generička klasa koja drži dva elementa proizvoljnih tipova,
 * npr. {@code Par<String, Long>} za "naslov, broj posudbi".
 *
 * <p><b>Višenitnost:</b> objekt je nepromjenjiv (ako su nepromjenjivi i elementi), pa je siguran za predaju drugoj niti.
 *
 * @param <A> tip prvog elementa
 * @param <B> tip drugog elementa
 * @author Ema Čurla
 * @version 1.0
 */
public final class Par<A, B> {

    private final A prvi;
    private final B drugi;

    /**
     * Stvara par.
     *
     * @param prvi prvi element
     * @param drugi drugi element
     */
    public Par(A prvi, B drugi) {
        this.prvi = prvi;
        this.drugi = drugi;
    }

    /**
     * Statička tvornica: tipovi se izvode iz argumenata, pa nema pisanja {@code <...>}.
     *
     * @param prvi prvi element
     * @param drugi drugi element
     * @param <A> tip prvog elementa
     * @param <B> tip drugog elementa
     * @return novi par
     */
    public static <A, B> Par<A, B> of(A prvi, B drugi) {
        return new Par<>(prvi, drugi);
    }

    /**
     * Vraća prvi element.
     *
     * @return prvi element
     */
    public A getPrvi() {
        return prvi;
    }

    /**
     * Vraća drugi element.
     *
     * @return drugi element
     */
    public B getDrugi() {
        return drugi;
    }

    /**
     * Vraća novi par s obrnutim redoslijedom: {@code Par<A,B>} postaje {@code Par<B,A>}.
     *
     * @return novi par (drugi, prvi)
     */
    public Par<B, A> zamijeni() {
        return new Par<>(drugi, prvi);
    }

    /**
     * Primjenjuje funkciju na prvi element i vraća novi par.
     * Wildcardi u parametru: funkcija smije primati i nadtip od A
     * ({@code super}) i vraćati i podtip od C ({@code extends}).
     *
     * @param funkcija funkcija koja se primjenjuje na prvi element
     * @param <C> tip rezultata funkcije
     * @return novi par (rezultat funkcije, drugi element)
     */
    public <C> Par<C, B> mapPrvi(Function<? super A, ? extends C> funkcija) {
        return new Par<>(funkcija.apply(prvi), drugi);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Par<?, ?> par)) return false;
        return Objects.equals(prvi, par.prvi) && Objects.equals(drugi, par.drugi);
    }

    @Override
    public int hashCode() {
        return Objects.hash(prvi, drugi);
    }

    @Override
    public String toString() {
        return "(" + prvi + ", " + drugi + ")";
    }
}