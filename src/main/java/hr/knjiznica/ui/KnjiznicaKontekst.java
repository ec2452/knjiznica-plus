package hr.knjiznica.ui;

import hr.knjiznica.exception.DatotekaException;
import hr.knjiznica.exception.KnjiznicaException;
import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PristupBaziException;
import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.Publikacija;
import hr.knjiznica.model.VrstaClana;
import hr.knjiznica.io.Postavke;
import hr.knjiznica.repository.KnjiznicaBaza;
import hr.knjiznica.service.ClanServis;
import hr.knjiznica.service.KatalogServis;
import hr.knjiznica.service.PosudbaServis;
import hr.knjiznica.util.DatabaseConnection;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Veza između sučelja i logike. Drži servise i bazu, a sve radnje koje mijenjaju podatke
 * (dodaj, uredi, obriši, posudi, vrati) rade se OVDJE: promjena u memoriji + zapis u bazu.
 * Kontroleri tako nikad ne diraju bazu, nego samo pozivaju ove metode.
 */
public class KnjiznicaKontekst {

    private static final Path DATOTEKA_POSTAVKI = Path.of("knjiznica.properties");
    private static final Path DATOTEKA_BAZE = Path.of("podaci", "knjiznica.db");

    private final KatalogServis katalog = new KatalogServis();
    private final ClanServis clanovi = new ClanServis();
    private final PosudbaServis posudbe = new PosudbaServis(katalog, clanovi);
    private final Postavke postavke;
    private final KnjiznicaBaza baza;
    private final List<Runnable> slusatelji = new ArrayList<>();

    private KnjiznicaKontekst(Postavke postavke, KnjiznicaBaza baza) {
        this.postavke = postavke;
        this.baza = baza;
    }

    /** Učitava postavke, otvara bazu i puni servise onim što je u njoj. */
    public static KnjiznicaKontekst otvori() throws PristupBaziException {
        Postavke postavke;
        try {
            postavke = Postavke.ucitaj(DATOTEKA_POSTAVKI);
        } catch (DatotekaException e) {
            postavke = Postavke.zadane();   // nema datoteke: koristimo zadane vrijednosti
        }
        KnjiznicaBaza baza = new KnjiznicaBaza(DatabaseConnection.zaDatoteku(DATOTEKA_BAZE));
        KnjiznicaKontekst k = new KnjiznicaKontekst(postavke, baza);
        k.posudbe.setMaxPosudbi(postavke.getLimitPosudbi());
        baza.ucitajSve(k.katalog, k.clanovi, k.posudbe);
        return k;
    }

    // ---------- Pristup servisima ----------

    public KatalogServis katalog() {
        return katalog;
    }

    public ClanServis clanovi() {
        return clanovi;
    }

    public PosudbaServis posudbe() {
        return posudbe;
    }

    public Postavke postavke() {
        return postavke;
    }

    public KnjiznicaBaza baza() {
        return baza;
    }

    // ---------- Obavijesti ekranima ----------

    /** Ekran se prijavljuje da bude obaviješten kad se podaci promijene. */
    public void naPromjenu(Runnable slusatelj) {
        slusatelji.add(slusatelj);
    }

    /** Poziva se na JavaFX niti nakon svake promjene podataka. */
    public void obavijesti() {
        slusatelji.forEach(Runnable::run);
    }

    // ---------- Publikacije ----------

    public void dodajPublikaciju(Publikacija p) throws KnjiznicaException {
        katalog.dodaj(p);
        try {
            baza.publikacije().save(p);
        } catch (PristupBaziException e) {
            katalog.ukloni(p.getId());   // poništi promjenu u memoriji
            throw e;
        }
        obavijesti();
    }

    /** Poziva se nakon što su podaci publikacije već izmijenjeni. */
    public void spremiPublikaciju(Publikacija p) throws KnjiznicaException {
        baza.publikacije().save(p);
        obavijesti();
    }

