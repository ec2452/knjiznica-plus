package hr.knjiznica.service;

import hr.knjiznica.exception.*;
import hr.knjiznica.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServisiTest {

    private KatalogServis katalog;
    private ClanServis clanovi;
    private PosudbaServis posudbe;

    @BeforeEach
    void postavi() {
        katalog = new KatalogServis();
        clanovi = new ClanServis();
        posudbe = new PosudbaServis(katalog, clanovi);
    }

    private Knjiga novaKnjiga(String isbn) {
        Knjiga k = new Knjiga("Knjiga " + isbn, 2000, "Autor", isbn, 100, "Roman");
        katalog.dodaj(k);
        return k;
    }

    private Clan noviClan(String email) {
        return clanovi.registriraj("Ime", "Prezime", email, VrstaClana.REDOVNI);
    }

    @Test
    void duplikatIsbnaSeOdbija() {
        novaKnjiga("111");
        assertThrows(NeispravanUnosException.class, () -> novaKnjiga("111"));
    }

    @Test
    void setZanrovaNemaDuplikata() {
        novaKnjiga("1");
        novaKnjiga("2");
        assertEquals(1, katalog.getZanrovi().size());
    }

    @Test
    void popisKatalogaJeNepromjenjiv() {
        novaKnjiga("1");
        assertThrows(UnsupportedOperationException.class, () -> katalog.getSve().clear());
        assertEquals(1, katalog.velicina());
    }

    @Test
    void dvaClanaNemogaImatiIstuEmail() {
        noviClan("a@mail.hr");
        assertThrows(NeispravanUnosException.class, () -> noviClan("A@MAIL.HR"));
    }

    @Test
    void nepostojeciClanBacaIznimku() {
        assertThrows(ClanNePostojiException.class, () -> clanovi.dohvati(99999));
    }

    @Test
    void posudbaMijenjaDostupnostIVracanjeJeVraca() throws Exception {
        Clan clan = noviClan("a@mail.hr");
        Knjiga k = novaKnjiga("1");

        Posudba p = posudbe.posudi(clan.getId(), k.getId());
        assertFalse(k.isDostupna());

        posudbe.vrati(p.getId());
        assertTrue(k.isDostupna());
    }

    @Test
    void limitPosudbiSeProvjerava() throws Exception {
        Clan clan = noviClan("a@mail.hr");
        List<Knjiga> knjige = new ArrayList<>();
        for (int i = 0; i <= PosudbaServis.MAX_POSUDBI; i++) {
            knjige.add(novaKnjiga("isbn" + i));
        }
        for (int i = 0; i < PosudbaServis.MAX_POSUDBI; i++) {
            posudbe.posudi(clan.getId(), knjige.get(i).getId());
        }
        Knjiga zadnja = knjige.get(PosudbaServis.MAX_POSUDBI);

        assertThrows(PrekoracenLimitPosudbiException.class,
                () -> posudbe.posudi(clan.getId(), zadnja.getId()));
    }

    @Test
    void redCekanjaRadiPoNacieluPrviDosaoPrviPosluzen() throws Exception {
        Clan a = noviClan("a@mail.hr");
        Clan b = noviClan("b@mail.hr");
        Clan c = noviClan("c@mail.hr");
        Knjiga k = novaKnjiga("500");

        Posudba pa = posudbe.posudi(a.getId(), k.getId());
        assertEquals(1, posudbe.staviURed(b.getId(), k.getId()));
        assertEquals(2, posudbe.staviURed(c.getId(), k.getId()));

        posudbe.vrati(pa.getId());

        assertThrows(PublikacijaNedostupnaException.class,
                () -> posudbe.posudi(c.getId(), k.getId()));

        Posudba pb = posudbe.posudi(b.getId(), k.getId());
        assertNotNull(pb);
        assertFalse(k.isDostupna());
        assertEquals(1, posudbe.redCekanja(k.getId()).size());
    }

    @Test
    void zakasninaSeRacunaPremaVrstiClana() throws Exception {
        Clan clan = noviClan("a@mail.hr");   // REDOVNI: 0,10 EUR po danu
        Knjiga k = novaKnjiga("1");          // rok 21 dan

        Posudba p = posudbe.posudi(clan.getId(), k.getId(), LocalDate.now().minusDays(30));
        assertEquals(1, posudbe.posudbeUKasnjenju().size());

        posudbe.vrati(p.getId());
        assertEquals(9, p.brojDanaKasnjenja());
        assertEquals(0.90, p.iznosZakasnine(), 0.0001);
    }

    @Test
    void topNaslovaBrojiPosudbePoNaslovu() throws Exception {
        Clan clan = noviClan("a@mail.hr");
        Knjiga prva = novaKnjiga("1");
        Knjiga druga = novaKnjiga("2");

        for (int i = 0; i < 2; i++) {
            Posudba p = posudbe.posudi(clan.getId(), prva.getId());
            posudbe.vrati(p.getId());
        }
        posudbe.posudi(clan.getId(), druga.getId());

        List<Map.Entry<String, Long>> top = posudbe.topNajposudivanijih(1);
        assertEquals(prva.getNaslov(), top.get(0).getKey());
        assertEquals(2L, top.get(0).getValue().longValue());
    }
}