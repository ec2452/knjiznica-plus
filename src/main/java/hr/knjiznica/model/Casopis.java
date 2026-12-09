package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;

/**
 * Časopis. Posuđuje se 7 dana.
 */
public class Casopis extends Publikacija {

    private static final long serialVersionUID = 1L;
    private int brojIzdanja;
    private int mjesecIzdanja;

    public Casopis(String naslov, int godinaIzdanja, int brojIzdanja, int mjesecIzdanja) {
        super(naslov, godinaIzdanja);
        setBrojIzdanja(brojIzdanja);
        setMjesecIzdanja(mjesecIzdanja);
    }
    /** Konstruktor za rekonstrukciju iz baze (id i dostupnost dolaze iz zapisa). */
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

    public int getBrojIzdanja() {
        return brojIzdanja;
    }

    public void setBrojIzdanja(int brojIzdanja) {
        if (brojIzdanja <= 0) {
            throw new NeispravanUnosException("Broj izdanja mora biti veći od 0.");
        }
        this.brojIzdanja = brojIzdanja;
    }

    public int getMjesecIzdanja() {
        return mjesecIzdanja;
    }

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