package hr.knjiznica.ui;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.io.Postavke;
import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.VrstaClana;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Produljenje preko konteksta (bez prozora): novi rok mora biti spremljen u bazu. */
class ProduljenjeTokTest {

    @TempDir
    Path mapa;

    @Test
    void produljenjeSeSpremaUBazuIPrezivljavaPonovnoOtvaranje() throws Exception {
        Path baza = mapa.resolve("produljenje.db");
        KnjiznicaKontekst kontekst = KnjiznicaKontekst.otvori(baza, Postavke.zadane());
        Knjiga knjiga = new Knjiga("Proces", 1925, "Franz Kafka", "isbn-pt-1", 255, "Roman");
        kontekst.dodajPublikaciju(knjiga);
        Clan ana = kontekst.registrirajClana("Ana", "Horvat", "ana@mail.hr", VrstaClana.REDOVNI);
        Posudba posudba = kontekst.posudi(ana.getId(), knjiga.getId());
        LocalDate stariRok = posudba.getRok();

        Posudba produljena = kontekst.produlji(posudba.getId());

        assertEquals(stariRok.plusDays(21), produljena.getRok());

        KnjiznicaKontekst ponovno = KnjiznicaKontekst.otvori(baza, Postavke.zadane());
        Posudba izBaze = ponovno.posudbe().aktivnePosudbe(ana.getId()).get(0);
        assertEquals(stariRok.plusDays(21), izBaze.getRok());
        assertEquals(1, izBaze.brojProduljenja());
    }

    @Test
    void ekraniSeObavjestavajuONovomRoku() throws Exception {
        KnjiznicaKontekst kontekst = KnjiznicaKontekst.otvori(mapa.resolve("obavijest.db"), Postavke.zadane());
        Knjiga knjiga = new Knjiga("Stranac", 1942, "Albert Camus", "isbn-pt-2", 123, "Roman");
        kontekst.dodajPublikaciju(knjiga);
        Clan ana = kontekst.registrirajClana("Ana", "Horvat", "ana@mail.hr", VrstaClana.STUDENT);
        Posudba posudba = kontekst.posudi(ana.getId(), knjiga.getId());
        int[] obavijesti = {0};
        kontekst.naPromjenu(() -> obavijesti[0]++);

        kontekst.produlji(posudba.getId());

        assertEquals(1, obavijesti[0]);
    }

    @Test
    void produljenjeNepostojecePosudbeBacaIznimkuIBazaOstajeNedirnuta() throws Exception {
        KnjiznicaKontekst kontekst = KnjiznicaKontekst.otvori(mapa.resolve("nema.db"), Postavke.zadane());

        assertThrows(NeispravanUnosException.class, () -> kontekst.produlji(424_242));
    }
}
