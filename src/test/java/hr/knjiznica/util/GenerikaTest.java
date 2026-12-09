package hr.knjiznica.util;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PristupBaziException;
import hr.knjiznica.model.*;
import hr.knjiznica.service.ClanServis;
import hr.knjiznica.service.KatalogServis;
import hr.knjiznica.service.PosudbaServis;
import hr.knjiznica.repository.*;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static hr.knjiznica.util.GenerickeMetode.*;
import static org.junit.jupiter.api.Assertions.*;

class GenerikaTest {

    private Knjiga knjiga(String naslov, String isbn) {
        return new Knjiga(naslov, 2000, "Autor", isbn, 100, "Roman");
    }

    private Clan clan(String email) {
        return new Clan("Ime", "Prezime", email, VrstaClana.STUDENT);
    }

    /** Jedna generička metoda za svaki repozitorij. */
    private static <T, ID> long prebroji(Repository<T, ID> repo) throws PristupBaziException {
        return repo.count();
    }

    // ---------- Repository ----------

    @Test
    void repositorySpremaIDohvacaPoKljucu() throws Exception {
        PublikacijaRepository repo = new PublikacijaRepository();
        Knjiga k = knjiga("Prva", "1");
        repo.save(k);

        assertSame(k, repo.findById(k.getId()).orElseThrow());
        assertTrue(repo.findById(-1).isEmpty());
        assertTrue(repo.existsById(k.getId()));
    }

    @Test
    void spremanjeIstogKljucaPrepisujeZapis() throws Exception {
        PublikacijaRepository repo = new PublikacijaRepository();
        Knjiga k = knjiga("Prva", "1");
        repo.save(k);
        repo.save(k);

        assertEquals(1, repo.count());
    }

    @Test
    void brisanjeVracaTrueSamoJednom() throws Exception {
        PublikacijaRepository repo = new PublikacijaRepository();
        Knjiga k = knjiga("Prva", "1");
        repo.save(k);

        assertTrue(repo.deleteById(k.getId()));
        assertFalse(repo.deleteById(k.getId()));
        assertEquals(0, repo.count());
    }

    @Test
    void findAllVracaNepromjenjivuKopiju() throws Exception {
        PublikacijaRepository repo = new PublikacijaRepository();
        repo.save(knjiga("Prva", "1"));

        assertThrows(UnsupportedOperationException.class, () -> repo.findAll().clear());
        assertEquals(1, repo.count());
    }

    @Test
    void istiKodRadiZaSvaTriRepozitorija() throws Exception {
        PublikacijaRepository pubRepo = new PublikacijaRepository();
        ClanRepository clanRepo = new ClanRepository();
        PosudbaRepository posudbaRepo = new PosudbaRepository();

        Knjiga k = knjiga("Prva", "1");
        Clan c = clan("a@mail.hr");
        pubRepo.save(k);
        clanRepo.save(c);
        posudbaRepo.save(new Posudba(k, c));

        assertEquals(1, prebroji(pubRepo));
        assertEquals(1, prebroji(clanRepo));
        assertEquals(1, prebroji(posudbaRepo));
    }

    @Test
    void publikacijaRepositoryTraziPoNaslovuIVrsti() {
        PublikacijaRepository repo = new PublikacijaRepository();
        repo.save(knjiga("Zlatarovo zlato", "1"));
        repo.save(new DVD("Inception", 2010, 148, "Nolan"));

        assertEquals(1, repo.findByNaslov("zlato").size());
        List<DVD> dvdi = repo.findByVrsta(DVD.class);
        assertEquals(1, dvdi.size());
        assertEquals("Inception", dvdi.get(0).getNaslov());
        assertEquals(1, repo.findByVrsta(Knjiga.class).size());
    }

    @Test
    void clanRepositoryTraziPoEmailu() {
        ClanRepository repo = new ClanRepository();
        Clan c = clan("ana@mail.hr");
        repo.save(c);

        assertSame(c, repo.findByEmail("ANA@mail.hr").orElseThrow());
        assertTrue(repo.findByEmail("nitko@mail.hr").isEmpty());
        assertTrue(repo.findByEmail(null).isEmpty());
    }

    @Test
    void posudbaRepositoryVracaAktivnePosudbeClana() throws Exception {
        PosudbaRepository repo = new PosudbaRepository();
        Clan c = clan("a@mail.hr");
        Posudba p = new Posudba(knjiga("Prva", "1"), c);
        repo.save(p);

        assertEquals(1, repo.aktivnePosudbeClana(c.getId()).size());
        p.vrati();
        assertEquals(0, repo.aktivnePosudbeClana(c.getId()).size());
    }

