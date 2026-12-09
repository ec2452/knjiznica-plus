package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;

/**
 * Knjiga. Najdulje se posuđuje (21 dan).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class Knjiga extends Publikacija {

    /** Oznaka verzije serijaliziranog oblika; mijenja se kad se klasa promijeni nekompatibilno. */
    private static final long serialVersionUID = 1L;
    /** Autor knjige (nikad prazan). */
    private String autor;
    /** ISBN knjige (nikad prazan; u bazi jedinstven). */
    private String isbn;
    /** Broj stranica (veći od 0). */
    private int brojStranica;
    /** Žanr knjige. */
    private String zanr;

    /**
     * Stvara novu knjigu (dostupnu, s novim id-em).
     *
     * @param naslov naslov (ne smije biti prazan)
     * @param godinaIzdanja godina izdanja, od 1000 do tekuće godine
     * @param autor autor (ne smije biti prazan)
     * @param isbn ISBN (ne smije biti prazan; jedinstvenost provjerava katalog)
     * @param brojStranica broj stranica, veći od 0
     * @param zanr žanr
     * @throws NeispravanUnosException ako neki podatak nije ispravan
     */
    public Knjiga(String naslov, int godinaIzdanja, String autor,
                  String isbn, int brojStranica, String zanr) {
        super(naslov, godinaIzdanja);
        setAutor(autor);
        setIsbn(isbn);
        setBrojStranica(brojStranica);
        setZanr(zanr);
    }
    /**
     * Konstruktor za rekonstrukciju iz baze (id i dostupnost dolaze iz zapisa).
     *
     * @param id izvorni identifikator iz baze
     * @param naslov naslov (ne smije biti prazan)
     * @param godinaIzdanja godina izdanja, od 1000 do tekuće godine
     * @param autor autor (ne smije biti prazan)
     * @param isbn ISBN (ne smije biti prazan)
     * @param brojStranica broj stranica, veći od 0
     * @param zanr žanr
     * @param dostupna {@code true} ako knjiga nije posuđena
     * @throws NeispravanUnosException ako neki podatak nije ispravan
     */
    public Knjiga(int id, String naslov, int godinaIzdanja, String autor, String isbn,
                  int brojStranica, String zanr, boolean dostupna) {
        super(id, naslov, godinaIzdanja, dostupna);
        setAutor(autor);
        setIsbn(isbn);
        setBrojStranica(brojStranica);
        setZanr(zanr);
    }

    @Override
    public int maksimalniDaniPosudbe() {
        return 21;
    }

    /**
     * Vraća autora knjige.
     *
     * @return autor
     */
    public String getAutor() {
        return autor;
    }

    /**
     * Postavlja autora.
     *
     * @param autor novi autor
     * @throws NeispravanUnosException ako je autor {@code null} ili prazan
     */
    public void setAutor(String autor) {
        if (autor == null || autor.isBlank()) {
            throw new NeispravanUnosException("Autor ne smije biti prazan.");
        }
        this.autor = autor.trim();
    }

    /**
     * Vraća ISBN knjige.
     *
     * @return ISBN
     */
    public String getIsbn() {
        return isbn;
    }

    /**
     * Postavlja ISBN.
     *
     * @param isbn novi ISBN
     * @throws NeispravanUnosException ako je ISBN {@code null} ili prazan
     */
    public void setIsbn(String isbn) {
        if (isbn == null || isbn.isBlank()) {
            throw new NeispravanUnosException("ISBN ne smije biti prazan.");
        }
        this.isbn = isbn.trim();
    }

    /**
     * Vraća broj stranica.
     *
     * @return broj stranica (veći od 0)
     */
    public int getBrojStranica() {
        return brojStranica;
    }

    /**
     * Postavlja broj stranica.
     *
     * @param brojStranica novi broj stranica
     * @throws NeispravanUnosException ako broj nije veći od 0
     */
    public void setBrojStranica(int brojStranica) {
        if (brojStranica <= 0) {
            throw new NeispravanUnosException("Broj stranica mora biti veći od 0.");
        }
        this.brojStranica = brojStranica;
    }

    /**
     * Vraća žanr knjige.
     *
     * @return žanr
     */
    public String getZanr() {
        return zanr;
    }

    /**
     * Postavlja žanr.
     *
     * @param zanr novi žanr
     */
    public void setZanr(String zanr) {
        this.zanr = (zanr == null || zanr.isBlank()) ? "Nepoznato" : zanr.trim();
    }

    @Override
    public String toString() {
        return super.toString() + String.format(
                " autor='%s', isbn=%s, stranica=%d, žanr=%s",
                autor, isbn, brojStranica, zanr);
    }
}