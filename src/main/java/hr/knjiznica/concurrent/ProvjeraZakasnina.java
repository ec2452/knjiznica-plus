package hr.knjiznica.concurrent;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Periodična provjera zakašnjelih posudbi na jednoj pozadinskoj niti. */
public class ProvjeraZakasnina implements AutoCloseable {
    private final Runnable provjera;
    private final ScheduledExecutorService raspored =
            Executors.newSingleThreadScheduledExecutor(new ImenovaneNiti("provjera", true));
    private final AtomicInteger brojProvjera = new AtomicInteger();
    private final AtomicInteger brojGresaka = new AtomicInteger();
    private volatile ScheduledFuture<?> zadatak;

    public ProvjeraZakasnina(Runnable provjera) {
        this.provjera = provjera;
    }

    public synchronized void pokreni(long pocetno, long razmak, TimeUnit jedinica) {
        if (radi()) return;
        zadatak = raspored.scheduleWithFixedDelay(this::provjeri, pocetno, razmak, jedinica);
    }

    private void provjeri() {
        try {
            provjera.run();
            brojProvjera.incrementAndGet();
        } catch (RuntimeException e) {
            // Bez ovog catch-a bi iznimka ZAUSTAVILA sve buduće provjere!
            brojGresaka.incrementAndGet();
        }
    }

    public synchronized void zaustavi() {
        if (zadatak != null) zadatak.cancel(false);
    }

    public boolean radi() {
        ScheduledFuture<?> z = zadatak;
        return z != null && !z.isDone();
    }

    public int getBrojProvjera() { return brojProvjera.get(); }
    public int getBrojGresaka()  { return brojGresaka.get(); }

    @Override
    public void close() {
        raspored.shutdownNow();
    }
}
