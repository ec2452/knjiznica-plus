package hr.knjiznica.concurrent;

import java.util.List;
import java.util.concurrent.*;

/**
 * Fiksni bazen niti za pozadinske poslove. Zatvara se pravilno (shutdown + čekanje + shutdownNow).
 *
 * <p><b>Višenitnost:</b> sigurna za istodobno korištenje; poslovi se mogu slati iz bilo koje niti.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class PozadinskiZadaci implements AutoCloseable {
    private final ExecutorService izvrsitelj;

    /**
     * Stvara bazen niti.
     *
     * @param brojNiti koliko poslova se smije izvoditi istodobno (barem 1)
     * @throws IllegalArgumentException ako je broj niti manji od 1
     */
    public PozadinskiZadaci(int brojNiti) {
        this.izvrsitelj = Executors.newFixedThreadPool(brojNiti, new ImenovaneNiti("pozadina", true));
    }

    /**
     * Šalje jedan posao na izvršavanje u pozadini.
     *
     * @param posao posao koji vraća rezultat
     * @param <T> tip rezultata
     * @return obećanje rezultata; {@code get()} čeka završetak
     * @throws java.util.concurrent.RejectedExecutionException ako je bazen već zatvoren
     */
    public <T> Future<T> posalji(Callable<T> posao) {
        return izvrsitelj.submit(posao);
    }

    /**
     * Šalje više poslova i čeka da svi završe.
     *
     * @param poslovi poslovi za izvršavanje
     * @param <T> tip rezultata
     * @return rezultati, istim redoslijedom kao poslovi
     * @throws InterruptedException ako je nit koja čeka prekinuta
     */
    public <T> List<Future<T>> posaljiSve(List<Callable<T>> poslovi) throws InterruptedException {
        return izvrsitelj.invokeAll(poslovi);
    }

    /**
     * Vraća izvršitelj za slanje gotovih zadataka (npr. JavaFX {@code Task}).
     *
     * @return izvršitelj ovog bazena
     */
    public ExecutorService izvrsitelj() {
        return izvrsitelj;
    }

    /**
     * Zatvara bazen: prestaje primati nove poslove i čeka postojeće, a zatim ih prekida.
     *
     * @param vrijeme koliko najviše čekati na završetak poslova
     * @param jedinica jedinica vremena
     * @return {@code true} ako su se svi poslovi završili na uljudan način
     */
    public boolean zatvori(long vrijeme, TimeUnit jedinica) {
        izvrsitelj.shutdown();                       // ne prima nove poslove
        try {
            if (izvrsitelj.awaitTermination(vrijeme, jedinica)) return true;
            izvrsitelj.shutdownNow();                // prekini one koji još rade
            return false;
        } catch (InterruptedException e) {
            izvrsitelj.shutdownNow();
            Thread.currentThread().interrupt();      // vrati zastavicu prekida
            return false;
        }
    }

    @Override
    public void close() {
        zatvori(5, TimeUnit.SECONDS);
    }
}
