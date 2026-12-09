package hr.knjiznica.io;

import hr.knjiznica.exception.DatotekaException;
import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.Publikacija;
import hr.knjiznica.service.ClanServis;
import hr.knjiznica.service.KatalogServis;
import hr.knjiznica.service.PosudbaServis;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.StreamCorruptedException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Sigurnosna kopija cijelog stanja knjižnice pomoću serijalizacije (binarna datoteka).
 *
 * <p><b>Višenitnost:</b> klasa nema stanja, ali mijenja zadane servise; za vrijeme spremanja i vraćanja
 * sučelje je zaključano (poziva se iz pozadinske niti dok ostalo ne dira servise).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class SigurnosnaKopija {

    /** Dopuštene su samo naše klase i osnovne Javine; sve ostalo se odbija (sigurnost). */
    private static final String FILTER = "hr.knjiznica.**;java.base/*;!*";

    private SigurnosnaKopija() {
    }

    /**
     * Sprema cijelo stanje u datoteku.
     *
     * @param datoteka odredišna datoteka
     * @param katalog katalog čije se publikacije spremaju
     * @param clanovi članovi koji se spremaju
     * @param posudbe posudbe i redovi čekanja koji se spremaju
     * @throws DatotekaException ako zapisivanje ne uspije
     */
    public static void spremi(Path datoteka, KatalogServis katalog,
                              ClanServis clanovi, PosudbaServis posudbe) throws DatotekaException {
        if (datoteka == null) {
            throw new DatotekaException("Putanja datoteke nije zadana.");
        }
        StanjeKnjiznice stanje = new StanjeKnjiznice(
                katalog.getSve(), clanovi.sviClanovi(), posudbe.svePosudbe(), posudbe.sviRedoviCekanja());

        try {
            IoGreske.osigurajMapu(datoteka);
            try (ObjectOutputStream out = new ObjectOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(datoteka)))) {
                out.writeObject(stanje);
            }
        } catch (IOException e) {
            throw IoGreske.pretvori(e, datoteka, "Spremanje sigurnosne kopije");
        }
    }

    /**
     * Vraća stanje iz datoteke i njime ZAMJENJUJE sadržaj servisa.
     *
     * @param datoteka datoteka s kopijom
     * @param katalog katalog koji se puni iz kopije (prethodni sadržaj se briše)
     * @param clanovi članovi koji se pune iz kopije
     * @param posudbe posudbe i redovi čekanja koji se pune iz kopije
     * @return učitano stanje (npr. za ispis sažetka)
     * @throws DatotekaException ako datoteka ne postoji, oštećena je ili je iz druge verzije programa
     */
    public static StanjeKnjiznice ucitaj(Path datoteka, KatalogServis katalog,
                                         ClanServis clanovi, PosudbaServis posudbe) throws DatotekaException {
        IoGreske.provjeriZaCitanje(datoteka);

        StanjeKnjiznice stanje;
        try (ObjectInputStream in = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(datoteka)))) {
            in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(FILTER));
            Object procitano = in.readObject();
            if (!(procitano instanceof StanjeKnjiznice s)) {
                throw new DatotekaException("Datoteka ne sadrži sigurnosnu kopiju knjižnice.");
            }
            stanje = s;
        } catch (InvalidClassException e) {
            if (e.getMessage() != null && e.getMessage().contains("REJECTED")) {
                throw new DatotekaException("Datoteka sadrži nedopuštene klase i nije učitana: " + datoteka, e);
            }
            throw new DatotekaException("Sigurnosna kopija je nastala u drugoj verziji programa "
                    + "i ne može se učitati: " + datoteka, e);
        } catch (StreamCorruptedException e) {
            throw new DatotekaException("Datoteka nije valjana sigurnosna kopija: " + datoteka, e);
        } catch (ClassNotFoundException e) {
            throw new DatotekaException("Sigurnosna kopija sadrži nepoznatu klasu: " + datoteka, e);
        } catch (IOException e) {
            throw IoGreske.pretvori(e, datoteka, "Učitavanje sigurnosne kopije");
        }

        try {
            katalog.isprazni();
            for (Publikacija p : stanje.getPublikacije()) {
                katalog.dodaj(p);
            }
            clanovi.isprazni();
            for (Clan c : stanje.getClanovi()) {
                clanovi.dodajPostojeceg(c);
            }
            posudbe.obnovi(stanje.getPosudbe(), stanje.getRedoviCekanja());
        } catch (NeispravanUnosException e) {
            throw new DatotekaException("Sigurnosna kopija je oštećena: " + e.getMessage(), e);
        }

        uskladiBrojace(stanje);
        return stanje;
    }

    /**
     * Statička polja (brojači id-eva) se NE serijaliziraju. U novom pokretanju programa
     * brojači krenu od 1, pa bi novi objekti dobili već zauzete id-eve. Zato ih podižemo
     * iznad najvećeg vraćenog id-a.
     */
    private static void uskladiBrojace(StanjeKnjiznice stanje) {
        Publikacija.uskladiBrojac(stanje.getPublikacije().stream()
                .mapToInt(Publikacija::getId).max().orElse(0));
        Clan.uskladiBrojac(stanje.getClanovi().stream()
                .mapToInt(Clan::getId).max().orElse(0));
        Posudba.uskladiBrojac(stanje.getPosudbe().stream()
                .mapToInt(Posudba::getId).max().orElse(0));
    }
}