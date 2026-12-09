package hr.knjiznica.concurrent;

import hr.knjiznica.io.CsvUvoz;
import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.VrstaClana;
import hr.knjiznica.service.ClanServis;
import hr.knjiznica.service.KatalogServis;
import hr.knjiznica.service.PosudbaServis;
import hr.knjiznica.util.TestniPodaci;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ViseNitnostTest {

    @Test
    void callableVracaRezultat() throws Exception {
        try (PozadinskiZadaci pz = new PozadinskiZadaci(2)) {
            assertEquals(7, pz.posalji(() -> 7).get());
        }
    }

    @Test
    void iznimkaStizeKaoExecutionException() throws Exception {
        try (PozadinskiZadaci pz = new PozadinskiZadaci(1)) {
            Future<Integer> f = pz.posalji(() -> {
                throw new IllegalStateException("x");
            });
            ExecutionException e = assertThrows(ExecutionException.class, f::get);
            assertInstanceOf(IllegalStateException.class, e.getCause());
        }
    }

    @Test
    void poolOdbijaPoslovePoslijeGasenja() {
        PozadinskiZadaci pz = new PozadinskiZadaci(1);
        pz.zatvori(1, TimeUnit.SECONDS);
        assertThrows(RejectedExecutionException.class, () -> pz.posalji(() -> 1));
    }

    @Test
    void zakazanaProvjeraNastavljaPoslijeGreske() throws Exception {
        AtomicInteger poziv = new AtomicInteger();
        try (ProvjeraZakasnina p = new ProvjeraZakasnina(() -> {
            if (poziv.incrementAndGet() == 1) throw new RuntimeException("namjerno");
        })) {
            p.pokreni(0, 50, TimeUnit.MILLISECONDS);
            Thread.sleep(500);
            p.zaustavi();
            assertEquals(1, p.getBrojGresaka());
            assertTrue(p.getBrojProvjera() >= 2);
            assertFalse(p.radi());
        }
    }

    /** 8 niti se bore za JEDAN primjerak: smije uspjeti točno jedna. */
    @Test
    void osamNitiPosudujeIstiPrimjerakUspijeSamoJedna() throws Exception {
        KatalogServis katalog = new KatalogServis();
        ClanServis clanovi = new ClanServis();
        PosudbaServis servis = new PosudbaServis(katalog, clanovi);
        Knjiga knjiga = new Knjiga("Jedina", 2000, "Autor", "isbn-1", 100, "Roman");
        katalog.dodaj(knjiga);

        List<Clan> lista = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            lista.add(clanovi.registriraj("Ime" + i, "Prezime", "e" + i + "@x.hr", VrstaClana.REDOVNI));
        }

        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger uspjesi = new AtomicInteger();
        List<Thread> niti = new ArrayList<>();
        for (Clan c : lista) {
            Thread t = new Thread(() -> {
                try {
                    start.await();
                    servis.posudi(c.getId(), knjiga.getId());
                    uspjesi.incrementAndGet();
                } catch (Exception ignorirano) {
                    // očekivano za 7 od 8 niti
                }
            });
            niti.add(t);
            t.start();
        }
        start.countDown();
        for (Thread t : niti) t.join();

        assertEquals(1, uspjesi.get());
        assertEquals(1, servis.sveAktivnePosudbe().size());
    }

    @Test
    void izvjestajKasnjenjaVracaZakasnjele() throws Exception {
        KatalogServis katalog = new KatalogServis();
        ClanServis clanovi = new ClanServis();
        PosudbaServis servis = new PosudbaServis(katalog, clanovi);
        Knjiga knjiga = new Knjiga("Stara", 2000, "Autor", "isbn-2", 100, "Roman");
        katalog.dodaj(knjiga);
        Clan clan = clanovi.registriraj("Ana", "Anić", "ana@x.hr", VrstaClana.REDOVNI);

        servis.posudi(clan.getId(), knjiga.getId(), LocalDate.now().minusDays(60));

        List<PosudbaServis.Zakasnjenje> izvjestaj = servis.izvjestajKasnjenja();
        assertEquals(1, izvjestaj.size());
        assertEquals("Stara", izvjestaj.get(0).naslov());
        assertTrue(izvjestaj.get(0).dana() > 0);
    }

    @Test
    void uvozJavljaNapredakIMozeSeOtkazati(@TempDir Path mapa) throws Exception {
        Path csv = mapa.resolve("knjige.csv");
        TestniPodaci.napraviCsv(csv, 2000);

        AtomicInteger pozivi = new AtomicInteger();
        CsvUvoz.RezultatUvoza rez = CsvUvoz.uvezi(csv, new KatalogServis(),
                (obradeno, ukupno) -> pozivi.incrementAndGet());
        assertEquals(2000, rez.uvezeno());
        assertTrue(pozivi.get() >= 20);

        Thread.currentThread().interrupt();     // simuliramo otkazivanje
        try {
            assertThrows(CancellationException.class,
                    () -> CsvUvoz.uvezi(csv, new KatalogServis(), (o, u) -> { }));
        } finally {
            Thread.interrupted();               // očisti zastavicu da ne smeta drugim testovima
        }
    }
}