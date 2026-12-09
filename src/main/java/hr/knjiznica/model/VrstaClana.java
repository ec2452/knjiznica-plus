package hr.knjiznica.model;
import hr.knjiznica.exception.*;
/**
 * Vrsta člana knjižnice. Svaka vrsta određuje cijenu zakasnine po danu.
 */
public enum VrstaClana {
    STUDENT("Student", 0.05),
    UMIROVLJENIK("Umirovljenik", 0.05),
    REDOVNI("Redovni član", 0.10);

    private final String naziv;
    private final double zakasninaPoDanu;

    VrstaClana(String naziv, double zakasninaPoDanu) {
        this.naziv = naziv;
        this.zakasninaPoDanu = zakasninaPoDanu;
    }

    public String getNaziv() {
        return naziv;
    }

    public double getZakasninaPoDanu() {
        return zakasninaPoDanu;
    }

    @Override
    public String toString() {
        return naziv;
    }
}