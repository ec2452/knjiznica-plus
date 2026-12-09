package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Validacija polja člana te jednakost članova (po id-u). */
class ClanTest {

    private static Clan clan() {
        return new Clan("Ana", "Horvat", "ana@mail.hr", VrstaClana.STUDENT);
    }

    @ParameterizedTest(name = "ime ''{0}'' se odbija")
    @ValueSource(strings = {"", " ", "   ", "\t"})
    void praznoImeSeOdbija(String ime) {
        assertThrows(NeispravanUnosException.class,
                () -> new Clan(ime, "Horvat", "ana@mail.hr", VrstaClana.STUDENT));
        assertThrows(NeispravanUnosException.class, () -> clan().setIme(ime));
    }

    @ParameterizedTest(name = "prezime ''{0}'' se odbija")
    @ValueSource(strings = {"", " ", "   "})
    void praznoPrezimeSeOdbija(String prezime) {
        assertThrows(NeispravanUnosException.class, () -> clan().setPrezime(prezime));
    }

    @ParameterizedTest(name = "e-pošta ''{0}'' se odbija")
    @ValueSource(strings = {"", " ", "bez-znaka-at", "ana.mail.hr"})
    void neispravnaEmailSeOdbija(String email) {
        assertThrows(NeispravanUnosException.class, () -> clan().setEmail(email));
    }

    @Test
    void nullVrijednostiSeOdbijaju() {
        Clan c = clan();
        assertThrows(NeispravanUnosException.class, () -> c.setIme(null));
        assertThrows(NeispravanUnosException.class, () -> c.setPrezime(null));
        assertThrows(NeispravanUnosException.class, () -> c.setEmail(null));
        assertThrows(NeispravanUnosException.class, () -> c.setVrsta(null));
    }

    @Test
    void neispravanPokusajNeMijenjaStaruVrijednost() {
        Clan c = clan();
        assertThrows(NeispravanUnosException.class, () -> c.setEmail("loše"));
        assertEquals("ana@mail.hr", c.getEmail());
    }

    @Test
    void razmaciSeOdrezuju() {
        Clan c = new Clan("  Ana ", " Horvat  ", "  ana@mail.hr ", VrstaClana.REDOVNI);
        assertEquals("Ana", c.getIme());
        assertEquals("Horvat", c.getPrezime());
        assertEquals("ana@mail.hr", c.getEmail());
        assertEquals("Ana Horvat", c.getPunoIme());
    }

    @Test
    void rekonstrukcijaIzBazeTraziDatumUclanjenja() {
        assertThrows(NeispravanUnosException.class,
                () -> new Clan(500, "Ana", "Horvat", "ana@mail.hr", VrstaClana.STUDENT, null));
    }

    @Test
    void clanoviSuJednakiPoIdUANeSvimPoljima() {
        LocalDate datum = LocalDate.of(2024, 1, 1);
        Clan a = new Clan(900, "Ana", "Horvat", "ana@mail.hr", VrstaClana.STUDENT, datum);
        Clan istiId = new Clan(900, "Drugo", "Ime", "drugo@mail.hr", VrstaClana.REDOVNI, datum);
        Clan drugiId = new Clan(901, "Ana", "Horvat", "ana@mail.hr", VrstaClana.STUDENT, datum);

        assertEquals(a, istiId);
        assertEquals(a.hashCode(), istiId.hashCode());
        assertNotEquals(a, drugiId);
        assertNotEquals(a, null);
        assertNotEquals(a, "Ana Horvat");
        assertTrue(a.equals(a));
        assertFalse(a.equals(drugiId));
    }

    @Test
    void noviClanoviDobivajuRazlicitId() {
        assertNotEquals(clan().getId(), clan().getId());
    }
}