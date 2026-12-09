package hr.knjiznica.demo;

import hr.knjiznica.model.Casopis;
import hr.knjiznica.model.Clan;
import hr.knjiznica.model.DVD;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.Publikacija;
import hr.knjiznica.model.VrstaClana;
import hr.knjiznica.ui.KnjiznicaKontekst;
import hr.knjiznica.util.TestniPodaci;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Priprema podataka za prezentaciju. Pokreni je JEDNOM, na praznoj bazi i dok je aplikacija zatvorena.
 *
 * <p>Stvara: 15 knjiga, DVD i časopis, 8 članova, nekoliko posudbi (dvije u kašnjenju),
 * jednog člana s 4 aktivne posudbe (za demonstraciju limita) te CSV datoteke za uvoz.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class DemoPriprema {
/** Samo za pokretanje iz naredbenog retka; objekt se ne stvara. */
private DemoPriprema() {
}

    private static final String[][] KNJIGE = {
            {"Zločin i kazna", "Fjodor Dostojevski", "1866", "671", "Roman"},
            {"Rat i mir", "Lav Tolstoj", "1869", "1225", "Roman"},
            {"Proces", "Franz Kafka", "1925", "255", "Roman"},
            {"Stranac", "Albert Camus", "1942", "123", "Roman"},
            {"1984", "George Orwell", "1949", "328", "Distopija"},
            {"Veliki Gatsby", "F. Scott Fitzgerald", "1925", "180", "Roman"},
            {"Hobit", "J. R. R. Tolkien", "1937", "310", "Fantastika"},
            {"Mali princ", "Antoine de Saint-Exupery", "1943", "96", "Bajka"},
            {"Dracula", "Bram Stoker", "1897", "418", "Horor"},
            {"Ime ruže", "Umberto Eco", "1980", "592", "Roman"},
            {"Parfem", "Patrick Suskind", "1985", "263", "Roman"},
            {"Alkemicar", "Paulo Coelho", "1988", "208", "Roman"},
            {"Priče iz davnine", "Ivana Brlic-Mazuranic", "1916", "170", "Bajka"},
            {"Koko i duhovi", "Ivan Kusan", "1958", "185", "Roman"},
            {"Gospoda Glembajevi", "Miroslav Krleza", "1928", "120", "Drama"}
    };

    private static final String[][] CLANOVI = {
            {"Ana", "Horvat"}, {"Marko", "Kovačević"}, {"Ivana", "Babić"}, {"Luka", "Marić"},
            {"Petra", "Jurić"}, {"Ivan", "Novak"}, {"Marija", "Knežević"}, {"Josip", "Vuković"}
    };

    /**
     * Puni bazu demonstracijskim podacima ako je prazna.
     *
     * @param args argumenti naredbenog retka (ne koriste se)
     * @throws Exception ako demonstracija naiđe na grešku (baza, datoteka, niti)
     */
    public static void main(String[] args) throws Exception {
        KnjiznicaKontekst k = KnjiznicaKontekst.otvori();
        if (k.katalog().velicina() > 0 || k.clanovi().broj() > 0) {
            System.out.println("Baza nije prazna. Zatvori aplikaciju, obrisi podaci/knjiznica.db i pokreni ponovno.");
            System.exit(1);
        }

        for (int i = 0; i < KNJIGE.length; i++) {
            String[] b = KNJIGE[i];
            k.dodajPublikaciju(new Knjiga(b[0], Integer.parseInt(b[2]), b[1],
                    "978-953-20" + String.format("%02d", i), Integer.parseInt(b[3]), b[4]));
        }
        k.dodajPublikaciju(new DVD("Čudesna šuma", 1999, 90, "Žarko Čvrljak"));
        k.dodajPublikaciju(new Casopis("Čovjek i prostor", 2024, 7, 3));

        VrstaClana[] vrste = VrstaClana.values();
        for (int i = 0; i < CLANOVI.length; i++) {
            String ime = CLANOVI[i][0];
            String prezime = CLANOVI[i][1];
            String email = (ime + "." + prezime).toLowerCase()
                    .replace("č", "c").replace("ć", "c").replace("ž", "z").replace("š", "s")
                    + "@mail.hr";
            k.registrirajClana(ime, prezime, email, vrste[i % vrste.length]);
        }

        List<Clan> clanovi = k.clanovi().sviClanovi();
        List<Publikacija> pubs = k.katalog().getSve();

        // Dvije posudbe u kašnjenju (posuđene prije 45 i 30 dana)
        posudi(k, clanovi.get(0), pubs.get(1), 45);   // Ana: Rat i mir
        posudi(k, clanovi.get(1), pubs.get(3), 30);   // Marko: Stranac
        // Tri posudbe na vrijeme
        posudi(k, clanovi.get(2), pubs.get(0), 3);    // Ivana: Zločin i kazna
        posudi(k, clanovi.get(3), pubs.get(4), 5);    // Luka: 1984
        posudi(k, clanovi.get(4), pubs.get(5), 1);    // Petra: Veliki Gatsby
        // Josip (zadnji član) ima 4 aktivne posudbe: 5. prolazi, 6. pada na limitu
        Clan josip = clanovi.get(7);
        for (int i = 8; i <= 11; i++) {
            posudi(k, josip, pubs.get(i), 2);
        }
        k.obavijesti();

        Path mapa = Path.of("podaci");
        Files.createDirectories(mapa);
        TestniPodaci.napraviCsv(mapa.resolve("demo_30000.csv"), 30_000);
        TestniPodaci.napraviCsv(mapa.resolve("demo_1000000.csv"), 1_000_000);

        System.out.println("Gotovo: " + k.katalog().velicina() + " publikacija, "
                + k.clanovi().broj() + " clanova, " + k.posudbe().sveAktivnePosudbe().size() + " aktivnih posudbi.");
        System.out.println("CSV za uvoz: podaci/demo_30000.csv i podaci/demo_1000000.csv");
        System.exit(0);
    }

    private static void posudi(KnjiznicaKontekst k, Clan clan, Publikacija p, int prijeDana) throws Exception {
        Posudba posudba = k.posudbe().posudi(clan.getId(), p.getId(), LocalDate.now().minusDays(prijeDana));
        k.baza().posudbe().zabiljeziPosudbu(posudba);
    }
}