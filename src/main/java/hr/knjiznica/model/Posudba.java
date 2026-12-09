package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.util.GeneratorId;
import hr.knjiznica.exception.PublikacijaNedostupnaException;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Jedna posudba: povezuje člana i publikaciju te računa kašnjenje i zakasninu.
 *
 * <p><b>Višenitnost:</b> nije sigurna za istodobni pristup: stanje (rok, datum vraćanja) mijenja se bez sinkronizacije,
 * pa pristup iz više niti mora štititi pozivatelj; {@code PosudbaServis} to radi svojom bravom.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class Posudba implements Serializable {

    /** Oznaka verzije serijaliziranog oblika; mijenja se kad se klasa promijeni nekompatibilno. */
    private static final long serialVersionUID = 1L;
    private static final GeneratorId GENERATOR_ID = new GeneratorId();

    /** Koliko puta se jedna posudba smije produljiti. */
    public static final int MAX_PRODULJENJA = 2;

    /** Jedinstveni identifikator posudbe. */
    private final int id;
    /** Posuđena publikacija. */
    private final Publikacija publikacija;
    /** Član koji je posudio. */
    private final Clan clan;
    /** Datum početka posudbe. */
    private final LocalDate datumPosudbe;
    /** Rok vraćanja; mijenja se samo produljenjem. */
    private LocalDate rok;           // mijenja se samo produljenjem
    /** Datum vraćanja; {@code null} dok publikacija nije vraćena. */
    private LocalDate datumVracanja; // null dok publikacija nije vraćena

    /**
     * Stvara posudbu koja počinje danas.
     *
     * @param publikacija publikacija koja se posuđuje (obavezna)
     * @param clan član koji posuđuje (obavezan)
     * @throws PublikacijaNedostupnaException ako je publikacija već posuđena
     * @throws NeispravanUnosException ako je publikacija ili član {@code null}
     */
    public Posudba(Publikacija publikacija, Clan clan)
            throws PublikacijaNedostupnaException {
        this(publikacija, clan, LocalDate.now());
    }

    /**
     * Konstruktor s datumom (koristan za testiranje kašnjenja).
     *
     * @param publikacija publikacija koja se posuđuje (obavezna)
     * @param clan član koji posuđuje (obavezan)
     * @param datumPosudbe datum početka posudbe; rok je taj datum plus trajanje posudbe vrste publikacije
     * @throws PublikacijaNedostupnaException ako je publikacija već posuđena
     * @throws NeispravanUnosException ako je neki argument {@code null}
     */
    public Posudba(Publikacija publikacija, Clan clan, LocalDate datumPosudbe)
            throws PublikacijaNedostupnaException {
        if (publikacija == null || clan == null || datumPosudbe == null) {
            throw new NeispravanUnosException("Publikacija, član i datum su obavezni.");
        }
        publikacija.posudi(); // baca iznimku ako je već posuđena
        this.id = GENERATOR_ID.sljedeci();
        this.publikacija = publikacija;
        this.clan = clan;
        this.datumPosudbe = datumPosudbe;
        this.rok = datumPosudbe.plusDays(publikacija.maksimalniDaniPosudbe());
    }
    /**
     * Konstruktor za rekonstrukciju iz baze. Ne poziva publikacija.posudi(), jer je
     * stanje publikacije već zapisano u bazi.
     *
     * @param id izvorni identifikator iz baze
     * @param publikacija posuđena publikacija (obavezna)
     * @param clan član koji je posudio (obavezan)
     * @param datumPosudbe datum početka posudbe (obavezan)
     * @param rok trenutni rok vraćanja, uključujući eventualna produljenja (obavezan)
     * @param datumVracanja datum vraćanja ili {@code null} ako publikacija još nije vraćena
     * @throws NeispravanUnosException ako je publikacija, član, datum posudbe ili rok {@code null}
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
     *
     * @param najveciId najveći id koji već postoji (u bazi ili kopiji)
     */
    public static void uskladiBrojac(int najveciId) {
        GENERATOR_ID.uskladi(najveciId);
    }

    /**
     * Vraća publikaciju s današnjim datumom.
     *
     * @throws IllegalStateException ako je posudba već vraćena
     */
    public void vrati() {
        vrati(LocalDate.now());
    }

    /**
     * Vraća publikaciju i bilježi datum vraćanja (od njega se računa kašnjenje).
     *
     * @param datum datum vraćanja
     * @throws IllegalStateException ako je posudba već vraćena
     */
    public void vrati(LocalDate datum) {
        if (datumVracanja != null) {
            throw new IllegalStateException("Posudba je već vraćena.");
        }
        publikacija.vrati();
        this.datumVracanja = datum;
    }

    /**
     * Produljuje rok za onoliko dana koliko traje osnovna posudba te vrste publikacije
     * (knjiga 21 dan, časopis 7, DVD 3). Pravila (kasni li posudba, ima li reda čekanja)
     * provjerava {@code PosudbaServis}; ovdje se čuva samo dosljednost samog objekta.
     *
     * @throws IllegalStateException ako je posudba već vraćena ili je dosegnut najveći broj produljenja
     */
    public void produlji() {
        if (isVracena()) {
            throw new IllegalStateException("Vraćena posudba se ne može produljiti.");
        }
        if (brojProduljenja() >= MAX_PRODULJENJA) {
            throw new IllegalStateException("Posudba je već produljena najveći dopušteni broj puta.");
        }
        rok = rok.plusDays(publikacija.maksimalniDaniPosudbe());
    }

    /**
     * Broj dosadašnjih produljenja. Izvodi se iz razmaka između datuma posudbe i roka, pa
     * nije potreban poseban stupac u bazi: rok se ionako sprema.
     *
     * @return broj dosadašnjih produljenja, od 0 do {@link #MAX_PRODULJENJA}
     */
    public int brojProduljenja() {
        long osnovno = publikacija.maksimalniDaniPosudbe();
        long ukupno = ChronoUnit.DAYS.between(datumPosudbe, rok);
        return (int) Math.max(0, ukupno / osnovno - 1);
    }

    /**
     * Provjerava je li publikacija vraćena.
     *
     * @return {@code true} ako je datum vraćanja zabilježen
     */
    public boolean isVracena() {
        return datumVracanja != null;
    }

    /**
     * Računa koliko dana posudba kasni: do datuma vraćanja ili, ako još nije vraćena, do danas.
     *
     * @return broj dana nakon roka, 0 ako ne kasni (ili je vraćena na dan roka ili prije)
     */
    public int brojDanaKasnjenja() {
        LocalDate kraj = (datumVracanja != null) ? datumVracanja : LocalDate.now();
        long dani = ChronoUnit.DAYS.between(rok, kraj);
        return (int) Math.max(0, dani);
    }

    /**
     * Računa zakasninu: dani kašnjenja puta dnevni iznos za vrstu člana.
     *
     * @return iznos zakasnine u eurima, 0 ako ne kasni
     */
    public double iznosZakasnine() {
        return brojDanaKasnjenja() * clan.getVrsta().getZakasninaPoDanu();
    }

    /**
     * Vraća identifikator posudbe.
     *
     * @return jedinstveni id posudbe
     */
    public int getId() {
        return id;
    }

    /**
     * Vraća posuđenu publikaciju.
     *
     * @return publikacija (nikad {@code null})
     */
    public Publikacija getPublikacija() {
        return publikacija;
    }

    /**
     * Vraća člana koji je posudio.
     *
     * @return član (nikad {@code null})
     */
    public Clan getClan() {
        return clan;
    }

    /**
     * Vraća datum početka posudbe.
     *
     * @return datum posudbe
     */
    public LocalDate getDatumPosudbe() {
        return datumPosudbe;
    }

    /**
     * Vraća trenutni rok vraćanja (uključuje produljenja).
     *
     * @return rok vraćanja
     */
    public LocalDate getRok() {
        return rok;
    }

    /**
     * Vraća datum vraćanja.
     *
     * @return datum vraćanja ili {@code null} ako publikacija još nije vraćena
     */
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