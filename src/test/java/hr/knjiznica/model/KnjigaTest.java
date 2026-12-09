package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Validacija polja knjige (i zajedničke godine izdanja iz {@link Publikacija}), s graničnim vrijednostima. */
class KnjigaTest {

    private static Knjiga knjiga() {
        return new Knjiga("Proces", 1925, "Franz Kafka", "isbn-1", 255, "Roman");
    }

    @ParameterizedTest(name = "godina {0} je neispravna")
    @ValueSource(ints = {999, 0, -1, 1000_000})
    void godinaIzvanRasponaSeOdbija(int godina) {
        assertThrows(NeispravanUnosException.class, () -> knjiga().setGodinaIzdanja(godina));
    }

    @ParameterizedTest(name = "godina {0} je ispravna")
    @ValueSource(ints = {1000, 1001, 1925, 2000})
    void godinaUnutarRasponaSePrihvaca(int godina) {
        Knjiga k = knjiga();
        k.setGodinaIzdanja(godina);
        assertEquals(godina, k.getGodinaIzdanja());
    }

    @Test
    void trenutnaGodinaJeGornjaGranica() {
        int ovaGodina = Year.now().getValue();
        assertDoesNotThrow(() -> knjiga().setGodinaIzdanja(ovaGodina));
        assertThrows(NeispravanUnosException.class, () -> knjiga().setGodinaIzdanja(ovaGodina + 1));
    }

    @ParameterizedTest(name = "broj stranica {0} je neispravan")
    @ValueSource(ints = {0, -1, -100})
    void brojStranicaMoraBitiPozitivan(int stranice) {
        assertThrows(NeispravanUnosException.class, () -> knjiga().setBrojStranica(stranice));
    }

    @Test
    void jednaStranicaJeNajmanjeDopusteno() {
        Knjiga k = knjiga();
        k.setBrojStranica(1);
        assertEquals(1, k.getBrojStranica());
    }

    @ParameterizedTest(name = "tekst ''{0}'' se odbija")
    @ValueSource(strings = {"", " ", "   "})
    void prazniTekstoviSeOdbijaju(String tekst) {
        Knjiga k = knjiga();
        assertThrows(NeispravanUnosException.class, () -> k.setNaslov(tekst));
        assertThrows(NeispravanUnosException.class, () -> k.setAutor(tekst));
        assertThrows(NeispravanUnosException.class, () -> k.setIsbn(tekst));
    }

    @ParameterizedTest(name = "žanr ''{0}'' postaje Nepoznato")
    @ValueSource(strings = {"", " ", "   "})
    void prazanZanrPostajeNepoznato(String zanr) {
        Knjiga k = knjiga();
        k.setZanr(zanr);
        assertEquals("Nepoznato", k.getZanr());
    }

    @Test
    void nullSeOdbijaGdjeJeObavezanAliZanrJeNeobavezan() {
        Knjiga k = knjiga();
        assertThrows(NeispravanUnosException.class, () -> k.setNaslov(null));
        assertThrows(NeispravanUnosException.class, () -> k.setAutor(null));
        assertThrows(NeispravanUnosException.class, () -> k.setIsbn(null));
        k.setZanr(null);
        assertEquals("Nepoznato", k.getZanr());
    }

    @Test
    void neispravanKonstruktorNeStvaraKnjigu() {
        assertThrows(NeispravanUnosException.class,
                () -> new Knjiga("Proces", 1925, "Franz Kafka", "isbn-1", 0, "Roman"));
        assertThrows(NeispravanUnosException.class,
                () -> new Knjiga("", 1925, "Franz Kafka", "isbn-1", 255, "Roman"));
    }

    @Test
    void razmaciSeOdrezuju() {
        Knjiga k = new Knjiga("  Proces ", 1925, " Franz Kafka ", " isbn-9 ", 255, " Roman ");
        assertEquals("Proces", k.getNaslov());
        assertEquals("Franz Kafka", k.getAutor());
        assertEquals("isbn-9", k.getIsbn());
        assertEquals("Roman", k.getZanr());
    }
}