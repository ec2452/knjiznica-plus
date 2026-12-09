package hr.knjiznica.concurrent;

import hr.knjiznica.util.Dnevnik;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Periodična provjera zakašnjelih posudbi na jednoj pozadinskoj niti.
 *
 * <p><b>Višenitnost:</b> sigurna za istodobno korištenje; pokretanje i zaustavljanje su
 * {@code synchronized}, a brojači su atomarni. Greška u provjeri ne prekida daljnje provjere.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class ProvjeraZakasnina implements AutoCloseable {
    private static final Logger LOG = Dnevnik.za(ProvjeraZakasnina.class);

    private final Runnable provjera;
    private final ScheduledExecutorService raspored =
            Executors.newSingleThreadScheduledExecutor(new ImenovaneNiti("provjera", true));
    private final AtomicInteger brojProvjera = new AtomicInteger();
    private final AtomicInteger brojGresaka = new AtomicInteger();
    private volatile ScheduledFuture<?> zadatak;

    /**
     * Stvara provjeru koja se još ne izvršava.
     *
     * @param provjera posao koji se ponavlja (izvršava se na pozadinskoj niti, ne na JavaFX niti)
     */
    public ProvjeraZakasnina(Runnable provjera) {
        this.provjera = provjera;
    }

    /**
     * Pokreće ponavljanje provjere. Ako je provjera već pokrenuta, poziv se ignorira.
     *
     * @param pocetno čekanje do prve provjere
     * @param razmak razmak između završetka jedne i početka sljedeće provjere
     * @param jedinica jedinica vremena za oba broja
     */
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
            LOG.log(Level.WARNING, "Provjera zakašnjelih posudbi nije uspjela; nastavlja se sljedeći put", e);
        }
    }

    /** Zaustavlja daljnje provjere; provjera koja je u tijeku se završava. */
    public synchronized void zaustavi() {
        if (zadatak != null) zadatak.cancel(false);
    }

    /**
     * Provjerava ponavlja li se provjera.
     *
     * @return {@code true} ako je pokrenuta i nije zaustavljena
     */
    public boolean radi() {
        ScheduledFuture<?> z = zadatak;
        return z != null && !z.isDone();
    }

    /**
     * Vraća koliko je provjera izvršeno.
     *
     * @return broj izvršenih provjera
     */
    public int getBrojProvjera() { return brojProvjera.get(); }
    /**
     * Vraća koliko je provjera završilo greškom.
     *
     * @return broj provjera koje su bacile iznimku
     */
    public int getBrojGresaka()  { return brojGresaka.get(); }

    @Override
    public void close() {
        raspored.shutdownNow();
    }
}