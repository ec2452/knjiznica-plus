package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PublikacijaNedostupnaException;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Jedna posudba: povezuje člana i publikaciju te računa kašnjenje i zakasninu.
 */
public class Posudba implements Serializable {

    private static final long serialVersionUID = 1L;
    private static int brojac = 1;

    private final int id;
    private final Publikacija publikacija;
    private final Clan clan;
    private final LocalDate datumPosudbe;
    private final LocalDate rok;
    private LocalDate datumVracanja; // null dok publikacija nije vraćena

    public Posudba(Publikacija publikacija, Clan clan)
            throws PublikacijaNedostupnaException {
        this(publikacija, clan, LocalDate.now());
    }

    /**
     * Konstruktor s datumom (koristan za testiranje kašnjenja).
     *
     * @throws PublikacijaNedostupnaException ako je publikacija već posuđena
     */
    public Posudba(Publikacija publikacija, Clan clan, LocalDate datumPosudbe)
            throws PublikacijaNedostupnaException {
        if (publikacija == null || clan == null || datumPosudbe == null) {
            throw new NeispravanUnosException("Publikacija, član i datum su obavezni.");
        }
        publikacija.posudi(); // baca iznimku ako je već posuđena
        this.id = brojac++;
        this.publikacija = publikacija;
        this.clan = clan;
        this.datumPosudbe = datumPosudbe;
        this.rok = datumPosudbe.plusDays(publikacija.maksimalniDaniPosudbe());
    }
    /**
     * Konstruktor za rekonstrukciju iz baze. Ne poziva publikacija.posudi(), jer je
     * stanje publikacije već zapisano u bazi.
     */
    public Posudba(int id, Publikacija publikacija, Clan clan, LocalDate datumPosudbe,
                   LocalDate rok, LocalDate datumVracanja) {
        if (publikacija == null || clan == null || datumPosudbe == null || rok == null) {
            throw new NeispravanUnosException("Publikacija, član, datum posudbe i rok su obavezni.");
        }
        this.id = id;
        this.publikacija = publikacija;
        this.clan = clan;
        this.datumPosudbe = datumPosudbe;
        this.rok = rok;
        this.datumVracanja = datumVracanja;
        uskladiBrojac(id);
    }

    /**
     * Statička polja se ne serijaliziraju, pa se nakon vraćanja sigurnosne kopije
     * brojač mora podići iznad najvećeg vraćenog id-a. Niži broj ga nikad ne smanjuje.
     */
    public static void uskladiBrojac(int najveciId) {
        brojac = Math.max(brojac, najveciId + 1);
    }

    public void vrati() {
        vrati(LocalDate.now());
    }

    public void vrati(LocalDate datum) {
        if (datumVracanja != null) {
            throw new IllegalStateException("Posudba je već vraćena.");
        }
        publikacija.vrati();
        this.datumVracanja = datum;
    }

    public boolean isVracena() {
        return datumVracanja != null;
    }

    /**
     * @return broj dana kašnjenja (0 ako nije kasnila)
     */
    public int brojDanaKasnjenja() {
        LocalDate kraj = (datumVracanja != null) ? datumVracanja : LocalDate.now();
        long dani = ChronoUnit.DAYS.between(rok, kraj);
        return (int) Math.max(0, dani);
    }

    /**
     * @return iznos zakasnine prema vrsti člana
     */
    public double iznosZakasnine() {
        return brojDanaKasnjenja() * clan.getVrsta().getZakasninaPoDanu();
    }

    public int getId() {
        return id;
    }

    public Publikacija getPublikacija() {
        return publikacija;
    }

    public Clan getClan() {
        return clan;
    }

    public LocalDate getDatumPosudbe() {
        return datumPosudbe;
    }

    public LocalDate getRok() {
        return rok;
    }

    public LocalDate getDatumVracanja() {
        return datumVracanja;
    }

    @Override
    public String toString() {
        return String.format("Posudba [id=%d, '%s' -> %s, posuđeno=%s, rok=%s, vraćeno=%s]",
                id, publikacija.getNaslov(), clan.getPunoIme(),
                datumPosudbe, rok, datumVracanja == null ? "nije" : datumVracanja);
    }
}