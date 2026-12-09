package hr.knjiznica.ui;

import hr.knjiznica.exception.KnjiznicaException;
import hr.knjiznica.io.Postavke;
import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.VrstaClana;
import hr.knjiznica.util.DatabaseConnection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Provjerava da memorija i baza ostaju usklađene kad zapis u bazu ne uspije:
 * promjena u memoriji mora biti poništena (memorija se vraća na stanje iz baze).
 *
 * <p>Greška baze se izaziva tako da se baza mijenja "iza leđa" konteksta (izravnim SQL-om),
 * pa memorija prihvati promjenu, a baza je odbije.
 */
class KnjiznicaKontekstTest {

    @TempDir
    Path mapa;

    private Path datotekaBaze;
    private KnjiznicaKontekst kontekst;

    @BeforeEach
    void otvoriKontekst() throws Exception {
        datotekaBaze = mapa.resolve("test.db");
        kontekst = KnjiznicaKontekst.otvori(datotekaBaze, Postavke.zadane());
    }

    @Test
    void posudbaKojuBazaOdbijePonistavaSeUMemoriji() throws Exception {
        Knjiga knjiga = new Knjiga("Proces", 1925, "Franz Kafka", "isbn-1", 255, "Roman");
        kontekst.dodajPublikaciju(knjiga);
        // Član postoji samo u memoriji (zaobilazimo kontekst), pa ga baza odbija kao strani ključ.
        Clan duh = kontekst.clanovi().registriraj("Duh", "Clan", "duh@mail.hr", VrstaClana.STUDENT);

        assertThrows(KnjiznicaException.class, () -> kontekst.posudi(duh.getId(), knjiga.getId()));

        assertEquals(0, kontekst.posudbe().sveAktivnePosudbe().size());
        assertTrue(kontekst.katalog().pronadiPoId(knjiga.getId()).orElseThrow().isDostupna(),
                "publikacija mora ostati dostupna");
    }

    @Test
    void vracanjeKojeBazaOdbijePonistavaSeUMemoriji() throws Exception {
        Knjiga knjiga = new Knjiga("Stranac", 1942, "Albert Camus", "isbn-2", 123, "Roman");
        kontekst.dodajPublikaciju(knjiga);
        Clan clan = kontekst.registrirajClana("Ana", "Horvat", "ana@mail.hr", VrstaClana.REDOVNI);
        Posudba posudba = kontekst.posudi(clan.getId(), knjiga.getId());

        // Netko je "iza leđa" promijenio bazu: publikacija je u bazi označena dostupnom.
        izvrsiSql("UPDATE publikacija SET dostupna = 1 WHERE id = " + knjiga.getId());

        assertThrows(KnjiznicaException.class, () -> kontekst.vrati(posudba.getId()));

        assertEquals(1, kontekst.posudbe().aktivnePosudbe(clan.getId()).size(),
                "posudba mora ostati aktivna jer vraćanje nije spremljeno");
    }

    @Test
    void izmjenaClanaKojuBazaOdbijeVracaStariPodatak() throws Exception {
        Clan ana = kontekst.registrirajClana("Ana", "Horvat", "ana@mail.hr", VrstaClana.STUDENT);
        // E-pošta je zauzeta samo u bazi (nije u memoriji), pa UNIQUE u bazi odbija izmjenu.
        izvrsiSql("INSERT INTO clan (id, ime, prezime, email, vrsta, datum_uclanjenja) "
                + "VALUES (9999, 'Vanjski', 'Clan', 'zauzeto@mail.hr', 'STUDENT', '2024-01-01')");

        assertThrows(KnjiznicaException.class, () -> kontekst.izmijeniClana(
                ana.getId(), "Ana", "Horvat", "zauzeto@mail.hr", VrstaClana.STUDENT));

        assertEquals("ana@mail.hr", kontekst.clanovi().dohvati(ana.getId()).getEmail());
    }

    @Test
    void redCekanjaPrezivljavaPonistavanje() throws Exception {
        Knjiga zauzeta = new Knjiga("Kuga", 1947, "Albert Camus", "isbn-3", 308, "Roman");
        kontekst.dodajPublikaciju(zauzeta);
        Clan posudivac = kontekst.registrirajClana("Iva", "Babic", "iva@mail.hr", VrstaClana.STUDENT);
        kontekst.posudi(posudivac.getId(), zauzeta.getId());   // publikacija je sada zauzeta
        Clan prvi = kontekst.registrirajClana("Luka", "Maric", "luka@mail.hr", VrstaClana.STUDENT);
        kontekst.posudbe().staviURed(prvi.getId(), zauzeta.getId());

        Knjiga knjiga = new Knjiga("Parfem", 1985, "Patrick Suskind", "isbn-4", 263, "Roman");
        kontekst.dodajPublikaciju(knjiga);
        Clan duh = kontekst.clanovi().registriraj("Duh", "Clan", "duh@mail.hr", VrstaClana.STUDENT);
        assertThrows(KnjiznicaException.class, () -> kontekst.posudi(duh.getId(), knjiga.getId()));

        assertEquals(1, kontekst.posudbe().redCekanja(zauzeta.getId()).size());
    }

    @Test
    void uspjesnaPosudbaOstajeUMemorijiIUBazi() throws Exception {
        Knjiga knjiga = new Knjiga("Hobit", 1937, "J. R. R. Tolkien", "isbn-5", 310, "Fantastika");
        kontekst.dodajPublikaciju(knjiga);
        Clan clan = kontekst.registrirajClana("Petra", "Juric", "petra@mail.hr", VrstaClana.STUDENT);
        kontekst.posudi(clan.getId(), knjiga.getId());

        KnjiznicaKontekst ponovno = KnjiznicaKontekst.otvori(datotekaBaze, Postavke.zadane());
        assertEquals(1, ponovno.posudbe().sveAktivnePosudbe().size());
    }

    private void izvrsiSql(String sql) throws SQLException, KnjiznicaException {
        try (Connection veza = DatabaseConnection.zaDatoteku(datotekaBaze).otvori();
             PreparedStatement izjava = veza.prepareStatement(sql)) {
            izjava.executeUpdate();
        }
    }
}