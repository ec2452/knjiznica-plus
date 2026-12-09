package hr.knjiznica.concurrent;

import java.util.List;
import java.util.concurrent.*;

/** Fiksni bazen niti za pozadinske poslove. Zatvara se pravilno (shutdown + čekanje + shutdownNow). */
public class PozadinskiZadaci implements AutoCloseable {
    private final ExecutorService izvrsitelj;

    public PozadinskiZadaci(int brojNiti) {
        this.izvrsitelj = Executors.newFixedThreadPool(brojNiti, new ImenovaneNiti("pozadina", true));
    }

    public <T> Future<T> posalji(Callable<T> posao) {
        return izvrsitelj.submit(posao);
    }

    public <T> List<Future<T>> posaljiSve(List<Callable<T>> poslovi) throws InterruptedException {
        return izvrsitelj.invokeAll(poslovi);
    }

    public ExecutorService izvrsitelj() {
        return izvrsitelj;
    }

    /** @return true ako su se svi poslovi završili na uljudan način */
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
