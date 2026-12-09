package hr.knjiznica.demo;

import hr.knjiznica.exception.PristupBaziException;
import hr.knjiznica.model.*;
import hr.knjiznica.repository.*;
import hr.knjiznica.service.ClanServis;
import hr.knjiznica.service.KatalogServis;
import hr.knjiznica.service.PosudbaServis;
import hr.knjiznica.util.Par;
import hr.knjiznica.util.Rezultat;

import java.util.ArrayList;
import java.util.List;

import static hr.knjiznica.util.GenerickeMetode.*;

/**
 * Privremena klasa za provjeru generičkog programiranja.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class GenerikaDemo {
/** Samo za pokretanje iz naredbenog retka; objekt se ne stvara. */
private GenerikaDemo() {
}

    /**
     * Pokreće demonstraciju generičkih klasa i metoda i ispisuje rezultate.
     *
     * @param args argumenti naredbenog retka (ne koriste se)
     * @throws Exception ako demonstracija naiđe na grešku (baza, datoteka, niti)
     */
    public static void main(String[] args) throws Exception {
        System.out.println("--- 1. Jedno sučelje, tri repozitorija ---");
        PublikacijaRepository pubRepo = new PublikacijaRepository();
        ClanRepository clanRepo = new ClanRepository();
        PosudbaRepository posudbaRepo = new PosudbaRepository();

        Knjiga drina = new Knjiga("Na Drini ćuprija", 1945, "Ivo Andrić", "111", 320, "Roman");
        Knjiga avlija = new Knjiga("Prokleta avlija", 1954, "Ivo Andrić", "222", 150, "Roman");
        Casopis geo = new Casopis("National Geographic", 2024, 5, 11);
        DVD inception = new DVD("Inception", 2010, 148, "Christopher Nolan");
        pubRepo.save(drina);
        pubRepo.save(avlija);
        pubRepo.save(geo);
        pubRepo.save(inception);

        Clan marko = new Clan("Marko", "Horvat", "marko@mail.hr", VrstaClana.REDOVNI);
        clanRepo.save(marko);
        posudbaRepo.save(new Posudba(drina, marko));

        // Jedna generička metoda radi sa SVAKIM repozitorijem
        ispisiSve("Publikacije", pubRepo);
        ispisiSve("Članovi", clanRepo);
        ispisiSve("Posudbe", posudbaRepo);

        System.out.println("\nfindById: " + pubRepo.findById(drina.getId()).map(Publikacija::getNaslov).orElse("-"));
        System.out.println("Brisanje časopisa: " + pubRepo.deleteById(geo.getId()));
        System.out.println("Ponovno brisanje:  " + pubRepo.deleteById(geo.getId()));
        System.out.println("Preostalo: " + pubRepo.count());
        System.out.println("Po naslovu 'dri': " + pubRepo.findByNaslov("dri").size());
        System.out.println("Knjiga: " + pubRepo.findByVrsta(Knjiga.class).size()
                + ", DVD: " + pubRepo.findByVrsta(DVD.class).size());
        System.out.println("Član po e-pošti: "
                + clanRepo.findByEmail("MARKO@mail.hr").map(Clan::getPunoIme).orElse("-"));

        System.out.println("\n--- 2. Generička klasa Par ---");
        Par<String, Long> par = Par.of("Na Drini ćuprija", 3L);
        System.out.println("Par:       " + par);
        System.out.println("Zamijenjen: " + par.zamijeni());
        System.out.println("mapPrvi(duljina): " + par.mapPrvi(String::length));

        System.out.println("\n--- 3. Par i Rezultat u servisima ---");
        KatalogServis katalog = new KatalogServis();
        ClanServis clanovi = new ClanServis();
        PosudbaServis posudbe = new PosudbaServis(katalog, clanovi);
        Knjiga zlato = new Knjiga("Zlatarovo zlato", 1871, "August Šenoa", "333", 200, "Povijesni roman");
        katalog.dodaj(zlato);
        Clan ana = clanovi.registriraj("Ana", "Anić", "ana@mail.hr", VrstaClana.STUDENT);
        Posudba p = posudbe.posudi(ana.getId(), zlato.getId());
        posudbe.vrati(p.getId());
        posudbe.posudi(ana.getId(), zlato.getId());
        for (Par<String, Long> red : posudbe.topNajposudivanijihPar(3)) {
            System.out.println(red.getPrvi() + " -> " + red.getDrugi());
        }
        Rezultat<Clan> ok = clanovi.pokusajDohvatiti(ana.getId());
        Rezultat<Clan> los = clanovi.pokusajDohvatiti(99999);
        System.out.println(ok.map(Clan::getPunoIme));
        System.out.println(los.map(Clan::getPunoIme));

        System.out.println("\n--- 4. Generičke metode s ograničenjem ---");
        List<Integer> brojevi = List.of(3, 9, 4);
        List<String> rijeci = List.of("jabuka", "kruška", "šljiva");
        List<Knjiga> knjige = List.of(drina, avlija);
        System.out.println("Najveći broj: " + najveci(brojevi));
        System.out.println("Najveća riječ: " + najveci(rijeci));
        Publikacija najvecaKnjiga = najveci(knjige);
        System.out.println("Najveća knjiga (po naslovu): " + najvecaKnjiga.getNaslov());
        System.out.println("minIMax: " + minIMax(brojevi));

        System.out.println("\n--- 5. Wildcard extends ---");
        System.out.println("List<Knjiga>:");
        ispisi(knjige);
        System.out.println("List<DVD>:");
        ispisi(List.of(inception));

        System.out.println("\n--- 6. Wildcard super (kopiranje) ---");
        List<Publikacija> svePublikacije = new ArrayList<>();
        List<Object> bilosto = new ArrayList<>();
        kopiraj(knjige, svePublikacije);
        kopiraj(knjige, bilosto);
        System.out.println("U List<Publikacija>: " + svePublikacije.size());
        System.out.println("U List<Object>: " + bilosto.size());

        System.out.println("\n--- 7. Type erasure ---");
        List<String> tekstovi = new ArrayList<>();
        List<Integer> cijeli = new ArrayList<>();
        System.out.println("Ista klasa u radu programa: " + (tekstovi.getClass() == cijeli.getClass()));
        System.out.println("Naziv klase: " + tekstovi.getClass().getName());

        System.out.println("\n--- 8. Generika naspram tipa Object ---");
        demoStarogPristupa();
    }

    /** Jedna metoda za sve repozitorije: T i ID se izvode iz argumenta. */
    private static <T, ID> void ispisiSve(String naslov, Repository<T, ID> repo)
            throws PristupBaziException {
        System.out.println(naslov + " (" + repo.count() + "):");
        for (T entitet : repo.findAll()) {
            System.out.println("  " + entitet);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void demoStarogPristupa() {
        List stara = new ArrayList(); // "sirovi" tip, bez generike
        stara.add("tekst");
        stara.add(42);                // prolazi prevođenje, iako ne bi smjelo
        try {
            for (Object o : stara) {
                String s = (String) o;
                System.out.println("Pročitano: " + s);
            }
        } catch (ClassCastException e) {
            System.out.println("Stari pristup: greška tek u radu programa (ClassCastException)");
        }

        List<String> nova = new ArrayList<>();
        nova.add("tekst");
        // nova.add(42);  // ovo se uopće ne prevodi
        System.out.println("Generika: pogrešan tip ne prolazi ni prevođenje.");
    }
}