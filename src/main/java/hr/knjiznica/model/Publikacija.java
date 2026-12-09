package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PublikacijaNedostupnaException;
import java.io.Serializable;

import java.time.Year;

/**
 * Zajednička osnova za sve što knjižnica posuđuje (knjiga, časopis, DVD).
 * Apstraktna je jer "općenita publikacija" ne postoji.
 */
public abstract class Publikacija implements Zaduzivo, Comparable<Publikacija>, Serializable {

    private static final long serialVersionUID = 1L;

    private static int brojac = 1;

    private final int id;
    private String naslov;
    private int godinaIzdanja;
    private boolean dostupna;

    protected Publikacija(String naslov, int godinaIzdanja) {
        this.id = brojac++;
        setNaslov(naslov);
        setGodinaIzdanja(godinaIzdanja);
        this.dostupna = true;
    }

    /**
     * Konstruktor za rekonstrukciju objekta iz baze: id i dostupnost dolaze iz zapisa.
     * Brojač id-eva se podiže iznad vraćenog id-a, da novi objekti ne dobiju zauzet id.
     */
    protected Publikacija(int id, String naslov, int godinaIzdanja, boolean dostupna) {
        this.id = id;
        setNaslov(naslov);
        setGodinaIzdanja(godinaIzdanja);
        this.dostupna = dostupna;
        uskladiBrojac(id);
    }

    /**
     * Statička polja se ne serijaliziraju, pa se nakon vraćanja sigurnosne kopije
     * brojač mora podići iznad najvećeg vraćenog id-a. Niži broj ga nikad ne smanjuje.
     */
    public static void uskladiBrojac(int najveciId) {
        brojac = Math.max(brojac, najveciId + 1);
    }

    /**
     * Svaka vrsta publikacije sama određuje koliko dana se smije posuditi.
     *
     * @return maksimalan broj dana posudbe
     */
    public abstract int maksimalniDaniPosudbe();

    @Override
    public void posudi() throws PublikacijaNedostupnaException {
        if (!dostupna) {
            throw new PublikacijaNedostupnaException(
                    "Publikacija '" + naslov + "' nije dostupna.");
        }
        dostupna = false;
    }

    @Override
    public void vrati() {
        if (dostupna) {
            throw new IllegalStateException("Publikacija '" + naslov + "' nije posuđena.");
        }
        dostupna = true;
    }

    @Override
    public boolean isDostupna() {
        return dostupna;
    }

    public int getId() {
        return id;
    }

    public String getNaslov() {
        return naslov;
    }

    public final void setNaslov(String naslov) {
        if (naslov == null || naslov.isBlank()) {
            throw new NeispravanUnosException("Naslov ne smije biti prazan.");
        }
        this.naslov = naslov.trim();
    }

    public int getGodinaIzdanja() {
        return godinaIzdanja;
    }

    public final void setGodinaIzdanja(int godinaIzdanja) {
        int trenutna = Year.now().getValue();
        if (godinaIzdanja < 1000 || godinaIzdanja > trenutna) {
            throw new NeispravanUnosException(
                    "Godina izdanja mora biti između 1000 i " + trenutna + ".");
        }
        this.godinaIzdanja = godinaIzdanja;
    }

    @Override
    public int compareTo(Publikacija druga) {
        return this.naslov.compareToIgnoreCase(druga.naslov);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Publikacija that = (Publikacija) o;
        return id == that.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        return String.format("%s [id=%d, naslov='%s', godina=%d, dostupna=%s]",
                getClass().getSimpleName(), id, naslov, godinaIzdanja, dostupna);
    }
}