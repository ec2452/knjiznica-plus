package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;

/**
 * DVD. Posuđuje se najkraće (3 dana).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class DVD extends Publikacija {

    /** Oznaka verzije serijaliziranog oblika; mijenja se kad se klasa promijeni nekompatibilno. */
    private static final long serialVersionUID = 1L;
    /** Trajanje filma u minutama (veće od 0). */
    private int trajanjeMinuta;
    /** Redatelj (nikad prazan). */
    private String redatelj;

    /**
     * Stvara novi DVD (dostupan, s novim id-em).
     *
     * @param naslov naslov (ne smije biti prazan)
     * @param godinaIzdanja godina izdanja, od 1000 do tekuće godine
     * @param trajanjeMinuta trajanje u minutama, veće od 0
     * @param redatelj redatelj (ne smije biti prazan)
     * @throws NeispravanUnosException ako neki podatak nije ispravan
     */
    public DVD(String naslov, int godinaIzdanja, int trajanjeMinuta, String redatelj) {
        super(naslov, godinaIzdanja);
        setTrajanjeMinuta(trajanjeMinuta);
        setRedatelj(redatelj);
    }
    /**
     * Konstruktor za rekonstrukciju iz baze (id i dostupnost dolaze iz zapisa).
     *
     * @param id izvorni identifikator iz baze
     * @param naslov naslov (ne smije biti prazan)
     * @param godinaIzdanja godina izdanja, od 1000 do tekuće godine
     * @param trajanjeMinuta trajanje u minutama, veće od 0
     * @param redatelj redatelj (ne smije biti prazan)
     * @param dostupna {@code true} ako DVD nije posuđen
     * @throws NeispravanUnosException ako neki podatak nije ispravan
     */
    public DVD(int id, String naslov, int godinaIzdanja, int trajanjeMinuta,
               String redatelj, boolean dostupna) {
        super(id, naslov, godinaIzdanja, dostupna);
        setTrajanjeMinuta(trajanjeMinuta);
        setRedatelj(redatelj);
    }

    @Override
    public int maksimalniDaniPosudbe() {
        return 3;
    }

    /**
     * Vraća trajanje filma.
     *
     * @return trajanje u minutama (veće od 0)
     */
    public int getTrajanjeMinuta() {
        return trajanjeMinuta;
    }

    /**
     * Postavlja trajanje filma.
     *
     * @param trajanjeMinuta novo trajanje u minutama
     * @throws NeispravanUnosException ako trajanje nije veće od 0
     */
    public void setTrajanjeMinuta(int trajanjeMinuta) {
        if (trajanjeMinuta <= 0) {
            throw new NeispravanUnosException("Trajanje mora biti veće od 0.");
        }
        this.trajanjeMinuta = trajanjeMinuta;
    }

    /**
     * Vraća redatelja.
     *
     * @return redatelj
     */
    public String getRedatelj() {
        return redatelj;
    }

    /**
     * Postavlja redatelja.
     *
     * @param redatelj novi redatelj
     * @throws NeispravanUnosException ako je redatelj {@code null} ili prazan
     */
    public void setRedatelj(String redatelj) {
        if (redatelj == null || redatelj.isBlank()) {
            throw new NeispravanUnosException("Redatelj ne smije biti prazan.");
        }
        this.redatelj = redatelj.trim();
    }

    @Override
    public String toString() {
        return super.toString() + String.format(
                " trajanje=%d min, redatelj='%s'", trajanjeMinuta, redatelj);
    }
}