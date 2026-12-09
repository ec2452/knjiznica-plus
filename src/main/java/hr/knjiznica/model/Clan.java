package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * Član knjižnice.
 */
public class Clan implements Serializable {

    private static final long serialVersionUID = 1L;
    private static int brojac = 1;

    private final int id;
    private String ime;
    private String prezime;
    private String email;
    private final LocalDate datumUclanjenja;
    private VrstaClana vrsta;

    public Clan(String ime, String prezime, String email, VrstaClana vrsta) {
        this.id = brojac++;
        setIme(ime);
        setPrezime(prezime);
        setEmail(email);
        setVrsta(vrsta);
        this.datumUclanjenja = LocalDate.now();
    }
    /** Konstruktor za rekonstrukciju iz baze (id i datum učlanjenja dolaze iz zapisa). */
    public Clan(int id, String ime, String prezime, String email, VrstaClana vrsta,
                LocalDate datumUclanjenja) {
        this.id = id;
        setIme(ime);
        setPrezime(prezime);
        setEmail(email);
        setVrsta(vrsta);
        if (datumUclanjenja == null) {
            throw new NeispravanUnosException("Datum učlanjenja je obavezan.");
        }
        this.datumUclanjenja = datumUclanjenja;
        uskladiBrojac(id);
    }

    /**
     * Statička polja se ne serijaliziraju, pa se nakon vraćanja sigurnosne kopije
     * brojač mora podići iznad najvećeg vraćenog id-a. Niži broj ga nikad ne smanjuje.
     */
    public static void uskladiBrojac(int najveciId) {
        brojac = Math.max(brojac, najveciId + 1);
    }


    public int getId() {
        return id;
    }

    public String getIme() {
        return ime;
    }

    public void setIme(String ime) {
        if (ime == null || ime.isBlank()) {
            throw new NeispravanUnosException("Ime ne smije biti prazno.");
        }
        this.ime = ime.trim();
    }

    public String getPrezime() {
        return prezime;
    }

    public void setPrezime(String prezime) {
        if (prezime == null || prezime.isBlank()) {
            throw new NeispravanUnosException("Prezime ne smije biti prazno.");
        }
        this.prezime = prezime.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || !email.contains("@")) {
            throw new NeispravanUnosException("E-pošta nije ispravna.");
        }
        this.email = email.trim();
    }

    public LocalDate getDatumUclanjenja() {
        return datumUclanjenja;
    }

    public VrstaClana getVrsta() {
        return vrsta;
    }

    public void setVrsta(VrstaClana vrsta) {
        if (vrsta == null) {
            throw new NeispravanUnosException("Vrsta člana je obavezna.");
        }
        this.vrsta = vrsta;
    }

    public String getPunoIme() {
        return ime + " " + prezime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Clan clan = (Clan) o;
        return id == clan.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        return String.format("Clan [id=%d, %s, email=%s, vrsta=%s, učlanjen=%s]",
                id, getPunoIme(), email, vrsta, datumUclanjenja);
    }
}