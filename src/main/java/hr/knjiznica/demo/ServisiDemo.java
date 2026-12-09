package hr.knjiznica.demo;

import hr.knjiznica.exception.KnjiznicaException;
import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PublikacijaNedostupnaException;
import hr.knjiznica.model.*;
import hr.knjiznica.service.ClanServis;
import hr.knjiznica.service.KatalogServis;
import hr.knjiznica.service.PosudbaServis;

import java.time.LocalDate;

/**
 * Privremena klasa za provjeru servisa.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class ServisiDemo {
/** Samo za pokretanje iz naredbenog retka; objekt se ne stvara. */
private ServisiDemo() {
}

    /**
     * Pokreće demonstraciju servisa (katalog, članovi, posudbe, red čekanja) i ispisuje rezultate.
     *
     * @param args argumenti naredbenog retka (ne koriste se)
     * @throws KnjiznicaException ako neka radnja demonstracije ne uspije
     */
    public static void main(String[] args) throws KnjiznicaException {
        KatalogServis katalog = new KatalogServis();
        ClanServis clanovi = new ClanServis();
        PosudbaServis posudbe = new PosudbaServis(katalog, clanovi);

        Knjiga drina = new Knjiga("Na Drini ćuprija", 1945, "Ivo Andrić", "111", 320, "Roman");
        Knjiga avlija = new Knjiga("Prokleta avlija", 1954, "Ivo Andrić", "222", 150, "Roman");
        Knjiga zlato = new Knjiga("Zlatarovo zlato", 1871, "August Šenoa", "333", 200, "Povijesni roman");
        Casopis geo = new Casopis("National Geographic", 2024, 5, 11);
        DVD inception = new DVD("Inception", 2010, 148, "Christopher Nolan");
        for (Publikacija p : new Publikacija[]{drina, avlija, zlato, geo, inception}) {
            katalog.dodaj(p);
        }

        System.out.println("--- 1. Set sprječava duplikat ISBN-a ---");
        try {
            katalog.dodaj(new Knjiga("Kopija", 2000, "Netko", "111", 100, "Roman"));
        } catch (NeispravanUnosException e) {
            System.out.println("Odbijeno: " + e.getMessage());
        }
        System.out.println("Žanrovi (TreeSet): " + katalog.getZanrovi());

        System.out.println("\n--- 2. Pretraga ---");
        System.out.println("Autor 'andrić':");
        katalog.pronadiPoAutoru("andrić").forEach(k -> System.out.println("  " + k.getNaslov()));
        katalog.pronadiPoIsbn("333").ifPresent(k -> System.out.println("ISBN 333: " + k.getNaslov()));

        System.out.println("\n--- 3. Sortiranje i filtriranje ---");
        System.out.println("Po naslovu: " + katalog.poNaslovu().stream().map(Publikacija::getNaslov).toList());
        System.out.println("Po godini: " + katalog.poGodini().stream().map(Publikacija::getGodinaIzdanja).toList());
        System.out.println("Knjige po autoru pa godini:");
        katalog.knjigePoAutoruPaGodini().forEach(k ->
                System.out.println("  " + k.getAutor() + " " + k.getGodinaIzdanja() + " - " + k.getNaslov()));
        System.out.println("Izdano nakon 2000: " + katalog.izdanePoslije(2000).size());
        System.out.println("Broj po vrsti: " + katalog.brojPoVrsti());

        System.out.println("\n--- 4. Članovi ---");
        Clan marko = clanovi.registriraj("Marko", "Horvat", "marko@mail.hr", VrstaClana.REDOVNI);
        Clan ana = clanovi.registriraj("Ana", "Anić", "ana@mail.hr", VrstaClana.STUDENT);
        Clan ivan = clanovi.registriraj("Ivan", "Ivić", "ivan@mail.hr", VrstaClana.UMIROVLJENIK);
        try {
            clanovi.registriraj("Drugi", "Marko", "MARKO@mail.hr", VrstaClana.STUDENT);
        } catch (NeispravanUnosException e) {
            System.out.println("Odbijeno: " + e.getMessage());
        }
        System.out.println("Po vrsti: " + clanovi.brojPoVrsti());

        System.out.println("\n--- 5. Posudbe ---");
        Posudba markova = posudbe.posudi(marko.getId(), drina.getId(), LocalDate.now().minusDays(30));
        posudbe.posudi(ana.getId(), avlija.getId());
        posudbe.posudi(ivan.getId(), inception.getId());
        System.out.println("Aktivnih posudbi: " + posudbe.sveAktivnePosudbe().size());
        System.out.println("U kašnjenju: " + posudbe.posudbeUKasnjenju().size());
        System.out.println("E-adrese koje kasne: " + posudbe.emailAdreseClanovaUKasnjenju());

        System.out.println("\n--- 6. Red čekanja ---");
        try {
            posudbe.posudi(ivan.getId(), drina.getId());
        } catch (PublikacijaNedostupnaException e) {
            System.out.println("Ivan: " + e.getMessage());
        }
        System.out.println("Ivan u redu na mjestu: " + posudbe.staviURed(ivan.getId(), drina.getId()));
        System.out.println("Ana u redu na mjestu: " + posudbe.staviURed(ana.getId(), drina.getId()));

        Posudba vracena = posudbe.vrati(markova.getId());
        System.out.printf("Marko vratio, zakasnina: %.2f EUR%n", vracena.iznosZakasnine());
        System.out.println("Prvi u redu: "
                + posudbe.sljedeciURedu(drina.getId()).map(Clan::getPunoIme).orElse("nitko"));
        try {
            posudbe.posudi(ana.getId(), drina.getId());
        } catch (PublikacijaNedostupnaException e) {
            System.out.println("Ana: " + e.getMessage());
        }
        posudbe.posudi(ivan.getId(), drina.getId());
        System.out.println("Ivan posudio. U redu ostaje: " + posudbe.redCekanja(drina.getId()).size());

        System.out.println("\n--- 7. Izvještaji ---");
        posudbe.posudbePoClanu().forEach((clan, lista) ->
                System.out.println(clan.getPunoIme() + ": " + lista.size() + " posudbi"));
        System.out.println("Po vrsti publikacije: " + posudbe.posudbePoVrstiPublikacije());
        System.out.println("Top najposuđivanijih: " + posudbe.topNajposudivanijih(5));
        System.out.printf("Prosječno dana posudbe: %.1f%n", posudbe.prosjecanBrojDanaPosudbe());
    }
}