package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PublikacijaNedostupnaException;
import hr.knjiznica.util.GeneratorId;
import java.io.Serializable;

import java.time.Year;

/**
 * Zajednička osnova za sve što knjižnica posuđuje (knjiga, časopis, DVD).
 * Apstraktna je jer "općenita publikacija" ne postoji.
 *
 * <p>Hijerarhija je <b>zapečaćena</b> ({@code sealed}): dopuštene podklase su samo {@link Knjiga},
 * {@link Casopis} i {@link DVD}. Zato {@code switch} s uzorcima nad {@code Publikacija} ne treba
 * {@code default} granu, a ako se doda nova vrsta, kod koji je ne obrađuje ne prevodi se.
 *
 * <p><b>Višenitnost:</b> nije sigurna za istodobni pristup: stanje (osobito dostupnost) mijenja se bez sinkronizacije.
 * Posuđivanje i vraćanje zato uvijek ide kroz {@code PosudbaServis}, koji ih štiti bravom.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public abstract sealed class Publikacija  implements Zaduzivo, Comparable<Publikacija>, Serializable permits Knjiga, Casopis, DVD {

    private static final long serialVersionUID = 1L;

    /** Zajednički generator id-eva za sve vrste publikacija (višenitno siguran). */
    private static final GeneratorId GENERATOR_ID = new GeneratorId();

    /** Jedinstveni identifikator publikacije. */
    private final int id;
    /** Naslov (nikad prazan). */
    private String naslov;
    /** Godina izdanja (od 1000 do tekuće). */
    private int godinaIzdanja;
    /** {@code true} dok publikacija nije posuđena. */
    private boolean dostupna;

    /**
     * Stvara publikaciju s novim id-em; na početku je dostupna.
     *
     * @param naslov naslov (ne smije biti prazan)
     * @param godinaIzdanja godina izdanja, od 1000 do tekuće godine
     * @throws NeispravanUnosException ako naslov ili godina nisu ispravni
     */
    protected Publikacija(String naslov, int godinaIzdanja) {
        this.id = GENERATOR_ID.sljedeci();
        setNaslov(naslov);
        setGodinaIzdanja(godinaIzdanja);
        this.dostupna = true;
    }

    /**
     * Konstruktor za rekonstrukciju objekta iz baze: id i dostupnost dolaze iz zapisa.
     * Brojač id-eva se podiže iznad vraćenog id-a, da novi objekti ne dobiju zauzet id.
     *
     * @param id izvorni identifikator iz baze
     * @param naslov naslov (ne smije biti prazan)
     * @param godinaIzdanja godina izdanja, od 1000 do tekuće godine
     * @param dostupna {@code true} ako publikacija nije posuđena
     * @throws NeispravanUnosException ako naslov ili godina nisu ispravni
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
     *
     * @param najveciId najveći id koji već postoji (u bazi ili kopiji)
     */
    public static void uskladiBrojac(int najveciId) {
        GENERATOR_ID.uskladi(najveciId);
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

    /**
     * Označava da je publikacija vraćena i da je opet dostupna.
     *
     * @throws IllegalStateException ako publikacija nije bila posuđena
     */
    @Override
    public void vrati() {
        if (dostupna) {
            throw new IllegalStateException("Publikacija '" + naslov + "' nije posuđena.");
        }
        dostupna = true;
    }

    /**
     * Provjerava je li publikacija slobodna za posudbu.
     *
     * @return {@code true} ako nije posuđena
     */
    @Override
    public boolean isDostupna() {
        return dostupna;
    }

    /**
     * Vraća identifikator publikacije.
     *
     * @return jedinstveni id
     */
    public int getId() {
        return id;
    }

    /**
     * Vraća naslov.
     *
     * @return naslov bez razmaka na rubovima
     */
    public String getNaslov() {
        return naslov;
    }

    /**
     * Postavlja naslov (razmaci na rubovima se uklanjaju).
     *
     * @param naslov novi naslov
     * @throws NeispravanUnosException ako je naslov {@code null} ili prazan
     */
    public final void setNaslov(String naslov) {
        if (naslov == null || naslov.isBlank()) {
            throw new NeispravanUnosException("Naslov ne smije biti prazan.");
        }
        this.naslov = naslov.trim();
    }

    /**
     * Vraća godinu izdanja.
     *
     * @return godina izdanja
     */
    public int getGodinaIzdanja() {
        return godinaIzdanja;
    }

    /**
     * Postavlja godinu izdanja.
     *
     * @param godinaIzdanja nova godina, od 1000 do tekuće godine
     * @throws NeispravanUnosException ako je godina izvan tog raspona
     */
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