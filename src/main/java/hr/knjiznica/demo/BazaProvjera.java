package hr.knjiznica.demo;

import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.Publikacija;
import hr.knjiznica.repository.KnjiznicaBaza;
import hr.knjiznica.service.ClanServis;
import hr.knjiznica.service.KatalogServis;
import hr.knjiznica.service.PosudbaServis;
import hr.knjiznica.util.DatabaseConnection;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Pokreni je NAKON BazaDemo, u NOVOM pokretanju programa: čita bazu koju je demo ostavio
 * i dokazuje da su podaci trajno spremljeni.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class BazaProvjera {
/** Samo za pokretanje iz naredbenog retka; objekt se ne stvara. */
private BazaProvjera() {
}

    /**
     * Čita bazu koju je ostavio {@link BazaDemo} i ispisuje njezin sadržaj kao dokaz trajnosti podataka.
     *
     * @param args argumenti naredbenog retka (ne koriste se)
     * @throws Exception ako demonstracija naiđe na grešku (baza, datoteka, niti)
     */
    public static void main(String[] args) throws Exception {
        Path datoteka = Path.of("podaci", "knjiznica.db");
        if (!Files.exists(datoteka)) {
            System.out.println("Baze još nema. Prvo pokreni BazaDemo.");
            return;
        }

        KnjiznicaBaza kb = new KnjiznicaBaza(DatabaseConnection.zaDatoteku(datoteka));
        KatalogServis katalog = new KatalogServis();
        ClanServis clanovi = new ClanServis();
        PosudbaServis posudbe = new PosudbaServis(katalog, clanovi);
        kb.ucitajSve(katalog, clanovi, posudbe);

        System.out.println("Učitano iz baze: " + katalog.velicina() + " publikacija, "
                + clanovi.broj() + " članova, " + posudbe.svePosudbe().size() + " posudbi");
        System.out.println("\nPublikacije:");
        katalog.getSve().forEach(p -> System.out.println("  " + p));
        System.out.println("\nČlanovi:");
        clanovi.sviClanovi().forEach(c -> System.out.println("  " + c));
        System.out.println("\nPosudbe:");
        for (Posudba p : posudbe.svePosudbe()) {
            System.out.println("  " + p);
        }

        int najveciId = katalog.getSve().stream().mapToInt(Publikacija::getId).max().orElse(0);
        Knjiga nova = new Knjiga("Nova knjiga", 2020, "Autor", "novi-isbn", 100, "Roman");
        System.out.println("\nNajveći id u bazi: " + najveciId + ", nova knjiga dobiva id " + nova.getId()
                + " (brojač je usklađen: " + (nova.getId() > najveciId) + ")");
    }
}