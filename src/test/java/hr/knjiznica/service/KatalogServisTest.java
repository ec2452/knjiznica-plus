package hr.knjiznica.service;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.model.Knjiga;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Testovi indeksa po id-u u katalogu i brzine dodavanja velikog broja publikacija. */
class KatalogServisTest {

    private static Knjiga knjiga(int broj) {
        return new Knjiga("Naslov " + broj, 2000, "Autor", "isbn-" + broj, 100, "Roman");
    }

    @Test
    void istiObjektSeNeMozeDodatiDvaput() {
        KatalogServis katalog = new KatalogServis();
        Knjiga k = knjiga(1);
        katalog.dodaj(k);

        assertThrows(NeispravanUnosException.class, () -> katalog.dodaj(k));
        assertEquals(1, katalog.velicina());
    }

    @Test
    void pronadiPoIdRadiNakonDodavanja() {
        KatalogServis katalog = new KatalogServis();
        Knjiga k = knjiga(2);
        katalog.dodaj(k);

        assertTrue(katalog.pronadiPoId(k.getId()).isPresent());
        assertTrue(katalog.pronadiPoId(-1).isEmpty());
    }

    @Test
    void nakonUklanjanjaPublikacijaViseSeNeNalaziPoIdu() throws Exception {
        KatalogServis katalog = new KatalogServis();
        Knjiga k = knjiga(3);
        katalog.dodaj(k);
        katalog.ukloni(k.getId());

        assertTrue(katalog.pronadiPoId(k.getId()).isEmpty());
        katalog.dodaj(k);   // isti objekt se opet smije dodati nakon uklanjanja
        assertEquals(1, katalog.velicina());
    }

    @Test
    void nakonIsprazniIndeksJePrazan() {
        KatalogServis katalog = new KatalogServis();
        Knjiga k = knjiga(4);
        katalog.dodaj(k);
        katalog.isprazni();

        assertTrue(katalog.pronadiPoId(k.getId()).isEmpty());
        katalog.dodaj(k);
        assertEquals(1, katalog.velicina());
    }

    @Test
    void dodavanjeStoTisucaPublikacijaJeBrzo() {
        // Kad je dodavanje provjeravalo duplikate pregledom cijelog popisa (O(n)), ovo je trajalo desetak sekundi.
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            KatalogServis katalog = new KatalogServis();
            for (int i = 0; i < 100_000; i++) {
                katalog.dodaj(knjiga(i));
            }
            assertEquals(100_000, katalog.velicina());
        });
    }
}