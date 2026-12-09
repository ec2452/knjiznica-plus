package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;

/**
 * Časopis. Posuđuje se 7 dana.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class Casopis extends Publikacija {

    /** Oznaka verzije serijaliziranog oblika; mijenja se kad se klasa promijeni nekompatibilno. */
    private static final long serialVersionUID = 1L;
    /** Redni broj izdanja (veći od 0). */
    private int brojIzdanja;
    /** Mjesec izdanja (1 do 12). */
    private int mjesecIzdanja;

    /**
     * Stvara novi časopis (dostupan, s novim id-em).
     *
     * @param naslov naslov (ne smije biti prazan)
     * @param godinaIzdanja godina izdanja, od 1000 do tekuće godine
     * @param brojIzdanja redni broj izdanja, veći od 0
     * @param mjesecIzdanja mjesec izdanja, od 1 do 12
     * @throws NeispravanUnosException ako neki podatak nije ispravan
     */
    public Casopis(String naslov, int godinaIzdanja, int brojIzdanja, int mjesecIzdanja) {
        super(naslov, godinaIzdanja);
        setBrojIzdanja(brojIzdanja);
        setMjesecIzdanja(mjesecIzdanja);
    }
    /**
     * Konstruktor za rekonstrukciju iz baze (id i dostupnost dolaze iz zapisa).
     *
     * @param id izvorni identifikator iz baze
     * @param naslov naslov (ne smije biti prazan)
     * @param godinaIzdanja godina izdanja, od 1000 do tekuće godine
     * @param brojIzdanja redni broj izdanja, veći od 0
     * @param mjesecIzdanja mjesec izdanja, od 1 do 12
     * @param dostupna {@code true} ako časopis nije posuđen
     * @throws NeispravanUnosException ako neki podatak nije ispravan
     */
    public Casopis(int id, String naslov, int godinaIzdanja, int brojIzdanja,
                   int mjesecIzdanja, boolean dostupna) {
        super(id, naslov, godinaIzdanja, dostupna);
        setBrojIzdanja(brojIzdanja);
        setMjesecIzdanja(mjesecIzdanja);
    }

    @Override
    public int maksimalniDaniPosudbe() {
        return 7;
    }

    /**
     * Vraća redni broj izdanja.
     *
     * @return broj izdanja (veći od 0)
     */
    public int getBrojIzdanja() {
        return brojIzdanja;
    }

    /**
     * Postavlja redni broj izdanja.
     *
     * @param brojIzdanja novi broj izdanja
     * @throws NeispravanUnosException ako broj nije veći od 0
     */
    public void setBrojIzdanja(int brojIzdanja) {
        if (brojIzdanja <= 0) {
            throw new NeispravanUnosException("Broj izdanja mora biti veći od 0.");
        }
        this.brojIzdanja = brojIzdanja;
    }

    /**
     * Vraća mjesec izdanja.
     *
     * @return mjesec od 1 do 12
     */
    public int getMjesecIzdanja() {
        return mjesecIzdanja;
    }

    /**
     * Postavlja mjesec izdanja.
     *
     * @param mjesecIzdanja novi mjesec, od 1 do 12
     * @throws NeispravanUnosException ako mjesec nije između 1 i 12
     */
    public void setMjesecIzdanja(int mjesecIzdanja) {
        if (mjesecIzdanja < 1 || mjesecIzdanja > 12) {
            throw new NeispravanUnosException("Mjesec mora biti između 1 i 12.");
        }
        this.mjesecIzdanja = mjesecIzdanja;
    }

    @Override
    public String toString() {
        return super.toString() + String.format(
                " broj=%d, mjesec=%d", brojIzdanja, mjesecIzdanja);
    }
}