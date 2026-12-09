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
import hr.knjiznica.util.Dnevnik;
import hr.knjiznica.util.Rezultat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Veza između sučelja i logike. Drži servise i bazu, a sve radnje koje mijenjaju podatke
 * (dodaj, uredi, obriši, posudi, vrati) rade se OVDJE: promjena u memoriji + zapis u bazu.
 * Kontroleri tako nikad ne diraju bazu, nego samo pozivaju ove metode.
 *
 * <p><b>Dosljednost memorije i baze.</b> Memorija je privremena kopija (cache) baze, a
 * istina je u bazi. Radnja ide ovim redom: (1) provjera i promjena u memoriji, (2) zapis u bazu.
 * Ako zapis u bazu ne uspije, memorija se vraća na stanje iz baze ({@link #osvjeziMemorijuIzBaze}),
 * pa se korisniku nikad ne prikazuje nešto što nije spremljeno. Sam zapis posudbe i vraćanja
 * u bazi je transakcija (upis posudbe + promjena dostupnosti, ili ništa).
 *
 * <p><b>Višenitnost:</b> metode koje mijenjaju podatke zovu se s JavaFX niti. Iznimka su
 * {@link #spremiSve()} i {@link #uskladiBazuSMemorijom()}, koje smiju raditi na pozadinskoj niti.
 * Servisi sami štite svoje stanje (posudbe bravom), a ekrani se obavještavaju samo na JavaFX niti.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class KnjiznicaKontekst {

    private static final Logger LOG = Dnevnik.za(KnjiznicaKontekst.class);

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

    /**
     * Učitava postavke, otvara bazu i puni servise onim što je u njoj.
     *
     * @return kontekst s napunjenim servisima
     * @throws PristupBaziException ako se baza ne može otvoriti ili pročitati
     */
    public static KnjiznicaKontekst otvori() throws PristupBaziException {
        Postavke postavke;
        try {
            postavke = Postavke.ucitaj(DATOTEKA_POSTAVKI);
        } catch (DatotekaException e) {
            postavke = Postavke.zadane();   // nema datoteke: koristimo zadane vrijednosti
        }
        return otvori(DATOTEKA_BAZE, postavke);
    }

    /**
     * Isto, ali s izabranom datotekom baze i postavkama (koristi se u testovima).
     *
     * @param datotekaBaze datoteka baze (stvara se ako ne postoji)
     * @param postavke postavke aplikacije
     * @return kontekst s napunjenim servisima
     * @throws PristupBaziException ako se baza ne može otvoriti ili pročitati
     */
    public static KnjiznicaKontekst otvori(Path datotekaBaze, Postavke postavke)
            throws PristupBaziException {
        KnjiznicaBaza baza = new KnjiznicaBaza(DatabaseConnection.zaDatoteku(datotekaBaze));
        KnjiznicaKontekst k = new KnjiznicaKontekst(postavke, baza);
        k.posudbe.setMaxPosudbi(postavke.getLimitPosudbi());
        baza.ucitajSve(k.katalog, k.clanovi, k.posudbe);
        LOG.info(() -> "Baza otvorena: " + datotekaBaze + " (publikacija: " + k.katalog.velicina()
                + ", članova: " + k.clanovi.sviClanovi().size()
                + ", posudbi: " + k.posudbe.svePosudbe().size() + ")");
        return k;
    }

    // ---------- Pristup servisima ----------

    /**
     * Vraća servis kataloga.
     *
     * @return servis kataloga
     */
    public KatalogServis katalog() {
        return katalog;
    }

    /**
     * Vraća servis članova.
     *
     * @return servis članova
     */
    public ClanServis clanovi() {
        return clanovi;
    }

    /**
     * Vraća servis posudbi.
     *
     * @return servis posudbi
     */
    public PosudbaServis posudbe() {
        return posudbe;
    }

    /**
     * Vraća postavke aplikacije.
     *
     * @return učitane postavke
     */
    public Postavke postavke() {
        return postavke;
    }

    /**
     * Vraća pristup bazi.
     *
     * @return fasada prema bazi
     */
    public KnjiznicaBaza baza() {
        return baza;
    }

    // ---------- Obavijesti ekranima ----------

    /**
     * Ekran se prijavljuje da bude obaviješten kad se podaci promijene.
     *
     * @param slusatelj radnja koja se izvršava nakon svake promjene podataka
     */
    public void naPromjenu(Runnable slusatelj) {
        slusatelji.add(slusatelj);
    }

    /** Poziva se na JavaFX niti nakon svake promjene podataka. */
    public void obavijesti() {
        slusatelji.forEach(Runnable::run);
    }

    // ---------- Publikacije ----------

    /**
     * Dodaje publikaciju u katalog i bazu; ako zapis u bazu ne uspije, dodavanje se poništava.
     *
     * @param p nova publikacija
     * @throws KnjiznicaException ako je unos neispravan ili zapis u bazu ne uspije
     */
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

    /**
     * Poziva se nakon što su podaci publikacije već izmijenjeni.
     *
     * @param p publikacija čiji su podaci izmijenjeni
     * @throws KnjiznicaException ako zapis u bazu ne uspije (memorija se vraća na stanje iz baze)
     */
    public void spremiPublikaciju(Publikacija p) throws KnjiznicaException {
        zapisiUBazu(() -> baza.publikacije().save(p));
        obavijesti();
    }

    /**
     * Briše publikaciju iz kataloga i baze.
     *
     * @param p publikacija za brisanje
     * @throws KnjiznicaException ako je publikacija posuđena ili brisanje u bazi ne uspije
     */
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

    /**
     * Registrira člana u memoriji i bazi; ako zapis u bazu ne uspije, registracija se poništava.
     *
     * @param ime ime člana
     * @param prezime prezime člana
     * @param email e-pošta člana (jedinstvena)
     * @param vrsta vrsta članstva
     * @return registrirani član
     * @throws KnjiznicaException ako je unos neispravan ili zapis u bazu ne uspije
     */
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

    /**
     * Mijenja podatke člana u memoriji i bazi.
     *
     * @param id identifikator člana
     * @param ime novo ime
     * @param prezime novo prezime
     * @param email nova e-pošta
     * @param vrsta nova vrsta članstva
     * @throws KnjiznicaException ako član ne postoji, unos nije ispravan ili zapis u bazu ne uspije
     */
    public void izmijeniClana(int id, String ime, String prezime, String email, VrstaClana vrsta)
            throws KnjiznicaException {
        clanovi.izmijeni(id, ime, prezime, email, vrsta);
        zapisiUBazu(() -> baza.clanovi().save(clanovi.dohvati(id)));
        obavijesti();
    }

    /**
     * Briše člana iz memorije i baze.
     *
     * @param clan član za brisanje
     * @throws KnjiznicaException ako član ima povijest posudbi ili brisanje u bazi ne uspije
     */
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

    /**
     * Posuđuje publikaciju članu i zapisuje posudbu u bazu (u jednoj transakciji).
     *
     * @param clanId identifikator člana
     * @param publikacijaId identifikator publikacije
     * @return nastala posudba
     * @throws KnjiznicaException ako član ne postoji, publikacija nije dostupna, limit je prekoračen ili zapis ne uspije
     */
    public Posudba posudi(int clanId, int publikacijaId) throws KnjiznicaException {
        Posudba posudba = posudbe.posudi(clanId, publikacijaId);
        zapisiUBazu(() -> baza.posudbe().zabiljeziPosudbu(posudba));
        LOG.info(() -> "Posudba #" + posudba.getId() + ": član " + clanId + " posudio publikaciju " + publikacijaId);
        obavijesti();
        return posudba;
    }

    /**
     * Vraća posudbu i zapisuje vraćanje u bazu (u jednoj transakciji).
     *
     * @param posudbaId identifikator aktivne posudbe
     * @return vraćena posudba (iz nje se čita zakasnina)
     * @throws KnjiznicaException ako posudba ne postoji ili zapis ne uspije
     */
    public Posudba vrati(int posudbaId) throws KnjiznicaException {
        Posudba posudba = posudbe.vrati(posudbaId);
        zapisiUBazu(() -> baza.posudbe().zabiljeziVracanje(posudba));
        LOG.info(() -> "Vraćena posudba #" + posudbaId);
        obavijesti();
        return posudba;
    }

    /**
     * Produljuje aktivnu posudbu i sprema novi rok u bazu.
     *
     * @param posudbaId identifikator aktivne posudbe
     * @return produljena posudba
     * @throws KnjiznicaException ako pravila ne dopuštaju produljenje ili zapis ne uspije
     */
    public Posudba produlji(int posudbaId) throws KnjiznicaException {
        Posudba posudba = posudbe.produlji(posudbaId);
        zapisiUBazu(() -> baza.posudbe().save(posudba));
        LOG.info(() -> "Produljena posudba #" + posudbaId + ", novi rok: " + posudba.getRok());
        obavijesti();
        return posudba;
    }

    // ---------- Masovne operacije (zovu se iz pozadinske niti) ----------

    /**
     * Sprema cijelo stanje iz memorije u bazu u jednoj transakciji. Ako ne uspije, memorija se
     * vraća na stanje iz baze. Ne poziva {@link #obavijesti()} jer se može izvršiti na pozadinskoj
     * niti: pozivatelj mora nakon greške sam osvježiti ekrane na JavaFX niti.
     *
     * @throws PristupBaziException ako spremanje ne uspije
     */
    public void spremiSve() throws PristupBaziException {
        try {
            baza.spremiSve(katalog, clanovi, posudbe);
        } catch (PristupBaziException | RuntimeException e) {
            osvjeziMemorijuIzBaze(e);
            throw e;
        }
    }

    /**
     * Nakon vraćanja sigurnosne kopije briše iz baze ono čega više nema u memoriji
     * (redom: posudbe, publikacije, članovi, zbog stranih ključeva), pa sprema stanje.
     * Ako nešto pođe po zlu, memorija se vraća na ono što je u bazi.
     *
     * @throws PristupBaziException ako usklađivanje ne uspije
     */
    public void uskladiBazuSMemorijom() throws PristupBaziException {
        try {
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
            baza.spremiSve(katalog, clanovi, posudbe);
        } catch (PristupBaziException | RuntimeException e) {
            osvjeziMemorijuIzBaze(e);
            throw e;
        }
    }

    // ---------- Dosljednost memorije i baze ----------

    /** Jedan zapis u bazu; smije baciti bilo koju iznimku aplikacije. */
    @FunctionalInterface
    private interface ZapisUBazu {
        void izvrsi() throws KnjiznicaException;
    }

    /**
     * Izvršava zapis u bazu nakon što je promjena već napravljena u memoriji. Ako zapis ne uspije,
     * memorija se vraća na stanje iz baze, ekrani se osvježe, a iznimka ide dalje prema korisniku.
     */
    private void zapisiUBazu(ZapisUBazu zapis) throws KnjiznicaException {
        try {
            zapis.izvrsi();
        } catch (KnjiznicaException | RuntimeException e) {
            osvjeziMemorijuIzBaze(e);
            obavijesti();
            throw e;
        }
    }

    /**
     * Ponovno puni servise iz baze (baza je izvor istine), a redove čekanja, koji se ne spremaju
     * u bazu, prenosi na nove objekte članova. Ako ni čitanje iz baze ne uspije, ta se greška
     * dodaje izvornoj iznimci kao "suppressed" i memorija ostaje kakva jest.
     */
    private void osvjeziMemorijuIzBaze(Throwable uzrok) {
        LOG.log(Level.WARNING, "Zapis u bazu nije uspio; memorija se vraća na stanje iz baze", uzrok);
        Map<Integer, List<Integer>> redovi = new HashMap<>();
        posudbe.sviRedoviCekanja().forEach((idPublikacije, clanoviReda) ->
                redovi.put(idPublikacije, clanoviReda.stream().map(Clan::getId).toList()));
        try {
            baza.ucitajSve(katalog, clanovi, posudbe);
            Map<Integer, List<Clan>> noviRedovi = new HashMap<>();
            redovi.forEach((idPublikacije, idClanova) -> {
                if (katalog.pronadiPoId(idPublikacije).isEmpty()) {
                    return;
                }
                List<Clan> red = idClanova.stream()
                        .map(clanovi::pokusajDohvatiti)
                        .filter(Rezultat::isUspjeh)
                        .map(Rezultat::getVrijednost)
                        .toList();
                if (!red.isEmpty()) {
                    noviRedovi.put(idPublikacije, red);
                }
            });
            posudbe.obnovi(posudbe.svePosudbe(), noviRedovi);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Ni čitanje iz baze nije uspjelo; memorija ostaje kakva jest", e);
            uzrok.addSuppressed(e);
        }
    }
}