    public void obrisiPublikaciju(Publikacija p) throws KnjiznicaException {
        boolean imaPovijest = posudbe.svePosudbe().stream()
                .anyMatch(x -> x.getPublikacija().getId() == p.getId());
        if (imaPovijest) {
            throw new NeispravanUnosException("Publikacija '" + p.getNaslov()
                    + "' ima povijest posudbi pa se ne može obrisati.");
        }
        katalog.ukloni(p.getId());
        try {
            baza.publikacije().deleteById(p.getId());
        } catch (PristupBaziException e) {
            katalog.dodaj(p);
            throw e;
        }
        obavijesti();
    }

    // ---------- Članovi ----------

    public Clan registrirajClana(String ime, String prezime, String email, VrstaClana vrsta)
            throws KnjiznicaException {
        Clan clan = clanovi.registriraj(ime, prezime, email, vrsta);
        try {
            baza.clanovi().save(clan);
        } catch (PristupBaziException e) {
            clanovi.obrisi(clan.getId());
            throw e;
        }
        obavijesti();
        return clan;
    }

    public void izmijeniClana(int id, String ime, String prezime, String email, VrstaClana vrsta)
            throws KnjiznicaException {
        clanovi.izmijeni(id, ime, prezime, email, vrsta);
        baza.clanovi().save(clanovi.dohvati(id));
        obavijesti();
    }

    public void obrisiClana(Clan clan) throws KnjiznicaException {
        boolean imaPovijest = posudbe.svePosudbe().stream()
                .anyMatch(x -> x.getClan().getId() == clan.getId());
        if (imaPovijest) {
            throw new NeispravanUnosException("Član " + clan.getPunoIme()
                    + " ima povijest posudbi pa se ne može obrisati.");
        }
        clanovi.obrisi(clan.getId());
        try {
            baza.clanovi().deleteById(clan.getId());
        } catch (PristupBaziException e) {
            clanovi.dodajPostojeceg(clan);
            throw e;
        }
        obavijesti();
    }

    // ---------- Posudbe ----------

    public Posudba posudi(int clanId, int publikacijaId) throws KnjiznicaException {
        Posudba posudba = posudbe.posudi(clanId, publikacijaId);
        baza.posudbe().zabiljeziPosudbu(posudba);
        obavijesti();
        return posudba;
    }

    public Posudba vrati(int posudbaId) throws KnjiznicaException {
        Posudba posudba = posudbe.vrati(posudbaId);
        baza.posudbe().zabiljeziVracanje(posudba);
        obavijesti();
        return posudba;
    }

    // ---------- Masovne operacije (zovu se iz pozadinske niti) ----------

    /** Sprema cijelo stanje iz memorije u bazu u jednoj transakciji. */
    public void spremiSve() throws PristupBaziException {
        baza.spremiSve(katalog, clanovi, posudbe);
    }

    /**
     * Nakon vraćanja sigurnosne kopije briše iz baze ono čega više nema u memoriji
     * (redom: posudbe, publikacije, članovi, zbog stranih ključeva), pa sprema stanje.
     */
    public void uskladiBazuSMemorijom() throws PristupBaziException {
        Set<Integer> idPosudbi = posudbe.svePosudbe().stream()
                .map(Posudba::getId).collect(Collectors.toSet());
        for (Posudba p : baza.posudbe().findAll()) {
            if (!idPosudbi.contains(p.getId())) {
                baza.posudbe().deleteById(p.getId());
            }
        }
        for (Publikacija p : baza.publikacije().findAll()) {
            if (katalog.pronadiPoId(p.getId()).isEmpty()) {
                baza.publikacije().deleteById(p.getId());
            }
        }
        for (Clan c : baza.clanovi().findAll()) {
            if (!clanovi.pokusajDohvatiti(c.getId()).isUspjeh()) {
                baza.clanovi().deleteById(c.getId());
            }
        }
        spremiSve();
    }
}