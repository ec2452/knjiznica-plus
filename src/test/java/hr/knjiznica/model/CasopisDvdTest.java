package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Granične vrijednosti za časopis (mjesec izdanja) i DVD (trajanje). */
class CasopisDvdTest {

    @ParameterizedTest(name = "mjesec {0} je ispravan: {1}")
    @CsvSource({"0, false", "1, true", "12, true", "13, false", "-1, false"})
    void mjesecCasopisaMoraBitiOdJedanDoDvanaest(int mjesec, boolean ispravan) {
        if (ispravan) {
            assertEquals(mjesec, new Casopis("Geo", 2020, 5, mjesec).getMjesecIzdanja());
        } else {
            assertThrows(NeispravanUnosException.class, () -> new Casopis("Geo", 2020, 5, mjesec));
        }
    }

    @ParameterizedTest(name = "trajanje {0} min je ispravno: {1}")
    @CsvSource({"0, false", "1, true", "120, true", "-5, false"})
    void trajanjeDvdaMoraBitiPozitivno(int minute, boolean ispravno) {
        if (ispravno) {
            assertEquals(minute, new DVD("Film", 2010, minute, "Redatelj").getTrajanjeMinuta());
        } else {
            assertThrows(NeispravanUnosException.class, () -> new DVD("Film", 2010, minute, "Redatelj"));
        }
    }
}