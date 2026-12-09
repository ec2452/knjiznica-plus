package hr.knjiznica.ui;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.io.Postavke;
import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.VrstaClana;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Test sloja iza sučelja, bez ijednog prozora: radi isto što rade ekrani (preko
 * {@link KnjiznicaKontekst}), pa se logika sučelja provjerava brzo i bez JavaFX-a.
 * Obuhvaća životni ciklus člana, obavijesti ekranima i trajnost podataka u bazi.
 */
class ClanoviTokTest {

    @TempDir
    Path mapa;

    private Path datotekaBaze;
    private KnjiznicaKontekst kontekst;
    private final AtomicInteger obavijesti = new AtomicInteger();

    @BeforeEach
    void otvoriKontekst() throws Exception {
        datotekaBaze = mapa.resolve("tok.db");
        kontekst = KnjiznicaKontekst.otvori(datotekaBaze, Postavke.zadane());
        kontekst.naPromjenu(obavijesti::incrementAndGet);   // ovako se prijavljuje svaki ekran
    }

    @Test
    void svakaPromjenaClanaObavjestavaEkrane() throws Exception {
        Clan ana = kontekst.registrirajClana("Ana", "Horvat", "ana@mail.hr", VrstaClana.STUDENT);
        assertEquals(1, obavijesti.get());

        kontekst.izmijeniClana(ana.getId(), "Ana", "Horvat-Kovač", "ana@mail.hr", VrstaClana.REDOVNI);
        assertEquals(2, obavijesti.get());

        kontekst.obrisiClana(ana);
        assertEquals(3, obavijesti.get());
        assertEquals(0, kontekst.clanovi().sviClanovi().size());
    }

    @Test
    void neispravanUnosNeMijenjaNistaINeObavjestavaEkrane() {
        assertThrows(NeispravanUnosException.class,
                () -> kontekst.registrirajClana("Ana", "Horvat", "bez-znaka", VrstaClana.STUDENT));

        assertEquals(0, kontekst.clanovi().sviClanovi().size());
        assertEquals(0, obavijesti.get());
    }

    @Test
    void dvaClanaNemogaImatiIstuEmailAPrviOstajeNepromijenjen() throws Exception {
        Clan ana = kontekst.registrirajClana("Ana", "Horvat", "ana@mail.hr", VrstaClana.STUDENT);
        Clan ivan = kontekst.registrirajClana("Ivan", "Novak", "ivan@mail.hr", VrstaClana.REDOVNI);

        assertThrows(NeispravanUnosException.class,
                () -> kontekst.izmijeniClana(ivan.getId(), "Ivan", "Novak", "ana@mail.hr", VrstaClana.REDOVNI));

        assertEquals("ivan@mail.hr", kontekst.clanovi().dohvati(ivan.getId()).getEmail());
        assertEquals("ana@mail.hr", kontekst.clanovi().dohvati(ana.getId()).getEmail());
    }

    @Test
    void clanSPovijesnuPosudbomSeNeMozeObrisati() throws Exception {
        Knjiga knjiga = new Knjiga("Stranac", 1942, "Albert Camus", "isbn-tok-1", 123, "Roman");
        kontekst.dodajPublikaciju(knjiga);
        Clan ana = kontekst.registrirajClana("Ana", "Horvat", "ana@mail.hr", VrstaClana.REDOVNI);
        Posudba posudba = kontekst.posudi(ana.getId(), knjiga.getId());
        kontekst.vrati(posudba.getId());   // posudba je vraćena, ali povijest ostaje

        assertThrows(NeispravanUnosException.class, () -> kontekst.obrisiClana(ana));

        assertEquals(1, kontekst.clanovi().sviClanovi().size());
    }

    @Test
    void podaciPreziveljavajuPonovnoOtvaranjeAplikacije() throws Exception {
        Knjiga knjiga = new Knjiga("Proces", 1925, "Franz Kafka", "isbn-tok-2", 255, "Roman");
        kontekst.dodajPublikaciju(knjiga);
        Clan ana = kontekst.registrirajClana("Ana", "Horvat", "ana@mail.hr", VrstaClana.STUDENT);
        kontekst.posudi(ana.getId(), knjiga.getId());

        // "Ponovno pokretanje": novi kontekst nad istom datotekom baze
        KnjiznicaKontekst ponovno = KnjiznicaKontekst.otvori(datotekaBaze, Postavke.zadane());

        assertEquals(1, ponovno.katalog().velicina());
        assertEquals(1, ponovno.clanovi().sviClanovi().size());
        assertEquals("Ana Horvat", ponovno.clanovi().dohvati(ana.getId()).getPunoIme());
        assertEquals(1, ponovno.posudbe().aktivnePosudbe(ana.getId()).size());
        assertFalse(ponovno.katalog().pronadiPoId(knjiga.getId()).orElseThrow().isDostupna(),
                "posuđena knjiga mora ostati nedostupna i nakon ponovnog otvaranja");
    }
}