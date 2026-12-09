package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;

/**
 * DVD. Posuđuje se najkraće (3 dana).
 */
public class DVD extends Publikacija {

    private static final long serialVersionUID = 1L;
    private int trajanjeMinuta;
    private String redatelj;

    public DVD(String naslov, int godinaIzdanja, int trajanjeMinuta, String redatelj) {
        super(naslov, godinaIzdanja);
        setTrajanjeMinuta(trajanjeMinuta);
        setRedatelj(redatelj);
    }
    /** Konstruktor za rekonstrukciju iz baze (id i dostupnost dolaze iz zapisa). */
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

    public int getTrajanjeMinuta() {
        return trajanjeMinuta;
    }

    public void setTrajanjeMinuta(int trajanjeMinuta) {
        if (trajanjeMinuta <= 0) {
            throw new NeispravanUnosException("Trajanje mora biti veće od 0.");
        }
        this.trajanjeMinuta = trajanjeMinuta;
    }

    public String getRedatelj() {
        return redatelj;
    }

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