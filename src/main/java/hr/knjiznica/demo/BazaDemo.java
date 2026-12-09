package hr.knjiznica.demo;

import hr.knjiznica.exception.PristupBaziException;
import hr.knjiznica.exception.PublikacijaNedostupnaException;
import hr.knjiznica.model.*;
import hr.knjiznica.repository.KnjiznicaBaza;
import hr.knjiznica.service.ClanServis;
import hr.knjiznica.service.KatalogServis;
import hr.knjiznica.service.PosudbaServis;
import hr.knjiznica.util.DatabaseConnection;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Privremena klasa za provjeru baze podataka. Pri svakom pokretanju briše staru bazu
 * i gradi novu; na kraju ostavlja datoteku podaci/knjiznica.db da je možeš otvoriti
 * u DB Browseru for SQLite. Trajnost podataka provjerava klasa BazaProvjera.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class BazaDemo {
/** Samo za pokretanje iz naredbenog retka; objekt se ne stvara. */
private BazaDemo() {
}

    /**
     * Pokreće demonstraciju baze: stvara novu bazu, sprema i čita podatke i ispisuje što se događa.
     *
     * @param args argumenti naredbenog retka (ne koriste se)
     * @throws Exception ako demonstracija naiđe na grešku (baza, datoteka, niti)
     */
    public static void main(String[] args) throws Exception {
        Path datoteka = Path.of("podaci", "knjiznica.db");
        Files.deleteIfExists(datoteka); // početak od nule

        System.out.println("--- 1. Baza i tablice ---");
        DatabaseConnection baza = DatabaseConnection.zaDatoteku(datoteka);
        KnjiznicaBaza kb = new KnjiznicaBaza(baza); // stvara tablice ako ne postoje
        System.out.println("Datoteka baze: " + datoteka.toAbsolutePath());
        System.out.println("Tablice: " + imenaTablica(baza));

        System.out.println("\n--- 2. Spremanje, čitanje, ažuriranje, brisanje (CRUD) ---");
        Knjiga drina = new Knjiga("Na Drini ćuprija", 1945, "Ivo Andrić", "9789531234567", 320, "Roman");
        Knjiga avlija = new Knjiga("Prokleta avlija", 1954, "Ivo Andrić", "9789531234568", 150, "Roman");
        Casopis casopis = new Casopis("Čovjek i prostor", 2024, 7, 3);
        DVD dvd = new DVD("Čudesna šuma", 1999, 90, "Žarko Čvrljak");
        for (Publikacija p : new Publikacija[]{drina, avlija, casopis, dvd}) {
            kb.publikacije().save(p);
        }
        Clan marko = new Clan("Marko", "Horvat", "marko@mail.hr", VrstaClana.REDOVNI);
        Clan ana = new Clan("Ana", "Anić", "ana@mail.hr", VrstaClana.STUDENT);
        kb.clanovi().save(marko);
        kb.clanovi().save(ana);
        System.out.println("Publikacija u bazi: " + kb.publikacije().count()
                + ", članova: " + kb.clanovi().count());

        System.out.println("findById: " + kb.publikacije().findById(drina.getId()).orElseThrow());
        avlija.setNaslov("Prokleta avlija (izdanje 2)");
        kb.publikacije().save(avlija); // isti id: zapis se ažurira, ne dupliciraju se
        System.out.println("Nakon ažuriranja: "
                + kb.publikacije().findById(avlija.getId()).orElseThrow().getNaslov()
                + " (ukupno " + kb.publikacije().count() + ")");
        System.out.println("Brisanje časopisa: " + kb.publikacije().deleteById(casopis.getId()));

        System.out.println("\n--- 3. Ograničenja baze ---");
        pokusaj("Isti ISBN dvaput", () ->
                kb.publikacije().save(new Knjiga("Kopija", 2000, "Netko", "9789531234567", 10, "Roman")));
        pokusaj("Ista e-pošta (druga veličina slova)", () ->
                kb.clanovi().save(new Clan("Drugi", "Marko", "MARKO@mail.hr", VrstaClana.STUDENT)));
        pokusaj("Posudba bez publikacije u bazi", () ->
                kb.posudbe().save(new Posudba(new Knjiga("Nije u bazi", 2000, "A", "999", 10, "R"), marko)));

        System.out.println("\n--- 4. Sigurnost: pripremljeni upiti ---");
        System.out.println("Pretraga 'dri': " + kb.publikacije().findByNaslov("dri").size() + " rezultat");
        System.out.println("Pretraga \"' OR '1'='1\": "
                + kb.publikacije().findByNaslov("' OR '1'='1").size() + " rezultata (napad ne radi)");
        System.out.println("Pretraga \"'; DROP TABLE publikacija; --\": "
                + kb.publikacije().findByNaslov("'; DROP TABLE publikacija; --").size()
                + " rezultata, tablica i dalje ima " + kb.publikacije().count() + " zapisa");

        System.out.println("\n--- 5. Batch: pojedinačno naspram grupno ---");
        usporediBatch();

        System.out.println("\n--- 6. Transakcija: posudba uspijeva ---");
        Posudba posudba = new Posudba(drina, marko);
        kb.posudbe().zabiljeziPosudbu(posudba);
        System.out.println("Posudbi u bazi: " + kb.posudbe().count());
        System.out.println("Drina dostupna u bazi: "
                + kb.publikacije().findById(drina.getId()).orElseThrow().isDostupna());

        System.out.println("\n--- 7. Transakcija: drugi korak ne uspije, prvi se poništava ---");
        // Netko drugi je (u bazi) posudio avliju dok je naš objekt u memoriji još slobodan.
        Knjiga avlijaKopija = (Knjiga) kb.publikacije().findById(avlija.getId()).orElseThrow();
        avlija.posudi();
        kb.publikacije().save(avlija);
        Posudba sukobljena = new Posudba(avlijaKopija, ana);
        long prije = kb.posudbe().count();
        try {
            kb.posudbe().zabiljeziPosudbu(sukobljena);
        } catch (PublikacijaNedostupnaException e) {
            System.out.println("Uhvaćeno: " + e.getMessage());
        }
        System.out.println("Posudbi prije: " + prije + ", poslije: " + kb.posudbe().count()
                + " (upis posudbe je poništen)");

        System.out.println("\n--- 8. Vraćanje je također transakcija ---");
        posudba.vrati();
        kb.posudbe().zabiljeziVracanje(posudba);
        System.out.println("Drina dostupna u bazi: "
                + kb.publikacije().findById(drina.getId()).orElseThrow().isDostupna());

        System.out.println("\n--- 9. Spremanje cijelog stanja servisa i simulacija novog pokretanja ---");
        KatalogServis katalog = new KatalogServis();
        ClanServis clanovi = new ClanServis();
        PosudbaServis posudbe = new PosudbaServis(katalog, clanovi);
        kb.ucitajSve(katalog, clanovi, posudbe);
        Posudba nova = posudbe.posudi(ana.getId(), drina.getId());
        kb.spremiSve(katalog, clanovi, posudbe);
        System.out.println("Spremljeno: " + katalog.velicina() + " publikacija, "
                + clanovi.broj() + " članova, " + posudbe.svePosudbe().size() + " posudbi");

        KatalogServis katalog2 = new KatalogServis();
        ClanServis clanovi2 = new ClanServis();
        PosudbaServis posudbe2 = new PosudbaServis(katalog2, clanovi2);
        new KnjiznicaBaza(DatabaseConnection.zaDatoteku(datoteka)).ucitajSve(katalog2, clanovi2, posudbe2);
        System.out.println("Učitano iz baze: " + katalog2.velicina() + " publikacija, "
                + clanovi2.broj() + " članova, " + posudbe2.svePosudbe().size()
                + " posudbi (aktivnih: " + posudbe2.sveAktivnePosudbe().size() + ")");
        System.out.println("Posudba " + nova.getId() + " i katalog dijele isti objekt: "
                + (posudbe2.sveAktivnePosudbe().get(0).getPublikacija()
                == katalog2.pronadiPoId(drina.getId()).orElseThrow()));

        System.out.println("\nGotovo. Otvori " + datoteka.toAbsolutePath() + " u DB Browseru for SQLite.");
    }

    private static List<String> imenaTablica(DatabaseConnection baza) throws Exception {
        List<String> imena = new ArrayList<>();
        try (Connection veza = baza.otvori();
             Statement izjava = veza.createStatement();
             ResultSet rezultat = izjava.executeQuery(
                     "SELECT name FROM sqlite_master WHERE type = 'table' "
                             + "AND name NOT LIKE 'sqlite_%' ORDER BY name")) {
            while (rezultat.next()) {
                imena.add(rezultat.getString(1));
            }
        }
        return imena;
    }

    private interface Radnja {
        void izvrsi() throws Exception;
    }

    /** Izvršava radnju koja BI TREBALA pasti i ispisuje poruku i izvorni uzrok. */
    private static void pokusaj(String opis, Radnja radnja) {
        try {
            radnja.izvrsi();
            System.out.println(opis + ": nije bilo greške (neočekivano!)");
        } catch (PristupBaziException e) {
            System.out.println(opis + " -> odbijeno");
            System.out.println("    uzrok: " + e.getCause().getMessage());
        } catch (Exception e) {
            System.out.println(opis + " -> " + e);
        }
    }

    private static void usporediBatch() throws Exception {
        Path privremena = Path.of("podaci", "batch_test.db");
        Files.deleteIfExists(privremena);
        final int broj = 500;

        KnjiznicaBaza pojedinacno = new KnjiznicaBaza(DatabaseConnection.zaDatoteku(privremena));
        List<Publikacija> prva = noviCasopisi(broj);
        long pocetak = System.nanoTime();
        for (Publikacija p : prva) {
            pojedinacno.publikacije().save(p); // svaki put nova veza i zasebna transakcija
        }
        long pojedinacnoMs = (System.nanoTime() - pocetak) / 1_000_000;

        Files.deleteIfExists(privremena);
        KnjiznicaBaza grupno = new KnjiznicaBaza(DatabaseConnection.zaDatoteku(privremena));
        List<Publikacija> druga = noviCasopisi(broj);
        pocetak = System.nanoTime();
        grupno.publikacije().saveAll(druga); // jedna veza, jedna transakcija, batch
        long grupnoMs = (System.nanoTime() - pocetak) / 1_000_000;

        System.out.println(broj + " zapisa pojedinačno: " + pojedinacnoMs + " ms");
        System.out.println(broj + " zapisa u batchu:    " + grupnoMs + " ms (u bazi: "
                + grupno.publikacije().count() + ")");
        Files.deleteIfExists(privremena);
    }

    private static List<Publikacija> noviCasopisi(int broj) {
        List<Publikacija> lista = new ArrayList<>();
        for (int i = 1; i <= broj; i++) {
            lista.add(new Casopis("Časopis " + i, 2000 + i % 25, i, 1 + i % 12));
        }
        return lista;
    }
}