    // ---------- Par i Rezultat ----------

    @Test
    void parZamjenjujeIMapira() {
        Par<String, Integer> par = Par.of("a", 1);

        assertEquals(Par.of(1, "a"), par.zamijeni());
        assertEquals(Par.of(1, 1), par.mapPrvi(String::length));
        assertEquals(Par.of("x", 2).hashCode(), Par.of("x", 2).hashCode());
        assertEquals("(a, 1)", par.toString());
    }

    @Test
    void rezultatNosiVrijednostIliPoruku() {
        Rezultat<Integer> ok = Rezultat.uspjeh(5);
        assertTrue(ok.isUspjeh());
        assertEquals(Integer.valueOf(5), ok.getVrijednost());
        assertEquals(Integer.valueOf(10), ok.map(x -> x * 2).getVrijednost());

        Rezultat<Integer> los = Rezultat.greska("Neuspjeh");
        assertFalse(los.isUspjeh());
        assertEquals("Neuspjeh", los.getPoruka());
        assertEquals(Integer.valueOf(0), los.orElse(0));
        assertThrows(IllegalStateException.class, los::getVrijednost);
        assertFalse(los.map(x -> x * 2).isUspjeh());
    }

    // ---------- Generičke metode ----------

    @Test
    void najveciRadiZaRazlicitaTipove() {
        assertEquals(Integer.valueOf(9), najveci(List.of(3, 9, 4)));
        assertEquals("šljiva", najveci(List.of("jabuka", "kruška", "šljiva")));

        Knjiga prva = knjiga("Anna", "1");
        Knjiga druga = knjiga("Zora", "2");
        Publikacija najveca = najveci(List.of(prva, druga));
        assertSame(druga, najveca);
    }

    @Test
    void najveciZaPrazanPopisBacaIznimku() {
        assertThrows(NeispravanUnosException.class, () -> najveci(new ArrayList<Integer>()));
    }

    @Test
    void minIMaxVracaPar() {
        Par<Integer, Integer> par = minIMax(List.of(4, 1, 7));

        assertEquals(Par.of(1, 7), par);
    }

    @Test
    void kopirajRadiSNadtipovima() {
        List<Knjiga> knjige = List.of(knjiga("Prva", "1"), knjiga("Druga", "2"));
        List<Publikacija> publikacije = new ArrayList<>();
        List<Object> objekti = new ArrayList<>();

        kopiraj(knjige, publikacije);
        kopiraj(knjige, objekti);

        assertEquals(2, publikacije.size());
        assertEquals(2, objekti.size());
    }

    @Test
    void typeErasureIstaKlasaZaRazlicitaGenerickaTipa() {
        assertSame(new ArrayList<String>().getClass(), new ArrayList<Integer>().getClass());
    }

    // ---------- Servisi ----------

    @Test
    void parUIzvjestajuNosiNaslovIBrojPosudbi() throws Exception {
        KatalogServis katalog = new KatalogServis();
        ClanServis clanovi = new ClanServis();
        PosudbaServis posudbe = new PosudbaServis(katalog, clanovi);

        Knjiga k = knjiga("Zlatarovo zlato", "1");
        katalog.dodaj(k);
        Clan c = clanovi.registriraj("Ana", "Anić", "ana@mail.hr", VrstaClana.STUDENT);
        Posudba p = posudbe.posudi(c.getId(), k.getId());
        posudbe.vrati(p.getId());
        posudbe.posudi(c.getId(), k.getId());

        List<Par<String, Long>> top = posudbe.topNajposudivanijihPar(1);

        assertEquals("Zlatarovo zlato", top.get(0).getPrvi());
        assertEquals(2L, top.get(0).getDrugi().longValue());
    }

    @Test
    void clanServisVracaRezultat() {
        ClanServis clanovi = new ClanServis();
        Clan c = clanovi.registriraj("Ana", "Anić", "ana@mail.hr", VrstaClana.STUDENT);

        assertTrue(clanovi.pokusajDohvatiti(c.getId()).isUspjeh());

        Rezultat<Clan> los = clanovi.pokusajDohvatiti(99999);
        assertFalse(los.isUspjeh());
        assertEquals("Član s id-em 99999 ne postoji.", los.getPoruka());
    }
}