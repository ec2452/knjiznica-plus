package hr.knjiznica.exception;

import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.VrstaClana;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class IznimkeTest {

    private Knjiga novaKnjiga() {
        return new Knjiga("Testna knjiga", 2020, "Autor", "123", 100, "Roman");
    }

    @Test
    void publikacijaNedostupnaSeBacaKadJeVecPosudena() throws Exception {
        Knjiga knjiga = novaKnjiga();
        knjiga.posudi();

        PublikacijaNedostupnaException ex = assertThrows(
                PublikacijaNedostupnaException.class, knjiga::posudi);

        assertEquals("Publikacija 'Testna knjiga' nije dostupna.", ex.getMessage());
    }

    @Test
    void neispravanUnosZaPrazanNaslov() {
        NeispravanUnosException ex = assertThrows(NeispravanUnosException.class,
                () -> new Knjiga("", 2020, "Autor", "123", 100, "Roman"));

        assertEquals("Naslov ne smije biti prazan.", ex.getMessage());
    }

    @Test
    void neispravanUnosZaLosuEmailAdresu() {
        NeispravanUnosException ex = assertThrows(NeispravanUnosException.class,
                () -> new Clan("Ana", "Anić", "nijeEmail", VrstaClana.STUDENT));

        assertEquals("E-pošta nije ispravna.", ex.getMessage());
    }

    @Test
    void neispravanUnosZaNegativnuGodinu() {
        NeispravanUnosException ex = assertThrows(NeispravanUnosException.class,
                () -> new Knjiga("Naslov", -5, "Autor", "123", 100, "Roman"));

        assertTrue(ex.getMessage().startsWith("Godina izdanja"));
    }

    @Test
    void neispravanUnosJeNeprovjerenaIznimka() {
        assertTrue(RuntimeException.class.isAssignableFrom(NeispravanUnosException.class));
        assertFalse(KnjiznicaException.class.isAssignableFrom(NeispravanUnosException.class));
    }

    @Test
    void clanNePostojiImaIspravnuPoruku() {
        ClanNePostojiException ex = new ClanNePostojiException(42);

        assertEquals("Član s id-em 42 ne postoji.", ex.getMessage());
    }

    @Test
    void prekoracenLimitImaIspravnuPoruku() {
        PrekoracenLimitPosudbiException ex = new PrekoracenLimitPosudbiException(5);

        assertEquals("Član je dosegao najveći dopušteni broj posudbi (5).", ex.getMessage());
    }

    @Test
    void pristupBaziCuvaIzvorniUzrok() {
        SQLException uzrok = new SQLException("Veza nije uspostavljena");

        PristupBaziException ex = new PristupBaziException("Greška pri čitanju.", uzrok);

        assertEquals("Greška pri čitanju.", ex.getMessage());
        assertSame(uzrok, ex.getCause());
    }

    @Test
    void provjereneIznimkeNasljedujuOsnovnuIznimku() {
        assertTrue(KnjiznicaException.class.isAssignableFrom(PublikacijaNedostupnaException.class));
        assertTrue(KnjiznicaException.class.isAssignableFrom(ClanNePostojiException.class));
        assertTrue(KnjiznicaException.class.isAssignableFrom(PrekoracenLimitPosudbiException.class));
        assertTrue(KnjiznicaException.class.isAssignableFrom(PristupBaziException.class));
        assertTrue(Exception.class.isAssignableFrom(KnjiznicaException.class));
        assertFalse(RuntimeException.class.isAssignableFrom(KnjiznicaException.class));
    }
}