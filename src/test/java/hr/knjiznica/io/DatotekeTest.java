package hr.knjiznica.io;

import hr.knjiznica.exception.DatotekaException;
import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PrekoracenLimitPosudbiException;
import hr.knjiznica.model.*;
import hr.knjiznica.service.ClanServis;
import hr.knjiznica.service.KatalogServis;
import hr.knjiznica.service.PosudbaServis;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DatotekeTest {

    @TempDir
    Path tmp;

    private KatalogServis katalog;
    private ClanServis clanovi;
    private PosudbaServis posudbe;

    @BeforeEach
    void postavi() {
        katalog = new KatalogServis();
        clanovi = new ClanServis();
        posudbe = new PosudbaServis(katalog, clanovi);
    }

    private Knjiga dodajKnjigu(String naslov, String isbn) {
        Knjiga k = new Knjiga(naslov, 2000, "Autor", isbn, 100, "Roman");
        katalog.dodaj(k);
        return k;
    }

    private Clan noviClan(String ime, String email) {
        return clanovi.registriraj(ime, "Prezime", email, VrstaClana.REDOVNI);
    }

    // ---------- CSV pomoćnik ----------

    @Test
    void csvPodijeliPostujeNavodnike() {
        assertEquals(List.of("a", "b;c", "d\"e", ""), CsvPomocnik.podijeli("a;\"b;c\";\"d\"\"e\";"));
    }

    @Test
    void csvZapisIcitanjeSuIstoVrijednost() {
        List<String> polja = List.of("Šuma; \"Striborova\"", "običan", "", "đ;ž");
        assertEquals(polja, CsvPomocnik.podijeli(CsvPomocnik.spoji(polja)));
    }

    @Test
    void csvNezatvoreniNavodniciBacajuIznimku() {
        assertThrows(NeispravanUnosException.class, () -> CsvPomocnik.podijeli("a;\"b"));
    }

    // ---------- CSV izvoz i uvoz ----------

    @Test
    void izvozIUvozVracajSveUkljucujuciPosebneZnakove() throws Exception {
        katalog.dodaj(new Knjiga("Šuma; \"Striborova\" šuma", 1916, "Ivana Brlić-Mažuranić", "111", 200, "Bajka"));
        katalog.dodaj(new Casopis("Čovjek i prostor", 2024, 7, 3));
        katalog.dodaj(new DVD("Čudesna šuma", 1999, 90, "Žarko Čvrljak"));
        Path csv = tmp.resolve("katalog.csv");

        assertEquals(3, CsvIzvoz.izvezi(csv, katalog.getSve()));
        assertTrue(Files.readString(csv, StandardCharsets.UTF_8).contains("Brlić-Mažuranić"));

        KatalogServis novi = new KatalogServis();
        CsvUvoz.RezultatUvoza rezultat = CsvUvoz.uvezi(csv, novi);

        assertEquals(3, rezultat.uvezeno());
        assertFalse(rezultat.imaGresaka());
        assertEquals(List.of("Čovjek i prostor", "Čudesna šuma", "Šuma; \"Striborova\" šuma"),
                novi.getSve().stream().map(Publikacija::getNaslov).sorted().toList());
        Knjiga knjiga = novi.samoVrste(Knjiga.class).get(0);
        assertEquals("Ivana Brlić-Mažuranić", knjiga.getAutor());
        assertEquals("111", knjiga.getIsbn());
        assertEquals(1, novi.samoVrste(Casopis.class).size());
        assertEquals("Žarko Čvrljak", novi.samoVrste(DVD.class).get(0).getRedatelj());
    }

    @Test
    void izvozImaZaglavljeIJedanRedPoPublikaciji() throws Exception {
        dodajKnjigu("Prva", "1");
        dodajKnjigu("Druga", "2");
        Path csv = tmp.resolve("katalog.csv");

        CsvIzvoz.izvezi(csv, katalog.getSve());

        List<String> linije = Files.readAllLines(csv, StandardCharsets.UTF_8);
        assertEquals(3, linije.size());
        assertEquals(CsvIzvoz.ZAGLAVLJE, linije.get(0));
    }

    @Test
    void izvozStvaraNepostojecuMapu() throws Exception {
        dodajKnjigu("Prva", "1");
        Path csv = tmp.resolve("podmapa").resolve("katalog.csv");

        CsvIzvoz.izvezi(csv, katalog.getSve());

        assertTrue(Files.exists(csv));
    }

    @Test
    void uvozPreskacePogresneRetkeIPrijavljujeIh() throws Exception {
        String sadrzaj = String.join("\n",
                CsvIzvoz.ZAGLAVLJE,
                "KNJIGA;Prva;2000;Autor;111;100;Roman;;;;",
                "KNJIGA;Druga;dvijetisuće;Autor;222;100;Roman;;;;",
                "STRIP;Treća;2000;;;;;;;;",
                "KNJIGA;Četvrta;2000",
                "KNJIGA;Peta;2001;Autor;111;100;Roman;;;;",
                "",
                "DVD;Film;2010;;;;;;;148;Redatelj");
        Path csv = tmp.resolve("lose.csv");
        Files.writeString(csv, sadrzaj, StandardCharsets.UTF_8);

        CsvUvoz.RezultatUvoza rezultat = CsvUvoz.uvezi(csv, katalog);

        assertEquals(2, rezultat.uvezeno());
        assertEquals(4, rezultat.greske().size());
        assertTrue(rezultat.greske().get(0).startsWith("Redak 3:"));
        assertTrue(rezultat.greske().get(1).startsWith("Redak 4:"));
        assertTrue(rezultat.greske().get(2).startsWith("Redak 5:"));
        assertTrue(rezultat.greske().get(3).startsWith("Redak 6:"));
        assertEquals(2, katalog.velicina());
    }

    @Test
    void uvozPrepoznajeBomIBezZaglavlja() throws Exception {
        Path csv = tmp.resolve("bom.csv");
        Files.writeString(csv, "\uFEFFKNJIGA;Prva;2000;Autor;111;100;Roman;;;;\n", StandardCharsets.UTF_8);

        CsvUvoz.RezultatUvoza rezultat = CsvUvoz.uvezi(csv, katalog);

        assertEquals(1, rezultat.uvezeno());
        assertFalse(rezultat.imaGresaka());
    }

    @Test
    void uvozNepostojeceDatotekeBacaDatotekaException() {
        DatotekaException ex = assertThrows(DatotekaException.class,
                () -> CsvUvoz.uvezi(tmp.resolve("nema.csv"), katalog));

        assertTrue(ex.getMessage().contains("ne postoji"));
    }

    @Test
    void uvozPraznaDatotekaBacaDatotekaException() throws Exception {
        Path prazna = Files.createFile(tmp.resolve("prazna.csv"));

        DatotekaException ex = assertThrows(DatotekaException.class, () -> CsvUvoz.uvezi(prazna, katalog));

        assertTrue(ex.getMessage().contains("prazna"));
    }

    @Test
    void uvozMapeBacaDatotekaException() {
        assertThrows(DatotekaException.class, () -> CsvUvoz.uvezi(tmp, katalog));
    }

    @Test
    void uvozDatotekeKojaNijeUtf8BacaDatotekaExceptionSUzrokom() throws Exception {
        Path lose = tmp.resolve("windows1250.csv");
        // 0xE8 je "č" u Windows-1250, ali u UTF-8 je to neispravan slijed bajtova
        Files.write(lose, new byte[]{'K', 'N', (byte) 0xE8, '\n', 'x', '\n'});

        DatotekaException ex = assertThrows(DatotekaException.class, () -> CsvUvoz.uvezi(lose, katalog));

        assertTrue(ex.getMessage().contains("UTF-8"));
        assertNotNull(ex.getCause());
    }

    // ---------- Izvještaj ----------

    @Test
    void izvjestajImaDatumUNazivuISadrzaj() throws Exception {
        Clan clan = noviClan("Marko", "marko@mail.hr");
        Knjiga knjiga = dodajKnjigu("Na Drini ćuprija", "1");
        posudbe.posudi(clan.getId(), knjiga.getId(), LocalDate.now().minusDays(30));

        Path izvjestaj = IzvjestajPisac.napisi(tmp.resolve("izvjestaji"), posudbe);

        assertEquals(IzvjestajPisac.imeDatoteke(LocalDate.now()), izvjestaj.getFileName().toString());
        String tekst = Files.readString(izvjestaj, StandardCharsets.UTF_8);
        assertTrue(tekst.contains("IZVJEŠTAJ O POSUDBAMA"));
        assertTrue(tekst.contains("Na Drini ćuprija"));
        assertTrue(tekst.contains("POSUDBE U KAŠNJENJU (1)"));
        assertTrue(tekst.contains("Ukupna zakasnina: 0,90 EUR"));
    }

    @Test
    void imeIzvjestajaSadrziDatum() {
        assertEquals("izvjestaj_posudbe_2026-12-05.txt", IzvjestajPisac.imeDatoteke(LocalDate.of(2026, 12, 5)));
    }

    @Test
    void izvjestajBezPosudbiJeIspravan() throws Exception {
        Path izvjestaj = IzvjestajPisac.napisi(tmp, posudbe);

        String tekst = Files.readString(izvjestaj, StandardCharsets.UTF_8);
        assertTrue(tekst.contains("AKTIVNE POSUDBE (0)"));
        assertTrue(tekst.contains("(nema)"));
    }

    // ---------- Serijalizacija ----------

    /** Priprema stanje: 3 publikacije, 3 člana, 2 posudbe (jedna vraćena) i red čekanja. */
    private Knjiga pripremiStanje() throws Exception {
        Knjiga drina = dodajKnjigu("Na Drini ćuprija", "1");
        Knjiga avlija = dodajKnjigu("Prokleta avlija", "2");
        katalog.dodaj(new DVD("Inception", 2010, 148, "Nolan"));
        Clan marko = noviClan("Marko", "marko@mail.hr");
        Clan ana = noviClan("Ana", "ana@mail.hr");
        Clan ivan = noviClan("Ivan", "ivan@mail.hr");

        posudbe.posudi(marko.getId(), drina.getId(), LocalDate.now().minusDays(30));
        Posudba anina = posudbe.posudi(ana.getId(), avlija.getId());
        posudbe.vrati(anina.getId());
        posudbe.staviURed(ivan.getId(), drina.getId());
        return drina;
    }

    @Test
    void sigurnosnaKopijaVracaCijeloStanjeUNovaPraznaServisa() throws Exception {
        Knjiga drina = pripremiStanje();
        Path datoteka = tmp.resolve("kopija.bin");
        SigurnosnaKopija.spremi(datoteka, katalog, clanovi, posudbe);

        KatalogServis k2 = new KatalogServis();
        ClanServis c2 = new ClanServis();
        PosudbaServis p2 = new PosudbaServis(k2, c2);
        SigurnosnaKopija.ucitaj(datoteka, k2, c2, p2);

        assertEquals(3, k2.velicina());
        assertEquals(3, c2.broj());
        assertEquals(2, p2.svePosudbe().size());
        assertEquals(1, p2.sveAktivnePosudbe().size());
        assertEquals(1, p2.posudbeUKasnjenju().size());
        assertEquals(1, p2.redCekanja(drina.getId()).size());
        assertEquals("Ivan", p2.redCekanja(drina.getId()).get(0).getIme());
        assertFalse(k2.pronadiPoId(drina.getId()).orElseThrow().isDostupna());
        assertEquals(List.of("Roman"), List.copyOf(k2.getZanrovi()));
    }

    @Test
    void poslijeVracanjaVezeMeduObjektimaSuIstiObjekti() throws Exception {
        Knjiga drina = pripremiStanje();
        Path datoteka = tmp.resolve("kopija.bin");
        SigurnosnaKopija.spremi(datoteka, katalog, clanovi, posudbe);

        KatalogServis k2 = new KatalogServis();
        ClanServis c2 = new ClanServis();
        PosudbaServis p2 = new PosudbaServis(k2, c2);
        SigurnosnaKopija.ucitaj(datoteka, k2, c2, p2);

        Posudba aktivna = p2.sveAktivnePosudbe().get(0);
        Publikacija izKataloga = k2.pronadiPoId(drina.getId()).orElseThrow();
        assertSame(izKataloga, aktivna.getPublikacija());
        assertSame(c2.dohvati(aktivna.getClan().getId()), aktivna.getClan());
        assertNotSame(drina, izKataloga); // vraćen je novi objekt, ne original
    }

    @Test
    void sigurnosnaKopijaZamjenjujeSadrzajPostojecihServisa() throws Exception {
        pripremiStanje();
        Path datoteka = tmp.resolve("kopija.bin");
        SigurnosnaKopija.spremi(datoteka, katalog, clanovi, posudbe);

        // "obriši iz programa": nakon kopije u katalog dodamo nešto što ne smije preživjeti vraćanje
        katalog.dodaj(new Casopis("Višak", 2024, 1, 1));
        assertEquals(4, katalog.velicina());

        SigurnosnaKopija.ucitaj(datoteka, katalog, clanovi, posudbe);

        assertEquals(3, katalog.velicina());
        assertTrue(katalog.getSve().stream().noneMatch(p -> p.getNaslov().equals("Višak")));
    }

    @Test
    void brojaciSeNeSpustajuIPodizuSeIznadVracenihId() {
        Knjiga a = new Knjiga("A", 2000, "Autor", "1", 10, "Roman");
        Publikacija.uskladiBrojac(a.getId() - 100); // niži broj ne smije smanjiti brojač
        Knjiga b = new Knjiga("B", 2000, "Autor", "2", 10, "Roman");
        assertEquals(a.getId() + 1, b.getId());

        Publikacija.uskladiBrojac(b.getId() + 500);
        Knjiga c = new Knjiga("C", 2000, "Autor", "3", 10, "Roman");
        assertEquals(b.getId() + 501, c.getId());
    }

    @Test
    void transientPoljeSeNeSpremaIPonovoSeIzracuna() throws Exception {
        pripremiStanje();
        StanjeKnjiznice stanje = new StanjeKnjiznice(katalog.getSve(), clanovi.sviClanovi(),
                posudbe.svePosudbe(), posudbe.sviRedoviCekanja());
        String sazetak = stanje.sazetak();
        assertTrue(stanje.jeSazetakIzracunat());

        ByteArrayOutputStream bajtovi = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bajtovi)) {
            out.writeObject(stanje);
        }
        StanjeKnjiznice vraceno;
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bajtovi.toByteArray()))) {
            vraceno = (StanjeKnjiznice) in.readObject();
        }

        assertFalse(vraceno.jeSazetakIzracunat()); // transient: nije vraćeno iz datoteke
        assertEquals(sazetak, vraceno.sazetak());   // ali se može ponovno izračunati
        assertTrue(vraceno.jeSazetakIzracunat());
    }

    @Test
    void ostecenaSigurnosnaKopijaBacaDatotekaException() throws Exception {
        Path tekst = tmp.resolve("tekst.bin");
        Files.writeString(tekst, "ovo nije sigurnosna kopija", StandardCharsets.UTF_8);
        Path prazna = Files.createFile(tmp.resolve("prazna.bin"));

        assertThrows(DatotekaException.class, () -> SigurnosnaKopija.ucitaj(tekst, katalog, clanovi, posudbe));
        assertThrows(DatotekaException.class, () -> SigurnosnaKopija.ucitaj(prazna, katalog, clanovi, posudbe));
        assertThrows(DatotekaException.class,
                () -> SigurnosnaKopija.ucitaj(tmp.resolve("nema.bin"), katalog, clanovi, posudbe));
    }

    @Test
    void serijaliziranObjektKojiNijeStanjeSeOdbija() throws Exception {
        Path datoteka = tmp.resolve("tudji.bin");
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(datoteka))) {
            out.writeObject("samo tekst");
        }

        DatotekaException ex = assertThrows(DatotekaException.class,
                () -> SigurnosnaKopija.ucitaj(datoteka, katalog, clanovi, posudbe));

        assertTrue(ex.getMessage().contains("ne sadrži sigurnosnu kopiju"));
    }

    @Test
    void filterOdbijaNedopustenuKlasu() throws Exception {
        Path datoteka = tmp.resolve("opasno.bin");
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(datoteka))) {
            out.writeObject(java.util.logging.Level.INFO); // klasa izvan dopuštenih
        }

        DatotekaException ex = assertThrows(DatotekaException.class,
                () -> SigurnosnaKopija.ucitaj(datoteka, katalog, clanovi, posudbe));

        assertTrue(ex.getMessage().contains("nedopuštene"));
    }

    // ---------- Postavke ----------

    @Test
    void nepostojecaDatotekaPostavkiDajeZadane() throws Exception {
        Postavke p = Postavke.ucitaj(tmp.resolve("nema.properties"));

        assertEquals(PosudbaServis.MAX_POSUDBI, p.getLimitPosudbi());
        assertEquals("jdbc:sqlite:knjiznica.db", p.getUrlBaze());
        assertEquals(Path.of("podaci"), p.getMapaIzvjestaja());
    }

    @Test
    void spremljenePostavkePonovnoSeUcitavaju() throws Exception {
        Path datoteka = tmp.resolve("knjiznica.properties");
        Postavke.spremiZadane(datoteka);

        Postavke p = Postavke.ucitaj(datoteka);

        assertEquals(PosudbaServis.MAX_POSUDBI, p.getLimitPosudbi());
        assertTrue(Files.readString(datoteka, StandardCharsets.UTF_8).contains("Knjižnica+"));
    }

    @Test
    void postavkeCitajuVlastiteVrijednosti() throws Exception {
        Path datoteka = tmp.resolve("knjiznica.properties");
        Files.writeString(datoteka, "# komentar\nlimit.posudbi=3\nmapa.izvjestaja=moji_izvjestaji\n",
                StandardCharsets.UTF_8);

        Postavke p = Postavke.ucitaj(datoteka);

        assertEquals(3, p.getLimitPosudbi());
        assertEquals(Path.of("moji_izvjestaji"), p.getMapaIzvjestaja());
        assertEquals("jdbc:sqlite:knjiznica.db", p.getUrlBaze()); // nedostaje, pa zadano
    }

    @Test
    void neispravnaVrijednostLimitaBacaIznimku() throws Exception {
        Path slovo = tmp.resolve("a.properties");
        Files.writeString(slovo, "limit.posudbi=abc\n", StandardCharsets.UTF_8);
        Path nula = tmp.resolve("b.properties");
        Files.writeString(nula, "limit.posudbi=0\n", StandardCharsets.UTF_8);

        assertThrows(DatotekaException.class, () -> Postavke.ucitaj(slovo));
        assertThrows(DatotekaException.class, () -> Postavke.ucitaj(nula));
    }

    @Test
    void limitIzPostavkiVrijediUPosudbi() throws Exception {
        Clan clan = noviClan("Marko", "marko@mail.hr");
        Knjiga prva = dodajKnjigu("Prva", "1");
        Knjiga druga = dodajKnjigu("Druga", "2");
        Knjiga treca = dodajKnjigu("Treća", "3");
        posudbe.setMaxPosudbi(2);

        posudbe.posudi(clan.getId(), prva.getId());
        posudbe.posudi(clan.getId(), druga.getId());

        assertThrows(PrekoracenLimitPosudbiException.class,
                () -> posudbe.posudi(clan.getId(), treca.getId()));
        assertThrows(NeispravanUnosException.class, () -> posudbe.setMaxPosudbi(0));
    }
}