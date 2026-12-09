package hr.knjiznica.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Provjerava da se poruke zapisuju u datoteku dnevnika, i to u UTF-8 s razinom i imenom klase. */
class DnevnikTest {

    @Test
    void porukeIduUDatotekuSRazinomIImenomKlase(@TempDir Path mapa) throws IOException {
        Path datoteka = mapa.resolve("podaci").resolve("test.log");
        Dnevnik.postavi(datoteka);
        try {
            Logger log = Dnevnik.za(DnevnikTest.class);
            log.info("Članak o šumi");
            log.log(Level.WARNING, "Nešto nije u redu", new IllegalStateException("kvar"));
            log.fine("ovo se ne smije zapisati (razina FINE)");
        } finally {
            Dnevnik.zatvori();   // zatvara datoteku (važno na Windowsu da se TempDir može obrisati)
        }

        String sadrzaj = Files.readString(mapa.resolve("podaci").resolve("test.log.0"),
                StandardCharsets.UTF_8);
        assertTrue(sadrzaj.contains("INFO    DnevnikTest - Članak o šumi"), sadrzaj);
        assertTrue(sadrzaj.contains("WARNING DnevnikTest - Nešto nije u redu"), sadrzaj);
        assertTrue(sadrzaj.contains("IllegalStateException: kvar"), sadrzaj);
        assertFalse(sadrzaj.contains("FINE"));
    }

    @Test
    void ponovljenoPostavljanjeNeDuplicaPoruke(@TempDir Path mapa) throws IOException {
        Path datoteka = mapa.resolve("test.log");
        Dnevnik.postavi(datoteka);
        Dnevnik.postavi(datoteka);
        try {
            Dnevnik.za(DnevnikTest.class).info("samo jednom");
        } finally {
            Dnevnik.zatvori();
        }
        String sadrzaj = Files.readString(mapa.resolve("test.log.0"), StandardCharsets.UTF_8);
        assertEquals(1, sadrzaj.split("samo jednom", -1).length - 1, sadrzaj);
    }
}