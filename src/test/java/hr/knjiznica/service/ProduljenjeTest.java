package hr.knjiznica.service;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.VrstaClana;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pravila produljenja posudbe: rok, najveći broj produljenja i red čekanja. */
class ProduljenjeTest {

    /** Knjiga: 21 dan, pa je rok posudbe od 1. 3. 2024. 22. 3. 2024. */
    private static final LocalDate POSUDENO = LocalDate.of(2024, 3, 1);
    private static final LocalDate ROK = LocalDate.of(2024, 3, 22);

    private KatalogServis katalog;
    private ClanServis clanovi;
    private PosudbaServis posudbe;
    private Clan clan;
    private Knjiga knjiga;
    private Posudba posudba;

    @BeforeEach
    void postavi() throws Exception {
        katalog = new KatalogServis();
        clanovi = new ClanServis();
        posudbe = new PosudbaServis(katalog, clanovi);
        clan = clanovi.registriraj("Ana", "Horvat", "ana@mail.hr", VrstaClana.REDOVNI);
        knjiga = new Knjiga("Proces", 1925, "Franz Kafka", "isbn-p-1", 255, "Roman");
        katalog.dodaj(knjiga);
        posudba = posudbe.posudi(clan.getId(), knjiga.getId(), POSUDENO);
    }

    @Test
    void produljenjeDodajeOsnovnoTrajanjeNaRok() {
        Posudba produljena = posudbe.produlji(posudba.getId(), ROK.minusDays(2));

        assertEquals(ROK.plusDays(21), produljena.getRok());
        assertEquals(1, produljena.brojProduljenja());
    }

    /** Granica: na sam dan roka još smije, dan poslije više ne. */
    @ParameterizedTest(name = "danas = rok {0} dana: produljenje dopušteno = {1}")
    @CsvSource({"-5, true", "-1, true", "0, true", "1, false", "10, false"})
    void produljenjeJeMoguceDoIUKljucujuciRok(int danaOdRoka, boolean dopusteno) {
        LocalDate danas = ROK.plusDays(danaOdRoka);

        if (dopusteno) {
            assertEquals(ROK.plusDays(21), posudbe.produlji(posudba.getId(), danas).getRok());
        } else {
            assertThrows(NeispravanUnosException.class, () -> posudbe.produlji(posudba.getId(), danas));
            assertEquals(ROK, posudba.getRok(), "rok se ne smije promijeniti");
        }
    }

    @Test
    void produljenjaImajuGornjuGranicu() {
        LocalDate danas = ROK.minusDays(1);
        for (int i = 1; i <= Posudba.MAX_PRODULJENJA; i++) {
            posudbe.produlji(posudba.getId(), danas);
            assertEquals(i, posudba.brojProduljenja());
        }
        LocalDate rokPrijePokusaja = posudba.getRok();

        assertThrows(NeispravanUnosException.class, () -> posudbe.produlji(posudba.getId(), danas));
        assertEquals(rokPrijePokusaja, posudba.getRok());
        assertEquals(ROK.plusDays(21L * Posudba.MAX_PRODULJENJA), posudba.getRok());
    }

    @Test
    void naPublikacijuKojuNetkoCekaNeMozeSeProduljiti() throws Exception {
        Clan drugi = clanovi.registriraj("Ivan", "Novak", "ivan@mail.hr", VrstaClana.STUDENT);
        posudbe.staviURed(drugi.getId(), knjiga.getId());

        NeispravanUnosException iznimka = assertThrows(NeispravanUnosException.class,
                () -> posudbe.produlji(posudba.getId(), ROK.minusDays(1)));

        assertTrue(iznimka.getMessage().contains("čeka"), iznimka.getMessage());
        assertEquals(ROK, posudba.getRok());
    }

    @Test
    void vracenaPosudbaSeNeMozeProduljiti() {
        posudbe.vrati(posudba.getId(), ROK.minusDays(3));

        assertThrows(NeispravanUnosException.class,
                () -> posudbe.produlji(posudba.getId(), ROK.minusDays(2)));
    }

    @Test
    void nepostojecaPosudbaBacaIznimku() {
        assertThrows(NeispravanUnosException.class, () -> posudbe.produlji(987_654, ROK));
    }

    @Test
    void produljenjeSmanjujeKasnjenjeAkoJePrijeToga() {
        // Produljenje prije isteka roka: vraćanje nakon starog roka više nije kašnjenje
        posudbe.produlji(posudba.getId(), ROK.minusDays(1));
        posudbe.vrati(posudba.getId(), ROK.plusDays(5));

        assertEquals(0, posudba.brojDanaKasnjenja());
        assertEquals(0.0, posudba.iznosZakasnine(), 0.0001);
    }
}
