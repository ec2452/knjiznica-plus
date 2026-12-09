package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.util.GeneratorId;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * Član knjižnice.
 *
 * <p><b>Višenitnost:</b> nije sigurna za istodobni pristup: polja se mijenjaju bez sinkronizacije. Ime, prezime, e-pošta i
 * vrsta provjeravaju se u setterima, pa objekt nikad ne ostaje u neispravnom stanju.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class Clan implements Serializable {

    /** Oznaka verzije serijaliziranog oblika; mijenja se kad se klasa promijeni nekompatibilno. */
    private static final long serialVersionUID = 1L;
    private static final GeneratorId GENERATOR_ID = new GeneratorId();

    /** Jedinstveni identifikator člana. */
    private final int id;
    /** Ime člana (nikad prazno). */
    private String ime;
    /** Prezime člana (nikad prazno). */
    private String prezime;
    /** E-adresa člana (sadrži znak @). */
    private String email;
    /** Datum kad je član registriran. */
    private final LocalDate datumUclanjenja;
    /** Vrsta članstva, određuje iznos zakasnine. */
    private VrstaClana vrsta;

    /**
     * Stvara novog člana s novim id-em i današnjim datumom učlanjenja.
     *
     * @param ime ime (ne smije biti prazno)
     * @param prezime prezime (ne smije biti prazno)
     * @param email e-pošta (mora sadržavati znak @)
     * @param vrsta vrsta članstva (obavezna)
     * @throws NeispravanUnosException ako neki podatak nije ispravan
     */
    public Clan(String ime, String prezime, String email, VrstaClana vrsta) {
        this.id = GENERATOR_ID.sljedeci();
        setIme(ime);
        setPrezime(prezime);
        setEmail(email);
        setVrsta(vrsta);
        this.datumUclanjenja = LocalDate.now();
    }
    /**
     * Konstruktor za rekonstrukciju iz baze (id i datum učlanjenja dolaze iz zapisa).
     *
     * @param id izvorni identifikator iz baze
     * @param ime ime (ne smije biti prazno)
     * @param prezime prezime (ne smije biti prazno)
     * @param email e-pošta (mora sadržavati znak @)
     * @param vrsta vrsta članstva (obavezna)
     * @param datumUclanjenja datum učlanjenja zapisan u bazi (obavezan)
     * @throws NeispravanUnosException ako neki podatak nije ispravan
     */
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
     *
     * @param najveciId najveći id koji već postoji (u bazi ili kopiji)
     */
    public static void uskladiBrojac(int najveciId) {
        GENERATOR_ID.uskladi(najveciId);
    }


    /**
     * Vraća identifikator člana.
     *
     * @return jedinstveni id člana
     */
    public int getId() {
        return id;
    }

    /**
     * Vraća ime člana.
     *
     * @return ime bez razmaka na rubovima
     */
    public String getIme() {
        return ime;
    }

    /**
     * Postavlja ime člana (razmaci na rubovima se uklanjaju).
     *
     * @param ime novo ime
     * @throws NeispravanUnosException ako je ime {@code null} ili prazno
     */
    public void setIme(String ime) {
        if (ime == null || ime.isBlank()) {
            throw new NeispravanUnosException("Ime ne smije biti prazno.");
        }
        this.ime = ime.trim();
    }

    /**
     * Vraća prezime člana.
     *
     * @return prezime bez razmaka na rubovima
     */
    public String getPrezime() {
        return prezime;
    }

    /**
     * Postavlja prezime člana (razmaci na rubovima se uklanjaju).
     *
     * @param prezime novo prezime
     * @throws NeispravanUnosException ako je prezime {@code null} ili prazno
     */
    public void setPrezime(String prezime) {
        if (prezime == null || prezime.isBlank()) {
            throw new NeispravanUnosException("Prezime ne smije biti prazno.");
        }
        this.prezime = prezime.trim();
    }

    /**
     * Vraća e-adresu člana.
     *
     * @return e-pošta bez razmaka na rubovima
     */
    public String getEmail() {
        return email;
    }

    /**
     * Postavlja e-adresu člana (provjerava samo da sadrži znak @; jedinstvenost provjerava servis).
     *
     * @param email nova e-pošta
     * @throws NeispravanUnosException ako je e-pošta {@code null} ili bez znaka @
     */
    public void setEmail(String email) {
        if (email == null || !email.contains("@")) {
            throw new NeispravanUnosException("E-pošta nije ispravna.");
        }
        this.email = email.trim();
    }

    /**
     * Vraća datum učlanjenja.
     *
     * @return datum kad je član registriran
     */
    public LocalDate getDatumUclanjenja() {
        return datumUclanjenja;
    }

    /**
     * Vraća vrstu članstva, od koje ovisi iznos zakasnine.
     *
     * @return vrsta člana
     */
    public VrstaClana getVrsta() {
        return vrsta;
    }

    /**
     * Postavlja vrstu članstva.
     *
     * @param vrsta nova vrsta
     * @throws NeispravanUnosException ako je vrsta {@code null}
     */
    public void setVrsta(VrstaClana vrsta) {
        if (vrsta == null) {
            throw new NeispravanUnosException("Vrsta člana je obavezna.");
        }
        this.vrsta = vrsta;
    }

    /**
     * Vraća ime i prezime za prikaz.
     *
     * @return ime i prezime odvojeni razmakom
     */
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