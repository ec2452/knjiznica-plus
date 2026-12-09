package hr.knjiznica.util;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.model.Publikacija;

import java.util.List;

/**
 * Generičke pomoćne metode s ograničenjima tipova i wildcardima.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class GenerickeMetode {

    private GenerickeMetode() {
        // pomoćna klasa, ne stvaraju se objekti
    }

    /**
     * Vraća najveći element popisa.
     *
     * <p>Ograničenje {@code T extends Comparable<? super T>} traži da se elementi
     * mogu međusobno usporediti. Zašto {@code ? super T} a ne samo {@code Comparable<T>}:
     * {@code Knjiga} nasljeđuje {@code Publikacija} koja implementira
     * {@code Comparable<Publikacija>}, dakle Knjiga NIJE {@code Comparable<Knjiga>}.
     * Sa {@code ? super T} to ipak radi.
     *
     * @param lista popis elemenata (ne smije biti prazan)
     * @param <T> tip elementa koji se može uspoređivati
     * @return najveći element
     * @throws NeispravanUnosException ako je popis prazan
     */
    public static <T extends Comparable<? super T>> T najveci(List<? extends T> lista) {
        if (lista == null || lista.isEmpty()) {
            throw new NeispravanUnosException("Popis ne smije biti prazan.");
        }
        T rezultat = lista.get(0);
        for (T element : lista) {
            if (element.compareTo(rezultat) > 0) {
                rezultat = element;
            }
        }
        return rezultat;
    }

    /**
     * Vraća par (najmanji, najveći) element popisa.
     *
     * @param lista popis elemenata (ne smije biti prazan)
     * @param <T> tip elementa koji se može uspoređivati
     * @return par najmanji i najveći element
     * @throws NeispravanUnosException ako je popis prazan
     */
    public static <T extends Comparable<? super T>> Par<T, T> minIMax(List<? extends T> lista) {
        if (lista == null || lista.isEmpty()) {
            throw new NeispravanUnosException("Popis ne smije biti prazan.");
        }
        T min = lista.get(0);
        T max = lista.get(0);
        for (T element : lista) {
            if (element.compareTo(min) < 0) min = element;
            if (element.compareTo(max) > 0) max = element;
        }
        return Par.of(min, max);
    }

    /**
     * Ispisuje popis bilo koje podvrste publikacije: List&lt;Knjiga&gt;,
     * List&lt;DVD&gt;, List&lt;Publikacija&gt;...
     *
     * <p>{@code ? extends} znači "popis nekog tipa koji je Publikacija ili njezin podtip".
     * Iz takvog popisa smijemo ČITATI (svaki element je sigurno Publikacija),
     * ali u njega ne smijemo ništa DODAVATI. Primjerice, ako je parametar zapravo
     * {@code List<Knjiga>}, dodavanje DVD-a bi pokvarilo popis. Kompajler ne zna
     * koji je stvarni tip, pa zabranjuje svako dodavanje (osim null).
     *
     * @param lista popis publikacija bilo koje podvrste; samo se čita
     */
    public static void ispisi(List<? extends Publikacija> lista) {
        for (Publikacija p : lista) {
            System.out.println("  " + p);
        }
        // lista.add(new DVD("Film", 2020, 100, "Redatelj"));  // GREŠKA pri prevođenju
    }

    /**
     * Kopira elemente iz izvora u odredište.
     *
     * <p>Načelo PECS (producer extends, consumer super):
     * <ul>
     *   <li>{@code izvor} PROIZVODI elemente (iz njega samo čitamo) pa je {@code ? extends T}.</li>
     *   <li>{@code odrediste} PRIMA elemente (u njega samo pišemo) pa je {@code ? super T}.</li>
     * </ul>
     * Tako se List&lt;Knjiga&gt; može kopirati u List&lt;Publikacija&gt; ili List&lt;Object&gt;.
     *
     * @param izvor popis iz kojeg se čita
     * @param odrediste popis u koji se dodaju elementi
     * @param <T> tip elemenata
     */
    public static <T> void kopiraj(List<? extends T> izvor, List<? super T> odrediste) {
        for (T element : izvor) {
            odrediste.add(element);
        }
    }
}