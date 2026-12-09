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
 */
public class StanjeKnjiznice implements Serializable {

    /**
     * Identifikator verzije klase. Zapisuje se u datoteku, a pri čitanju se
     * uspoređuje s onim u klasi. Ako se ne podudaraju, Java baca InvalidClassException.
     */
    private static final long serialVersionUID = 1L;

    private final LocalDateTime nastalo;
    private final List<Publikacija> publikacije;
    private final List<Clan> clanovi;
    private final List<Posudba> posudbe;
    private final Map<Integer, List<Clan>> redoviCekanja;

    /**
     * Izvedeni podatak koji se ne sprema (transient). Nakon čitanja iz datoteke
     * je null i ponovno se izračuna kad zatreba.
     */
    private transient String kesiraniSazetak;

    public StanjeKnjiznice(List<Publikacija> publikacije, List<Clan> clanovi,
                           List<Posudba> posudbe, Map<Integer, List<Clan>> redoviCekanja) {
        this.nastalo = LocalDateTime.now();
        this.publikacije = new ArrayList<>(publikacije);
        this.clanovi = new ArrayList<>(clanovi);
        this.posudbe = new ArrayList<>(posudbe);
        this.redoviCekanja = new HashMap<>(redoviCekanja);
    }

    public LocalDateTime getNastalo() {
        return nastalo;
    }

    public List<Publikacija> getPublikacije() {
        return List.copyOf(publikacije);
    }

    public List<Clan> getClanovi() {
        return List.copyOf(clanovi);
    }

    public List<Posudba> getPosudbe() {
        return List.copyOf(posudbe);
    }

    public Map<Integer, List<Clan>> getRedoviCekanja() {
        return Map.copyOf(redoviCekanja);
    }

    /** Kratak opis stanja; računa se jednom pa se pamti u transient polju. */
    public String sazetak() {
        if (kesiraniSazetak == null) {
            long aktivne = posudbe.stream().filter(p -> !p.isVracena()).count();
            kesiraniSazetak = String.format("%d publikacija, %d članova, %d posudbi (%d aktivnih), %d redova čekanja",
                    publikacije.size(), clanovi.size(), posudbe.size(), aktivne, redoviCekanja.size());
        }
        return kesiraniSazetak;
    }

    /** Samo za provjeru: je li privremeno polje trenutno popunjeno. */
    public boolean jeSazetakIzracunat() {
        return kesiraniSazetak != null;
    }
}