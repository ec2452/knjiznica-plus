package hr.knjiznica.util;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Sigurna (višenitna) dodjela jedinstvenih cjelobrojnih identifikatora.
 *
 * <p>Zamjenjuje obične statičke brojače ({@code brojac++}) koji nisu atomarni: kad dvije
 * niti istodobno stvaraju objekte, obje mogu pročitati istu vrijednost i dobiti isti id.
 * Ovdje se id dodjeljuje jednom atomarnom operacijom ({@link AtomicInteger}), bez zaključavanja.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class GeneratorId {

    private final AtomicInteger sljedeci;

    /** Generator koji kreće od 1. */
    public GeneratorId() {
        this(1);
    }

    /**
     * Stvara generator koji kreće od zadanog broja.
     *
     * @param pocetni prvi id koji će biti dodijeljen
     */
    public GeneratorId(int pocetni) {
        this.sljedeci = new AtomicInteger(pocetni);
    }

    /**
     * Vraća novi, dosad nedodijeljen id. Dvije niti nikad ne mogu dobiti isti broj.
     *
     * @return sljedeći slobodan id
     */
    public int sljedeci() {
        return sljedeci.getAndIncrement();
    }

    /**
     * Podiže brojač iznad najvećeg već zauzetog id-a (npr. nakon čitanja iz baze ili
     * vraćanja sigurnosne kopije), tako da novi objekti ne dobiju zauzet id.
     * Niži broj brojač nikad ne smanjuje.
     *
     * @param najveciId najveći id koji već postoji
     */
    public void uskladi(int najveciId) {
        sljedeci.accumulateAndGet(najveciId + 1, Math::max);
    }

    /**
     * Pokazuje koji bi id bio sljedeći, a ne troši ga.
     *
     * @return id koji će biti dodijeljen sljedećim pozivom (ne mijenja stanje)
     */
    public int pregledSljedeceg() {
        return sljedeci.get();
    }
}