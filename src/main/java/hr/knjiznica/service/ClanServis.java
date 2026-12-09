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
 */
public class ClanServis {

    private final Map<Integer, Clan> clanovi = new HashMap<>();

    /**
     * Registrira novog člana.
     *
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
     */
    public Rezultat<Clan> pokusajDohvatiti(int id) {
        Clan clan = clanovi.get(id);
        if (clan == null) {
            return Rezultat.greska("Član s id-em " + id + " ne postoji.");
        }
        return Rezultat.uspjeh(clan);
    }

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

    public void obrisi(int id) throws ClanNePostojiException {
        if (clanovi.remove(id) == null) {
            throw new ClanNePostojiException(id);
        }
    }

    public List<Clan> traziPoPrezimenu(String dioPrezimena) {
        String trazeno = dioPrezimena == null ? "" : dioPrezimena.trim().toLowerCase();
        return clanovi.values().stream()
                .filter(c -> c.getPrezime().toLowerCase().contains(trazeno))
                .sorted(poPrezimenuPaImenu())
                .toList();
    }

    /** Nepromjenjiv popis svih članova, poredan po prezimenu pa imenu. */
    public List<Clan> sviClanovi() {
        return clanovi.values().stream().sorted(poPrezimenuPaImenu()).toList();
    }

    /** Mapiranje: izvlači samo e-adrese. */
    public List<String> emailAdrese() {
        return clanovi.values().stream().map(Clan::getEmail).sorted().toList();
    }

    /** TreeMap: vrste su poredane redoslijedom u enumu. */
    public Map<VrstaClana, Long> brojPoVrsti() {
        return clanovi.values().stream().collect(Collectors.groupingBy(
                Clan::getVrsta, TreeMap::new, Collectors.counting()));
    }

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
     */
    public void dodajPostojeceg(Clan clan) {
        if (clan == null) {
            throw new NeispravanUnosException("Član ne smije biti prazan.");
        }
        clanovi.put(clan.getId(), clan);
    }
}