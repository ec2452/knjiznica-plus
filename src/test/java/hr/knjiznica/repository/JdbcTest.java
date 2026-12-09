package hr.knjiznica.repository;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PristupBaziException;
import hr.knjiznica.exception.PublikacijaNedostupnaException;
import hr.knjiznica.model.*;
import hr.knjiznica.service.ClanServis;
import hr.knjiznica.service.KatalogServis;
import hr.knjiznica.service.PosudbaServis;
import hr.knjiznica.util.DatabaseConnection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JdbcTest {

    @TempDir
    Path tmp;

    private DatabaseConnection baza;
    private KnjiznicaBaza kb;

    @BeforeEach
    void postavi() throws Exception {
        baza = DatabaseConnection.zaDatoteku(tmp.resolve("test.db"));
        kb = new KnjiznicaBaza(baza);
    }

    // ---------- pomoćne metode ----------

    private Knjiga knjiga(String naslov, String isbn) {
        return new Knjiga(naslov, 2000, "Autor", isbn, 100, "Roman");
    }

    private Clan clan(String email) {
        return new Clan("Ime", "Prezime", email, VrstaClana.REDOVNI);
    }

    private long broji(String tablica) throws Exception {
        try (Connection veza = baza.otvori();
             Statement izjava = veza.createStatement();
             ResultSet rezultat = izjava.executeQuery("SELECT COUNT(*) FROM " + tablica)) {
            rezultat.next();
            return rezultat.getLong(1);
        }
    }

    private void izvrsi(String sql) throws Exception {
        try (Connection veza = baza.otvori(); Statement izjava = veza.createStatement()) {
            izjava.execute(sql);
        }
    }

    // ---------- shema i veza ----------

    @Test
    void shemaSeStvaraAPonovnaInicijalizacijaJeSigurna() throws Exception {
        baza.inicijaliziraj();
        baza.inicijaliziraj();

        List<String> tablice = new ArrayList<>();
        try (Connection veza = baza.otvori();
             Statement izjava = veza.createStatement();
             ResultSet rezultat = izjava.executeQuery(
                     "SELECT name FROM sqlite_master WHERE type = 'table' "
                             + "AND name NOT LIKE 'sqlite_%' ORDER BY name")) {
            while (rezultat.next()) {
                tablice.add(rezultat.getString(1));
            }
        }
        assertEquals(List.of("clan", "posudba", "publikacija"), tablice);
    }

    @Test
    void zaDatotekuStvaraNepostojecuMapu() throws Exception {
        DatabaseConnection duboko = DatabaseConnection.zaDatoteku(tmp.resolve("a").resolve("b").resolve("x.db"));

        KnjiznicaBaza nova = new KnjiznicaBaza(duboko);

        assertEquals(0, nova.publikacije().count());
    }

    @Test
    void neispravanUrlIliMapaBacajuPristupBaziException() {
        assertThrows(PristupBaziException.class,
                () -> new DatabaseConnection("jdbc:nepostojeci:x").otvori());
        assertThrows(PristupBaziException.class,
                () -> new DatabaseConnection("jdbc:sqlite:/nepostojeca_mapa_xyz/dublje/baza.db").otvori());
        assertThrows(NeispravanUnosException.class, () -> new DatabaseConnection("  "));
    }

    // ---------- CRUD ----------

    @Test
    void sveTriVrstePublikacijeSeCuvajuIVracaju() throws Exception {
        Knjiga k = knjiga("Na Drini ćuprija", "111");
        Casopis c = new Casopis("Čovjek i prostor", 2024, 7, 3);
        DVD d = new DVD("Čudesna šuma", 1999, 90, "Žarko Čvrljak");
        kb.publikacije().save(k);
        kb.publikacije().save(c);
        kb.publikacije().save(d);

        List<Publikacija> sve = kb.publikacije().findAll();

        assertEquals(3, sve.size());
        Knjiga k2 = (Knjiga) kb.publikacije().findById(k.getId()).orElseThrow();
        assertEquals("Na Drini ćuprija", k2.getNaslov());
        assertEquals("Autor", k2.getAutor());
        assertEquals("111", k2.getIsbn());
        assertEquals(100, k2.getBrojStranica());
        assertTrue(k2.isDostupna());
        Casopis c2 = (Casopis) kb.publikacije().findById(c.getId()).orElseThrow();
        assertEquals(7, c2.getBrojIzdanja());
        assertEquals(3, c2.getMjesecIzdanja());
        DVD d2 = (DVD) kb.publikacije().findById(d.getId()).orElseThrow();
        assertEquals("Žarko Čvrljak", d2.getRedatelj());
        assertEquals(90, d2.getTrajanjeMinuta());
        assertTrue(kb.publikacije().findById(-1).isEmpty());
    }

    @Test
    void podaciPreziveNovoPokretanje() throws Exception {
        Clan c = clan("a@mail.hr");
        kb.publikacije().save(knjiga("Prva", "1"));
        kb.clanovi().save(c);

        KnjiznicaBaza nakonRestarta = new KnjiznicaBaza(DatabaseConnection.zaDatoteku(tmp.resolve("test.db")));

        assertEquals(1, nakonRestarta.publikacije().count());
        Clan vraceni = nakonRestarta.clanovi().findById(c.getId()).orElseThrow();
        assertEquals("a@mail.hr", vraceni.getEmail());
        assertEquals(c.getDatumUclanjenja(), vraceni.getDatumUclanjenja());
        assertEquals(VrstaClana.REDOVNI, vraceni.getVrsta());
    }

    @Test
    void ponovnoSpremanjeAzuriraPostojeciZapis() throws Exception {
        Knjiga k = knjiga("Stari naslov", "1");
        kb.publikacije().save(k);

        k.setNaslov("Novi naslov");
        kb.publikacije().save(k);

        assertEquals(1, kb.publikacije().count());
        assertEquals("Novi naslov", kb.publikacije().findById(k.getId()).orElseThrow().getNaslov());
    }

    @Test
    void brisanjeVracaTrueSamoJednom() throws Exception {
        Knjiga k = knjiga("Prva", "1");
        kb.publikacije().save(k);

        assertTrue(kb.publikacije().deleteById(k.getId()));
        assertFalse(kb.publikacije().deleteById(k.getId()));
        assertEquals(0, kb.publikacije().count());
    }

    @Test
    void pretragaPoIsbnuIEmailu() throws Exception {
        kb.publikacije().save(knjiga("Prva", "978-1"));
        kb.clanovi().save(clan("ana@mail.hr"));

        assertEquals("Prva", kb.publikacije().findByIsbn("978-1").orElseThrow().getNaslov());
        assertTrue(kb.publikacije().findByIsbn("nema").isEmpty());
        assertTrue(kb.clanovi().findByEmail("ANA@MAIL.HR").isPresent());
    }

    // ---------- ograničenja ----------

    @Test
    void isbnJeUBaziJedinstven() throws Exception {
        kb.publikacije().save(knjiga("Prva", "111"));

        PristupBaziException ex = assertThrows(PristupBaziException.class,
                () -> kb.publikacije().save(knjiga("Druga", "111")));

        assertTrue(ex.getCause() instanceof SQLException); // izvorna greška je sačuvana kao uzrok
        assertEquals(1, kb.publikacije().count());
    }

    @Test
    void emailJeJedinstvenBezObziraNaVelicinuSlova() throws Exception {
        kb.clanovi().save(clan("ana@mail.hr"));

        assertThrows(PristupBaziException.class, () -> kb.clanovi().save(clan("ANA@mail.hr")));
        assertEquals(1, kb.clanovi().count());
    }

    @Test
    void straniKljucSePostuje() throws Exception {
        Knjiga k = knjiga("Prva", "1");
        Clan c = clan("a@mail.hr");
        Posudba bezRoditelja = new Posudba(k, c); // k i c nisu spremljeni u bazu

        assertThrows(PristupBaziException.class, () -> kb.posudbe().save(bezRoditelja));

        // posuđenu publikaciju nije moguće obrisati
        Knjiga k2 = knjiga("Druga", "2");
        Clan c2 = clan("b@mail.hr");
        kb.publikacije().save(k2);
        kb.clanovi().save(c2);
        kb.posudbe().save(new Posudba(k2, c2));

        assertThrows(PristupBaziException.class, () -> kb.publikacije().deleteById(k2.getId()));
        assertEquals(1, kb.publikacije().count());
    }

    @Test
    void ogranicenjaShemeSpjecavajNeispravneZapise() throws Exception {
        // knjiga bez autora, ISBN-a i broja stranica
        assertThrows(SQLException.class, () -> izvrsi(
                "INSERT INTO publikacija (id, vrsta, naslov, godina) VALUES (1, 'KNJIGA', 'Bez autora', 2000)"));
        // nepoznata vrsta
        assertThrows(SQLException.class, () -> izvrsi(
                "INSERT INTO publikacija (id, vrsta, naslov, godina) VALUES (2, 'STRIP', 'x', 2000)"));
        // prazan naslov
        assertThrows(SQLException.class, () -> izvrsi(
                "INSERT INTO publikacija (id, vrsta, naslov, godina, trajanje, redatelj) "
                        + "VALUES (3, 'DVD', '   ', 2000, 90, 'R')"));

        // ispravan redak bez stupca "dostupna": primjenjuje se zadana vrijednost 1
        izvrsi("INSERT INTO publikacija (id, vrsta, naslov, godina, trajanje, redatelj) "
                + "VALUES (4, 'DVD', 'Film', 2000, 90, 'R')");
        assertTrue(kb.publikacije().findById(4).orElseThrow().isDostupna());
    }

    // ---------- SQL injection ----------

    @Test
    void pripremljeniUpitiSpjecavajSqlInjectionIPosebniZnakoviSuObicni() throws Exception {
        kb.publikacije().save(knjiga("Drina", "1"));
        kb.publikacije().save(knjiga("100% posto", "2"));
        kb.publikacije().save(knjiga("1000 godina", "3"));
        kb.publikacije().save(knjiga("pod_crtom", "4"));
        kb.publikacije().save(knjiga("podacrtom", "5"));

        assertEquals(0, kb.publikacije().findByNaslov("' OR '1'='1").size());
        assertEquals(0, kb.publikacije().findByNaslov("'; DROP TABLE publikacija; --").size());
        assertEquals(5, kb.publikacije().count()); // tablica je i dalje tu
        assertEquals(1, kb.publikacije().findByNaslov("dri").size());
        assertEquals(1, kb.publikacije().findByNaslov("100%").size()); // % je običan znak
        assertEquals(1, kb.publikacije().findByNaslov("pod_crt").size()); // _ je običan znak
    }

    // ---------- batch ----------

    @Test
    void skupnoSpremanjeSpremaSveUJednojTransakciji() throws Exception {
        List<Publikacija> mnogo = new ArrayList<>();
        for (int i = 1; i <= 500; i++) {
            mnogo.add(new Casopis("Časopis " + i, 2000, i, 1 + i % 12));
        }

        int spremljeno = kb.publikacije().saveAll(mnogo);

        assertEquals(500, spremljeno);
        assertEquals(500, kb.publikacije().count());
    }

    @Test
    void skupnoSpremanjeJeAtomarno() throws Exception {
        List<Publikacija> popis = List.of(knjiga("Prva", "1"), knjiga("Druga", "2"), knjiga("Treća", "2"));

        assertThrows(PristupBaziException.class, () -> kb.publikacije().saveAll(popis));

        assertEquals(0, kb.publikacije().count()); // nije ostalo ni prvih dvoje
    }

    // ---------- transakcije ----------

    @Test
    void transakcijaPosudbeUpisujePosudbuIOznacavaPublikacijuNedostupnom() throws Exception {
        Clan c = clan("a@mail.hr");
        Knjiga k = knjiga("Prva", "1");
        kb.clanovi().save(c);
        kb.publikacije().save(k);
        Posudba p = new Posudba(k, c);

        kb.posudbe().zabiljeziPosudbu(p);

        assertEquals(1, broji("posudba"));
        assertFalse(kb.publikacije().findById(k.getId()).orElseThrow().isDostupna());
        assertEquals(1, kb.posudbe().aktivnePosudbeClana(c.getId()).size());
    }

    @Test
    void neuspjehDrugogKorakaPonistavaPrviKorak() throws Exception {
        Clan c = clan("a@mail.hr");
        Knjiga k = knjiga("Prva", "1");
        kb.clanovi().save(c);
        kb.publikacije().save(k);

        // "netko drugi" je u međuvremenu posudio istu knjigu i to je upisano u bazu
        Knjiga kopija = (Knjiga) kb.publikacije().findById(k.getId()).orElseThrow();
        k.posudi();
        kb.publikacije().save(k);

        Posudba p = new Posudba(kopija, c); // u memoriji kopija još izgleda slobodno

        assertThrows(PublikacijaNedostupnaException.class, () -> kb.posudbe().zabiljeziPosudbu(p));

        assertEquals(0, broji("posudba")); // korak 1 (upis posudbe) je poništen
    }

    @Test
    void greskaBazeUDrugomKorakuPonistavaPrviKorak() throws Exception {
        Clan c = clan("a@mail.hr");
        Knjiga k = knjiga("Prva", "1");
        kb.clanovi().save(c);
        kb.publikacije().save(k);
        // okidač koji svaku izmjenu publikacije prekida s greškom: korak 2 će sigurno pasti
        izvrsi("CREATE TRIGGER blokiraj BEFORE UPDATE ON publikacija "
                + "BEGIN SELECT RAISE(ABORT, 'blokirano za test'); END");
        Posudba p = new Posudba(k, c);

        PristupBaziException ex = assertThrows(PristupBaziException.class,
                () -> kb.posudbe().zabiljeziPosudbu(p));

        assertTrue(ex.getMessage().contains("blokirano"));
        assertEquals(0, broji("posudba"));
        assertTrue(kb.publikacije().findById(k.getId()).orElseThrow().isDostupna());
    }

    @Test
    void transakcijaVracanjaUpisujeDatumIOslobadjaPublikaciju() throws Exception {
        Clan c = clan("a@mail.hr");
        Knjiga k = knjiga("Prva", "1");
        kb.clanovi().save(c);
        kb.publikacije().save(k);
        Posudba p = new Posudba(k, c);
        kb.posudbe().zabiljeziPosudbu(p);

        p.vrati();
        kb.posudbe().zabiljeziVracanje(p);

        assertTrue(kb.publikacije().findById(k.getId()).orElseThrow().isDostupna());
        assertTrue(kb.posudbe().findById(p.getId()).orElseThrow().isVracena());
        assertEquals(0, kb.posudbe().aktivnePosudbeClana(c.getId()).size());
    }

    @Test
    void vracanjeNevracenePosudbeSeOdbija() throws Exception {
        Posudba p = new Posudba(knjiga("Prva", "1"), clan("a@mail.hr"));

        assertThrows(NeispravanUnosException.class, () -> kb.posudbe().zabiljeziVracanje(p));
    }

    // ---------- servisi <-> baza ----------

    @Test
    void stanjeServisaSeSpremaIUcitavaKrozBazu() throws Exception {
        KatalogServis katalog = new KatalogServis();
        ClanServis clanovi = new ClanServis();
        PosudbaServis posudbe = new PosudbaServis(katalog, clanovi);
        Knjiga drina = knjiga("Na Drini ćuprija", "1");
        Knjiga avlija = knjiga("Prokleta avlija", "2");
        katalog.dodaj(drina);
        katalog.dodaj(avlija);
        katalog.dodaj(new DVD("Inception", 2010, 148, "Nolan"));
        Clan marko = clanovi.registriraj("Marko", "Horvat", "marko@mail.hr", VrstaClana.REDOVNI);
        Clan ana = clanovi.registriraj("Ana", "Anić", "ana@mail.hr", VrstaClana.STUDENT);
        posudbe.posudi(marko.getId(), drina.getId(), LocalDate.now().minusDays(30));
        Posudba anina = posudbe.posudi(ana.getId(), avlija.getId());
        posudbe.vrati(anina.getId());

        kb.spremiSve(katalog, clanovi, posudbe);

        KatalogServis k2 = new KatalogServis();
        ClanServis c2 = new ClanServis();
        PosudbaServis p2 = new PosudbaServis(k2, c2);
        new KnjiznicaBaza(DatabaseConnection.zaDatoteku(tmp.resolve("test.db"))).ucitajSve(k2, c2, p2);

        assertEquals(3, k2.velicina());
        assertEquals(2, c2.broj());
        assertEquals(2, p2.svePosudbe().size());
        assertEquals(1, p2.sveAktivnePosudbe().size());
        assertEquals(1, p2.posudbeUKasnjenju().size());
        assertEquals(0.90, p2.posudbeUKasnjenju().get(0).iznosZakasnine(), 0.0001);
        assertFalse(k2.pronadiPoId(drina.getId()).orElseThrow().isDostupna());
        Posudba aktivna = p2.sveAktivnePosudbe().get(0);
        assertSame(k2.pronadiPoId(drina.getId()).orElseThrow(), aktivna.getPublikacija());
        assertSame(c2.dohvati(marko.getId()), aktivna.getClan());
    }

    @Test
    void ucitaniZapisiPodizuBrojacIdEva() {
        new Knjiga(900000, "Iz baze", 2000, "A", "x900", 10, "R", true);

        Knjiga nova = new Knjiga("Nova", 2000, "A", "x901", 10, "R");

        assertTrue(nova.getId() > 900000);
    }
}