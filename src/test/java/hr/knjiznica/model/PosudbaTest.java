package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PublikacijaNedostupnaException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Izračun kašnjenja i zakasnine, s naglaskom na granične slučajeve:
 * vraćeno dan prije roka, točno na rok i prvi dan kašnjenja.
 */
class PosudbaTest {

    /** Knjiga se posuđuje 21 dan, pa je rok posudbe od 1. 3. 2024. 22. 3. 2024. */
    private static final LocalDate DATUM_POSUDBE = LocalDate.of(2024, 3, 1);

    private static Knjiga novaKnjiga() {
        return new Knjiga("Proces", 1925, "Franz Kafka", "isbn-" + System.nanoTime(), 255, "Roman");
    }

    private static Clan noviClan(VrstaClana vrsta) {
        return new Clan("Ana", "Horvat", "ana@mail.hr", vrsta);
    }

    @ParameterizedTest(name = "{0}, vraćeno {1}: {2} dana, {3} EUR")
    @CsvSource({
            "REDOVNI, 2024-03-21, 0, 0.00",    // dan prije roka
            "REDOVNI, 2024-03-22, 0, 0.00",    // točno na rok: još nema kašnjenja
            "REDOVNI, 2024-03-23, 1, 0.10",    // prvi dan kašnjenja
            "STUDENT, 2024-03-23, 1, 0.05",
            "UMIROVLJENIK, 2024-03-23, 1, 0.05",
            "REDOVNI, 2024-04-01, 10, 1.00",
            "STUDENT, 2024-04-01, 10, 0.50"
    })
    void zakasninaVracenePosudbe(VrstaClana vrsta, LocalDate vraceno,
                                 int ocekivaniDani, double ocekivanaZakasnina) throws Exception {
        Posudba posudba = new Posudba(novaKnjiga(), noviClan(vrsta), DATUM_POSUDBE);
        posudba.vrati(vraceno);

        assertEquals(ocekivaniDani, posudba.brojDanaKasnjenja());
        assertEquals(ocekivanaZakasnina, posudba.iznosZakasnine(), 0.0001);
    }

    /** Nevraćena posudba kasni računajući do današnjeg dana. */
    @ParameterizedTest(name = "posuđeno prije {0} dana: kasni {1} dana")
    @CsvSource({
            "20, 0",    // rok je sutra
            "21, 0",    // rok je točno danas
            "22, 1",    // rok je bio jučer
            "31, 10"
    })
    void kasnjenjeNevracenePosudbe(int danaOdPosudbe, int ocekivaniDani) throws Exception {
        LocalDate posudeno = LocalDate.now().minusDays(danaOdPosudbe);
        Posudba posudba = new Posudba(novaKnjiga(), noviClan(VrstaClana.REDOVNI), posudeno);

        assertFalse(posudba.isVracena());
        assertEquals(ocekivaniDani, posudba.brojDanaKasnjenja());
    }

    @ParameterizedTest(name = "{0}: rok je {1} dana nakon posudbe")
    @CsvSource({"KNJIGA, 21", "CASOPIS, 7", "DVD, 3"})
    void rokOvisiOVrstiPublikacije(String vrsta, int ocekivaniDani) throws Exception {
        Publikacija p = switch (vrsta) {
            case "KNJIGA" -> novaKnjiga();
            case "CASOPIS" -> new Casopis("Geo", 2020, 5, 3);
            default -> new DVD("Film", 2010, 120, "Redatelj");
        };
        Posudba posudba = new Posudba(p, noviClan(VrstaClana.STUDENT), DATUM_POSUDBE);

        assertEquals(DATUM_POSUDBE.plusDays(ocekivaniDani), posudba.getRok());
    }

    @Test
    void vracanjeOslobadaPublikacijuIBiljeziDatum() throws Exception {
        Knjiga knjiga = novaKnjiga();
        Posudba posudba = new Posudba(knjiga, noviClan(VrstaClana.REDOVNI), DATUM_POSUDBE);
        assertFalse(knjiga.isDostupna());

        posudba.vrati(LocalDate.of(2024, 3, 10));

        assertTrue(knjiga.isDostupna());
        assertTrue(posudba.isVracena());
        assertEquals(LocalDate.of(2024, 3, 10), posudba.getDatumVracanja());
    }

    @Test
    void posudbaVecPosudeneKnjigeBacaIznimku() throws Exception {
        Knjiga knjiga = novaKnjiga();
        new Posudba(knjiga, noviClan(VrstaClana.REDOVNI), DATUM_POSUDBE);

        assertThrows(PublikacijaNedostupnaException.class,
                () -> new Posudba(knjiga, noviClan(VrstaClana.STUDENT), DATUM_POSUDBE));
    }

    @Test
    void posudbuSeNeMozeVratitiDvaput() throws Exception {
        Posudba posudba = new Posudba(novaKnjiga(), noviClan(VrstaClana.REDOVNI), DATUM_POSUDBE);
        posudba.vrati(LocalDate.of(2024, 3, 5));

        assertThrows(IllegalStateException.class, () -> posudba.vrati(LocalDate.of(2024, 3, 6)));
    }

    @Test
    void obaveznaPoljaSeProvjeravaju() {
        Clan clan = noviClan(VrstaClana.REDOVNI);
        assertThrows(NeispravanUnosException.class, () -> new Posudba(null, clan, DATUM_POSUDBE));
        assertThrows(NeispravanUnosException.class, () -> new Posudba(novaKnjiga(), null, DATUM_POSUDBE));
        assertThrows(NeispravanUnosException.class, () -> new Posudba(novaKnjiga(), clan, null));
    }

    // ---------- Produljenje ----------

    @ParameterizedTest(name = "{0}: produljenje dodaje {1} dana")
    @CsvSource({"KNJIGA, 21", "CASOPIS, 7", "DVD, 3"})
    void produljenjeDodajeOsnovnoTrajanjeVrste(String vrsta, int dani) throws Exception {
        Publikacija p = switch (vrsta) {
            case "KNJIGA" -> novaKnjiga();
            case "CASOPIS" -> new Casopis("Geo", 2020, 5, 3);
            default -> new DVD("Film", 2010, 120, "Redatelj");
        };
        Posudba posudba = new Posudba(p, noviClan(VrstaClana.REDOVNI), DATUM_POSUDBE);
        LocalDate stariRok = posudba.getRok();

        posudba.produlji();

        assertEquals(stariRok.plusDays(dani), posudba.getRok());
        assertEquals(1, posudba.brojProduljenja());
    }

    @Test
    void brojProduljenjaRastePoJedanSvakiPutAliNeIznadGranice() throws Exception {
        Posudba posudba = new Posudba(novaKnjiga(), noviClan(VrstaClana.REDOVNI), DATUM_POSUDBE);
        assertEquals(0, posudba.brojProduljenja());

        for (int i = 1; i <= Posudba.MAX_PRODULJENJA; i++) {
            posudba.produlji();
            assertEquals(i, posudba.brojProduljenja());
        }

        assertThrows(IllegalStateException.class, posudba::produlji);
        assertEquals(Posudba.MAX_PRODULJENJA, posudba.brojProduljenja());
    }

    @Test
    void vracenaPosudbaSeNeMozeProduljiti() throws Exception {
        Posudba posudba = new Posudba(novaKnjiga(), noviClan(VrstaClana.REDOVNI), DATUM_POSUDBE);
        posudba.vrati(LocalDate.of(2024, 3, 5));

        assertThrows(IllegalStateException.class, posudba::produlji);
    }

}