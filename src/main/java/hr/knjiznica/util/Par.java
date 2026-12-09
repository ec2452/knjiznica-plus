package hr.knjiznica.util;

import java.util.Objects;
import java.util.function.Function;

/**
 * Generička klasa koja drži dva elementa proizvoljnih tipova,
 * npr. {@code Par<String, Long>} za "naslov, broj posudbi".
 *
 * @param <A> tip prvog elementa
 * @param <B> tip drugog elementa
 */
public final class Par<A, B> {

    private final A prvi;
    private final B drugi;

    public Par(A prvi, B drugi) {
        this.prvi = prvi;
        this.drugi = drugi;
    }

    /** Statička tvornica: tipovi se izvode iz argumenata, pa nema pisanja {@code <...>}. */
    public static <A, B> Par<A, B> of(A prvi, B drugi) {
        return new Par<>(prvi, drugi);
    }

    public A getPrvi() {
        return prvi;
    }

    public B getDrugi() {
        return drugi;
    }

    /** Vraća novi par s obrnutim redoslijedom: Par<A,B> postaje Par<B,A>. */
    public Par<B, A> zamijeni() {
        return new Par<>(drugi, prvi);
    }

    /**
     * Primjenjuje funkciju na prvi element i vraća novi par.
     * Wildcardi u parametru: funkcija smije primati i nadtip od A
     * ({@code super}) i vraćati i podtip od C ({@code extends}).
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