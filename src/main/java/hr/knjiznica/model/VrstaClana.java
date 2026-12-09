package hr.knjiznica.model;
import hr.knjiznica.exception.*;
/**
 * Vrsta člana knjižnice. Svaka vrsta određuje cijenu zakasnine po danu.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public enum VrstaClana {
    /** Student: zakasnina 0,05 EUR po danu. */
    STUDENT("Student", 0.05),
    /** Umirovljenik: zakasnina 0,05 EUR po danu. */
    UMIROVLJENIK("Umirovljenik", 0.05),
    /** Redovni član: zakasnina 0,10 EUR po danu. */
    REDOVNI("Redovni član", 0.10);

    private final String naziv;
    private final double zakasninaPoDanu;

    VrstaClana(String naziv, double zakasninaPoDanu) {
        this.naziv = naziv;
        this.zakasninaPoDanu = zakasninaPoDanu;
    }

    /**
     * Vraća naziv za prikaz korisniku.
     *
     * @return naziv, npr. "Redovni član"
     */
    public String getNaziv() {
        return naziv;
    }

    /**
     * Vraća dnevni iznos zakasnine za tu vrstu članstva.
     *
     * @return iznos u eurima po danu kašnjenja
     */
    public double getZakasninaPoDanu() {
        return zakasninaPoDanu;
    }

    @Override
    public String toString() {
        return naziv;
    }
}