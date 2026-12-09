package hr.knjiznica.ui;

import hr.knjiznica.model.Clan;
import hr.knjiznica.model.VrstaClana;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Pravilo pretrage članova: dio imena, prezimena, e-pošte ili vrste, bez razlike veličine slova. */
class ClanoviPretragaTest {

    private static final Clan ANA = new Clan("Ana", "Horvat", "ana.horvat@mail.hr", VrstaClana.STUDENT);

    @ParameterizedTest(name = "upit ''{0}'' -> pogodak: {1}")
    @CsvSource({
            "ana, true",            // ime
            "HORVAT, true",         // prezime, velika slova
            "ana horvat, true",     // puno ime
            "mail.hr, true",        // e-pošta
            "student, true",        // vrsta člana
            "  ana  , true",        // razmaci oko upita se zanemaruju
            "babić, false",
            "umirovljenik, false"
    })
    void upitPronalaziClanaPoPoljima(String upit, boolean ocekivano) {
        assertEquals(ocekivano, ClanoviKontroler.odgovara(ANA, upit));
    }

    @ParameterizedTest(name = "prazan upit ''{0}'' prikazuje sve")
    @ValueSource(strings = {"", "   "})
    void prazanUpitPrikazujeSveClanove(String upit) {
        assertEquals(true, ClanoviKontroler.odgovara(ANA, upit));
    }

    @Test
    void nullUpitPrikazujeSveClanove() {
        assertEquals(true, ClanoviKontroler.odgovara(ANA, null));
    }
}
