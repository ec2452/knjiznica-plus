package hr.knjiznica.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ugovor equals/hashCode (jednakost po id-u i vrsti) i compareTo (po naslovu, bez razlike veličine slova). */
class PublikacijaTest {

    private static Knjiga knjiga(int id, String naslov) {
        return new Knjiga(id, naslov, 1925, "Autor", "isbn-" + id, 100, "Roman", true);
    }

    // ---------- equals / hashCode ----------

    @Test
    void jednakostJePoIdUANeSvimPoljima() {
        Knjiga a = knjiga(700, "Proces");
        Knjiga istiId = new Knjiga(700, "Potpuno drugi naslov", 1999, "Netko", "isbn-x", 5, "Drama", false);

        assertEquals(a, istiId);
        assertEquals(a.hashCode(), istiId.hashCode());
    }

    @Test
    void razlicitIdZnaciRazlicitePublikacije() {
        assertNotEquals(knjiga(701, "Proces"), knjiga(702, "Proces"));
    }

    @Test
    void knjigaIDvdSIstimIdNisuJednaki() {
        Knjiga knjiga = knjiga(710, "Film");
        DVD dvd = new DVD(710, "Film", 2010, 120, "Redatelj", true);

        assertFalse(knjiga.equals(dvd), "equals provjerava i klasu, ne samo id");
    }

    @Test
    void equalsPostujeOsnovniUgovor() {
        Knjiga a = knjiga(720, "Proces");
        assertTrue(a.equals(a));                 // refleksivnost
        assertFalse(a.equals(null));
        assertFalse(a.equals("Proces"));
        Knjiga b = knjiga(720, "Proces");
        assertEquals(a.equals(b), b.equals(a));  // simetričnost
    }

    @Test
    void skupNeDrziDuplikatePoId() {
        Set<Publikacija> skup = new HashSet<>();
        skup.add(knjiga(730, "Proces"));
        skup.add(knjiga(730, "Isti id, drugi naslov"));
        skup.add(knjiga(731, "Proces"));

        assertEquals(2, skup.size());
    }

    // ---------- compareTo ----------

    @ParameterizedTest(name = "''{0}'' u odnosu na ''{1}'': predznak {2}")
    @CsvSource({
            "Ana, Bob, -1",
            "Bob, Ana, 1",
            "Proces, Proces, 0",
            "abeceda, Abeceda, 0",     // veličina slova se ne razlikuje
            "ABECEDA, abeceda, 0",
            "Ana, Anabela, -1",        // kraći naslov ide prije
            "Anabela, Ana, 1"
    })
    void usporedbaPoNaslovuBezRazlikeVelicineSlova(String prvi, String drugi, int ocekivaniPredznak) {
        int rezultat = knjiga(740, prvi).compareTo(knjiga(741, drugi));
        assertEquals(ocekivaniPredznak, Integer.signum(rezultat));
    }

    @Test
    void sortiranjeSlazePoNaslovu() {
        List<Publikacija> popis = new ArrayList<>(List.of(
                knjiga(750, "zora"), knjiga(751, "Ana"), knjiga(752, "Marko"), knjiga(753, "bor")));

        popis.sort(null);   // prirodni poredak = compareTo

        assertEquals(List.of("Ana", "bor", "Marko", "zora"),
                popis.stream().map(Publikacija::getNaslov).toList());
    }

    @Test
    void compareToNijeUskladenSEqualsPaIstiNaslovNijeIstaPublikacija() {
        Knjiga a = knjiga(760, "Proces");
        Knjiga b = knjiga(761, "proces");

        assertEquals(0, a.compareTo(b));
        assertNotEquals(a, b);
    }

    // ---------- Stanje publikacije ----------

    @Test
    void posudivanjeIVracanjeMijenjajuDostupnost() throws Exception {
        Knjiga k = knjiga(770, "Proces");
        assertTrue(k.isDostupna());

        k.posudi();
        assertFalse(k.isDostupna());

        k.vrati();
        assertTrue(k.isDostupna());
    }

    @Test
    void nijeMoguceVratitiNeposudenuPublikaciju() {
        assertThrows(IllegalStateException.class, () -> knjiga(780, "Proces").vrati());
    }
}