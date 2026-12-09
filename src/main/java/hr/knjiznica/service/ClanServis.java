package hr.knjiznica.service;
import hr.knjiznica.util.Rezultat;
import hr.knjiznica.exception.ClanNePostojiException;
import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.model.Clan;
import hr.knjiznica.model.VrstaClana;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Upravlja članovima knjižnice.
 *
 * <p>Članovi su u {@link HashMap} s id-em kao ključem, jer je najčešća operacija
 * traženje člana po id-u, a to je u HashMapu u prosjeku konstantno vrijeme.
 *
 * <p><b>Višenitnost:</b> nije sigurna za istodobni pristup (obična {@link HashMap}, bez sinkronizacije).
 * Koristi se iz JavaFX niti; ako ga treba čitati i mijenjati iz više niti, pozivatelj mora sam sinkronizirati.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class ClanServis {

    private final Map<Integer, Clan> clanovi = new HashMap<>();
    /** Stvara prazan popis članova. */
    public ClanServis() {
    }

    /**
     * Registrira novog člana.
     *
     * @param ime ime (ne smije biti prazno)
     * @param prezime prezime (ne smije biti prazno)
     * @param email e-pošta; mora biti jedinstvena (bez obzira na veličinu slova)
     * @param vrsta vrsta članstva
     * @return registrirani član s dodijeljenim id-em
     * @throws NeispravanUnosException ako su podaci neispravni ili e-pošta već postoji
     */
    public Clan registriraj(String ime, String prezime, String email, VrstaClana vrsta) {
        if (emailZauzet(email, -1)) {
            throw new NeispravanUnosException("Član s e-poštom " + email + " već postoji.");
        }
        Clan clan = new Clan(ime, prezime, email, vrsta);
        clanovi.put(clan.getId(), clan);
        return clan;
    }

    /**
     * Dohvaća člana po id-u.
     *
     * @param id identifikator člana
     * @return član s tim id-em
     * @throws ClanNePostojiException ako član ne postoji
     */
    public Clan dohvati(int id) throws ClanNePostojiException {
        Clan clan = clanovi.get(id);
        if (clan == null) {
            throw new ClanNePostojiException(id);
        }
        return clan;
    }

    /**
     * Alternativa metodi dohvati: umjesto iznimke vraća Rezultat
     * (uspjeh s članom ili poruku o grešci).
     *
     * @param id identifikator člana
     * @return uspjeh s članom ili grešku s porukom ako ga nema
     */
    public Rezultat<Clan> pokusajDohvatiti(int id) {
        Clan clan = clanovi.get(id);
        if (clan == null) {
            return Rezultat.greska("Član s id-em " + id + " ne postoji.");
        }
        return Rezultat.uspjeh(clan);
    }

    /**
     * Mijenja podatke postojećeg člana.
     *
     * @param id identifikator člana
     * @param ime novo ime
     * @param prezime novo prezime
     * @param email nova e-pošta; ne smije pripadati drugom članu
     * @param vrsta nova vrsta članstva
     * @throws ClanNePostojiException ako član ne postoji
     * @throws NeispravanUnosException ako su podaci neispravni ili e-pošta već pripada drugom članu
     */
    public void izmijeni(int id, String ime, String prezime, String email, VrstaClana vrsta)
            throws ClanNePostojiException {
        Clan clan = dohvati(id);
        if (emailZauzet(email, id)) {
            throw new NeispravanUnosException("Član s e-poštom " + email + " već postoji.");
        }
        clan.setIme(ime);
        clan.setPrezime(prezime);
        clan.setEmail(email);
        clan.setVrsta(vrsta);
    }

    /**
     * Briše člana iz popisa.
     *
     * @param id identifikator člana
     * @throws ClanNePostojiException ako član ne postoji
     */
    public void obrisi(int id) throws ClanNePostojiException {
        if (clanovi.remove(id) == null) {
            throw new ClanNePostojiException(id);
        }
    }

    /**
     * Traži članove čije prezime sadrži zadani tekst (bez razlike veličine slova).
     *
     * @param dioPrezimena traženi dio prezimena; {@code null} ili prazan tekst vraća sve članove
     * @return nepromjenjiv popis pogodaka, poredan po prezimenu pa imenu
     */
    public List<Clan> traziPoPrezimenu(String dioPrezimena) {
        String trazeno = dioPrezimena == null ? "" : dioPrezimena.trim().toLowerCase();
        return clanovi.values().stream()
                .filter(c -> c.getPrezime().toLowerCase().contains(trazeno))
                .sorted(poPrezimenuPaImenu())
                .toList();
    }

    /**
     * Nepromjenjiv popis svih članova, poredan po prezimenu pa imenu.
     *
     * @return popis svih članova
     */
    public List<Clan> sviClanovi() {
        return clanovi.values().stream().sorted(poPrezimenuPaImenu()).toList();
    }

    /**
     * Izvlači e-adrese svih članova.
     *
     * @return abecedno poredan nepromjenjiv popis e-adresa
     */
    public List<String> emailAdrese() {
        return clanovi.values().stream().map(Clan::getEmail).sorted().toList();
    }

    /**
     * Broji članove po vrsti članstva.
     *
     * @return mapa vrsta, broj članova; ključevi su poredani redoslijedom u enumu
     */
    public Map<VrstaClana, Long> brojPoVrsti() {
        return clanovi.values().stream().collect(Collectors.groupingBy(
                Clan::getVrsta, TreeMap::new, Collectors.counting()));
    }

    /**
     * Vraća broj članova.
     *
     * @return broj registriranih članova
     */
    public int broj() {
        return clanovi.size();
    }

    private boolean emailZauzet(String email, int osimClanaId) {
        if (email == null) {
            return false;
        }
        String trazeni = email.trim();
        return clanovi.values().stream()
                .filter(c -> c.getId() != osimClanaId)
                .anyMatch(c -> c.getEmail().equalsIgnoreCase(trazeni));
    }

    private Comparator<Clan> poPrezimenuPaImenu() {
        return Comparator.comparing(Clan::getPrezime, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Clan::getIme, String.CASE_INSENSITIVE_ORDER);
    }

    /** Briše sve članove (koristi se pri vraćanju sigurnosne kopije). */
    public void isprazni() {
        clanovi.clear();
    }

    /**
     * Vraća već postojećeg člana s njegovim izvornim id-em
     * (koristi se pri vraćanju sigurnosne kopije; registriraj bi dodijelio novi id).
     *
     * @param clan član koji se vraća (zadržava svoj id)
     * @throws NeispravanUnosException ako je član {@code null}
     */
    public void dodajPostojeceg(Clan clan) {
        if (clan == null) {
            throw new NeispravanUnosException("Član ne smije biti prazan.");
        }
        clanovi.put(clan.getId(), clan);
    }
}