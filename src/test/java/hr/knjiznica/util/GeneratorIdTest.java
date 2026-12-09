package hr.knjiznica.util;

import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.VrstaClana;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Testovi dodjele id-eva, uključujući utrku više niti koja je prije davala duplikate. */
class GeneratorIdTest {

    private static final int NITI = 8;
    private static final int PO_NITI = 5_000;

    @Test
    void idoviRastuOdPocetnogBroja() {
        GeneratorId generator = new GeneratorId(10);
        assertEquals(10, generator.sljedeci());
        assertEquals(11, generator.sljedeci());
        assertEquals(12, generator.pregledSljedeceg());
    }

    @Test
    void uskladivanjePodizeBrojacIznadNajvecegId() {
        GeneratorId generator = new GeneratorId();
        generator.uskladi(50);
        assertEquals(51, generator.sljedeci());
    }

    @Test
    void nizibrojNeSmanjujeBrojac() {
        GeneratorId generator = new GeneratorId(100);
        generator.uskladi(5);
        assertEquals(100, generator.sljedeci());
    }

    @Test
    void osamNitiDobivaSamoJedinstveneIdeve() throws Exception {
        GeneratorId generator = new GeneratorId();
        Set<Integer> idovi = pokreniUTrci(() -> generator.sljedeci());
        assertEquals(NITI * PO_NITI, idovi.size(), "id-evi se ne smiju ponavljati");
    }

    @Test
    void clanoviStvoreniIzViseNitiImajuJedinstveneIdeve() throws Exception {
        Set<Integer> idovi = pokreniUTrci(
                () -> new Clan("Ana", "Anic", "ana@mail.hr", VrstaClana.STUDENT).getId());
        assertEquals(NITI * PO_NITI, idovi.size());
    }

    @Test
    void knjigeStvoreneIzViseNitiImajuJedinstveneIdeve() throws Exception {
        Set<Integer> idovi = pokreniUTrci(
                () -> new Knjiga("Naslov", 2000, "Autor", "isbn", 100, "Roman").getId());
        assertTrue(idovi.size() == NITI * PO_NITI);
    }

    /** Svih NITI niti istodobno (iza zajedničke "startne crte") poziva izvor id-eva. */
    private static Set<Integer> pokreniUTrci(Callable<Integer> izvor) throws Exception {
        Set<Integer> idovi = ConcurrentHashMap.newKeySet();
        ExecutorService pool = Executors.newFixedThreadPool(NITI);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> zadaci = new ArrayList<>();
        try {
            for (int i = 0; i < NITI; i++) {
                zadaci.add(pool.submit(() -> {
                    start.await();
                    for (int j = 0; j < PO_NITI; j++) {
                        idovi.add(izvor.call());
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> zadatak : zadaci) {
                zadatak.get();
            }
        } finally {
            pool.shutdownNow();
        }
        return idovi;
    }
}