package hr.knjiznica.demo;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PristupBaziException;
import hr.knjiznica.exception.PublikacijaNedostupnaException;
import hr.knjiznica.model.*;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Privremena klasa za provjeru modela i iznimki.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class ModelDemo {
/** Samo za pokretanje iz naredbenog retka; objekt se ne stvara. */
private ModelDemo() {
}

    /**
     * Pokreće demonstraciju modela (publikacije, članovi, posudbe, zakasnine) i ispisuje rezultate.
     *
     * @param args argumenti naredbenog retka (ne koriste se)
     * @throws PublikacijaNedostupnaException ako demonstracija pokuša posuditi već posuđenu publikaciju
     */
    public static void main(String[] args) throws PublikacijaNedostupnaException {
        // 1. Polimorfizam
        List<Publikacija> katalog = new ArrayList<>();
        Knjiga knjiga = new Knjiga("Na Drini ćuprija", 1945, "Ivo Andrić",
                "9789531234567", 320, "Roman");
        katalog.add(knjiga);
        katalog.add(new Casopis("National Geographic", 2024, 5, 11));
        katalog.add(new DVD("Inception", 2010, 148, "Christopher Nolan"));

        System.out.println("--- Maksimalni dani posudbe ---");
        for (Publikacija p : katalog) {
            System.out.println(p.getNaslov() + " (" + p.getClass().getSimpleName()
                    + ") -> " + p.maksimalniDaniPosudbe() + " dana");
        }

        // 2. Prirodni poredak
        Collections.sort(katalog);
        System.out.println("\n--- Sortirano po naslovu ---");
        for (Publikacija p : katalog) {
            System.out.println(p);
        }

        // 3. Posudba s kašnjenjem
        Clan marko = new Clan("Marko", "Horvat", "marko@mail.hr", VrstaClana.REDOVNI);
        Posudba posudba = new Posudba(knjiga, marko, LocalDate.now().minusDays(30));

        System.out.println("\n--- Posudba ---");
        System.out.println(posudba);
        System.out.println("Dana kašnjenja: " + posudba.brojDanaKasnjenja());
        System.out.printf("Zakasnina: %.2f EUR%n", posudba.iznosZakasnine());

        // 4. Provjerena iznimka: knjiga je već posuđena
        System.out.println("\n--- Iznimke ---");
        try {
            new Posudba(knjiga, marko);
        } catch (PublikacijaNedostupnaException e) {
            System.out.println("Uhvaćeno (provjerena): " + e.getMessage());
        }

        // 5. Neprovjerena iznimka: neispravan unos
        try {
            new Knjiga("", 2020, "Autor", "123", 100, "Roman");
        } catch (NeispravanUnosException e) {
            System.out.println("Uhvaćeno (neprovjerena): " + e.getMessage());
        }

        // 6. Omatanje uzroka i finally
        try {
            simulirajGreskuBaze();
        } catch (PristupBaziException e) {
            System.out.println("Uhvaćeno (omotač): " + e.getMessage());
            System.out.println("Izvorni uzrok: " + e.getCause().getMessage());
        } finally {
            System.out.println("Finally se izvršava uvijek.");
        }

        posudba.vrati();
        System.out.println("\nDostupna nakon vraćanja: " + knjiga.isDostupna());
    }

    private static void simulirajGreskuBaze() throws PristupBaziException {
        try {
            throw new SQLException("Tablica 'publikacija' ne postoji");
        } catch (SQLException e) {
            // Originalnu iznimku NE bacamo van, nego je omotamo i sačuvamo kao uzrok
            throw new PristupBaziException("Dohvat kataloga nije uspio.", e);
        }
    }
}