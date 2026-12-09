package hr.knjiznica.demo;

import hr.knjiznica.exception.DatotekaException;
import hr.knjiznica.io.CsvIzvoz;
import hr.knjiznica.io.CsvUvoz;
import hr.knjiznica.io.IzvjestajPisac;
import hr.knjiznica.io.Postavke;
import hr.knjiznica.io.SigurnosnaKopija;
import hr.knjiznica.io.StanjeKnjiznice;
import hr.knjiznica.model.*;
import hr.knjiznica.service.ClanServis;
import hr.knjiznica.service.KatalogServis;
import hr.knjiznica.service.PosudbaServis;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Privremena klasa za provjeru rada s datotekama.
 * Sve datoteke nastaju u mapi "podaci" u korijenu projekta.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class DatotekeDemo {
/** Samo za pokretanje iz naredbenog retka; objekt se ne stvara. */
private DatotekeDemo() {
}

    /**
     * Pokreće demonstraciju rada s datotekama (CSV, postavke, sigurnosna kopija, izvještaj) i ispisuje rezultate.
     *
     * @param args argumenti naredbenog retka (ne koriste se)
     * @throws Exception ako demonstracija naiđe na grešku (baza, datoteka, niti)
     */
    public static void main(String[] args) throws Exception {
        Path mapa = Path.of("podaci"); // putanja se gradi kroz Path, ne spajanjem teksta

        KatalogServis katalog = new KatalogServis();
        ClanServis clanovi = new ClanServis();
        PosudbaServis posudbe = new PosudbaServis(katalog, clanovi);

        Knjiga suma = new Knjiga("Šuma; \"Striborova\" šuma", 1916, "Ivana Brlić-Mažuranić", "111", 200, "Bajka");
        Knjiga drina = new Knjiga("Na Drini ćuprija", 1945, "Ivo Andrić", "222", 320, "Roman");
        Casopis casopis = new Casopis("Čovjek i prostor", 2024, 7, 3);
        DVD dvd = new DVD("Čudesna šuma", 1999, 90, "Žarko Čvrljak");
        for (Publikacija p : new Publikacija[]{suma, drina, casopis, dvd}) {
            katalog.dodaj(p);
        }
        Clan marko = clanovi.registriraj("Marko", "Horvat", "marko@mail.hr", VrstaClana.REDOVNI);
        Clan ana = clanovi.registriraj("Ana", "Anić", "ana@mail.hr", VrstaClana.STUDENT);
        Clan ivan = clanovi.registriraj("Ivan", "Ivić", "ivan@mail.hr", VrstaClana.UMIROVLJENIK);
        posudbe.posudi(marko.getId(), drina.getId(), LocalDate.now().minusDays(30));
        Posudba anina = posudbe.posudi(ana.getId(), suma.getId());
        posudbe.vrati(anina.getId());
        posudbe.staviURed(ivan.getId(), drina.getId());

        System.out.println("--- 1. Izvoz kataloga u CSV ---");
        Path csv = mapa.resolve("katalog.csv");
        int izvezeno = CsvIzvoz.izvezi(csv, katalog.getSve());
        System.out.println("Izvezeno redaka: " + izvezeno + " u " + csv.toAbsolutePath());
        for (String linija : Files.readAllLines(csv, StandardCharsets.UTF_8)) {
            System.out.println("  " + linija);
        }

        System.out.println("\n--- 2. Prazan katalog i ponovni uvoz ---");
        List<String> naslovPrije = naslovi(katalog);
        KatalogServis uvezeni = new KatalogServis(); // nov, prazan katalog
        System.out.println("Novi katalog je prazan: " + (uvezeni.velicina() == 0));
        CsvUvoz.RezultatUvoza rezultat = CsvUvoz.uvezi(csv, uvezeni);
        System.out.println("Uvezeno: " + rezultat.uvezeno() + ", grešaka: " + rezultat.greske().size());
        System.out.println("Isti naslovi kao prije: " + naslovPrije.equals(naslovi(uvezeni)));
        System.out.println("Specijalni znakovi očuvani: "
                + uvezeni.getSve().stream().anyMatch(p -> p.getNaslov().equals("Šuma; \"Striborova\" šuma")));

        System.out.println("\n--- 3. Uvoz s greškama: loši retci se preskaču ---");
        Path lose = mapa.resolve("katalog_s_greskama.csv");
        Files.write(lose, List.of(
                CsvIzvoz.ZAGLAVLJE,
                "KNJIGA;Prva;2000;Autor;901;100;Roman;;;;",
                "KNJIGA;Druga;dvijetisuće;Autor;902;100;Roman;;;;",
                "STRIP;Treća;2000;;;;;;;;",
                "KNJIGA;Četvrta;2000",
                "KNJIGA;Peta;2001;Autor;901;100;Roman;;;;",
                "DVD;Film;2010;;;;;;;148;Redatelj"), StandardCharsets.UTF_8);
        KatalogServis probni = new KatalogServis();
        CsvUvoz.RezultatUvoza probniRezultat = CsvUvoz.uvezi(lose, probni);
        System.out.println("Uvezeno: " + probniRezultat.uvezeno());
        probniRezultat.greske().forEach(g -> System.out.println("  PRESKOČENO -> " + g));

        System.out.println("\n--- 4. Situacije koje ne smiju srušiti program ---");
        pokusajUvoz(mapa.resolve("nepostojeca.csv"), probni);
        Path prazna = mapa.resolve("prazna.csv");
        Files.write(prazna, new byte[0]);
        pokusajUvoz(prazna, probni);
        pokusajUvoz(mapa, probni); // mapa umjesto datoteke

        System.out.println("\n--- 5. Tekstualni izvještaj ---");
        Path izvjestaj = IzvjestajPisac.napisi(mapa, posudbe);
        System.out.println("Napisano: " + izvjestaj);
        for (String linija : Files.readAllLines(izvjestaj, StandardCharsets.UTF_8)) {
            System.out.println("  " + linija);
        }

        System.out.println("\n--- 6. Sigurnosna kopija (serijalizacija) ---");
        Path kopija = mapa.resolve("knjiznica.bak");
        SigurnosnaKopija.spremi(kopija, katalog, clanovi, posudbe);
        System.out.println("Spremljeno, veličina datoteke: " + Files.size(kopija) + " bajtova");

        katalog.isprazni();
        clanovi.isprazni();
        posudbe.obnovi(List.of(), Map.of());
        System.out.println("Nakon brisanja: publikacija=" + katalog.velicina()
                + ", članova=" + clanovi.broj() + ", posudbi=" + posudbe.svePosudbe().size());

        StanjeKnjiznice stanje = SigurnosnaKopija.ucitaj(kopija, katalog, clanovi, posudbe);
        System.out.println("Nakon vraćanja: publikacija=" + katalog.velicina()
                + ", članova=" + clanovi.broj() + ", posudbi=" + posudbe.svePosudbe().size());
        System.out.println("U kašnjenju: " + posudbe.posudbeUKasnjenju().size()
                + ", u redu čekanja za Drinu: " + posudbe.redCekanja(drina.getId()).size());

        Posudba aktivna = posudbe.sveAktivnePosudbe().get(0);
        Publikacija izKataloga = katalog.pronadiPoId(aktivna.getPublikacija().getId()).orElseThrow();
        System.out.println("Posudba i katalog dijele isti objekt: " + (aktivna.getPublikacija() == izKataloga));

        System.out.println("\ntransient polje (sažetak):");
        System.out.println("  odmah nakon čitanja izračunato? " + stanje.jeSazetakIzracunat());
        System.out.println("  sažetak: " + stanje.sazetak());
        System.out.println("  nakon poziva izračunato? " + stanje.jeSazetakIzracunat());

        try {
            SigurnosnaKopija.ucitaj(csv, katalog, clanovi, posudbe); // CSV nije sigurnosna kopija
        } catch (DatotekaException e) {
            System.out.println("\nPogrešna datoteka: " + e.getMessage());
        }

        System.out.println("\n--- 7. Konfiguracijska datoteka ---");
        Path konfiguracija = Path.of("knjiznica.properties");
        if (!Files.exists(konfiguracija)) {
            Postavke.spremiZadane(konfiguracija);
            System.out.println("Napravljena zadana datoteka: " + konfiguracija.toAbsolutePath());
        }
        Postavke postavke = Postavke.ucitaj(konfiguracija);
        posudbe.setMaxPosudbi(postavke.getLimitPosudbi());
        System.out.println(postavke);
        System.out.println("Limit posudbi u servisu: " + posudbe.getMaxPosudbi());
    }

    private static List<String> naslovi(KatalogServis katalog) {
        return katalog.getSve().stream().map(Publikacija::getNaslov).sorted().toList();
    }

    private static void pokusajUvoz(Path datoteka, KatalogServis katalog) {
        try {
            CsvUvoz.uvezi(datoteka, katalog);
            System.out.println("Uvezeno bez greške: " + datoteka);
        } catch (DatotekaException e) {
            System.out.println("Uhvaćeno: " + e.getMessage());
        }
    }
}