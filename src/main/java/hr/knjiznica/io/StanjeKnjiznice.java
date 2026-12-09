package hr.knjiznica.io;

import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.Publikacija;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Presjek cijelog stanja knjižnice u jednom objektu, spreman za serijalizaciju.
 *
 * <p>Sve se sprema JEDNIM pozivom writeObject. Tako Java zapamti da je član u posudbi
 * isti objekt kao član u popisu članova, pa se nakon vraćanja veze između objekata
 * ne udvostručuju.
 *
 * <p><b>Višenitnost:</b> nakon stvaranja se ne mijenja (osim pamćenja sažetka), pa se smije
 * čitati s jedne niti dok druga ne piše.
 *
 * @author Ema Čurla
 * @version 1.0
 */
@SuppressWarnings("serial")
public class StanjeKnjiznice implements Serializable {

    /**
     * Identifikator verzije klase. Zapisuje se u datoteku, a pri čitanju se
     * uspoređuje s onim u klasi. Ako se ne podudaraju, Java baca InvalidClassException.
     */
    private static final long serialVersionUID = 1L;

    /** Trenutak kad je presjek stanja napravljen. */
    private final LocalDateTime nastalo;
    /** Sve publikacije u katalogu. */
    private final List<Publikacija> publikacije;
    /** Svi članovi. */
    private final List<Clan> clanovi;
    /** Sve posudbe (aktivne i vraćene). */
    private final List<Posudba> posudbe;
    /** Redovi čekanja: id publikacije, članovi po redu. */
    private final Map<Integer, List<Clan>> redoviCekanja;

    /**
     * Izvedeni podatak koji se ne sprema (transient). Nakon čitanja iz datoteke
     * je null i ponovno se izračuna kad zatreba.
     */
    private transient String kesiraniSazetak;

    /**
     * Stvara presjek stanja; popisi se kopiraju, pa kasnije izmjene servisa ne mijenjaju presjek.
     *
     * @param publikacije publikacije iz kataloga
     * @param clanovi članovi
     * @param posudbe sve posudbe
     * @param redoviCekanja redovi čekanja (id publikacije, članovi po redu)
     */
    public StanjeKnjiznice(List<Publikacija> publikacije, List<Clan> clanovi,
                           List<Posudba> posudbe, Map<Integer, List<Clan>> redoviCekanja) {
        this.nastalo = LocalDateTime.now();
        this.publikacije = new ArrayList<>(publikacije);
        this.clanovi = new ArrayList<>(clanovi);
        this.posudbe = new ArrayList<>(posudbe);
        this.redoviCekanja = new HashMap<>(redoviCekanja);
    }

    /**
     * Vraća trenutak nastanka presjeka.
     *
     * @return datum i vrijeme
     */
    public LocalDateTime getNastalo() {
        return nastalo;
    }

    /**
     * Vraća publikacije iz presjeka.
     *
     * @return nepromjenjiv popis
     */
    public List<Publikacija> getPublikacije() {
        return List.copyOf(publikacije);
    }

    /**
     * Vraća članove iz presjeka.
     *
     * @return nepromjenjiv popis
     */
    public List<Clan> getClanovi() {
        return List.copyOf(clanovi);
    }

    /**
     * Vraća posudbe iz presjeka.
     *
     * @return nepromjenjiv popis
     */
    public List<Posudba> getPosudbe() {
        return List.copyOf(posudbe);
    }

    /**
     * Vraća redove čekanja iz presjeka.
     *
     * @return nepromjenjiva mapa id publikacije, članovi po redu
     */
    public Map<Integer, List<Clan>> getRedoviCekanja() {
        return Map.copyOf(redoviCekanja);
    }

    /**
     * Kratak opis stanja; računa se jednom pa se pamti u transient polju.
     *
     * @return tekst oblika "N publikacija, N članova, N posudbi..."
     */
    public String sazetak() {
        if (kesiraniSazetak == null) {
            long aktivne = posudbe.stream().filter(p -> !p.isVracena()).count();
            kesiraniSazetak = String.format("%d publikacija, %d članova, %d posudbi (%d aktivnih), %d redova čekanja",
                    publikacije.size(), clanovi.size(), posudbe.size(), aktivne, redoviCekanja.size());
        }
        return kesiraniSazetak;
    }

    /**
     * Samo za provjeru: je li privremeno polje trenutno popunjeno.
     *
     * @return {@code true} ako je sažetak već izračunat
     */
    public boolean jeSazetakIzracunat() {
        return kesiraniSazetak != null;
    }
}