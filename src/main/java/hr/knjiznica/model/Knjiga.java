package hr.knjiznica.model;

import hr.knjiznica.exception.NeispravanUnosException;

/**
 * Knjiga. Najdulje se posuđuje (21 dan).
 */
public class Knjiga extends Publikacija {

    private static final long serialVersionUID = 1L;
    private String autor;
    private String isbn;
    private int brojStranica;
    private String zanr;

    public Knjiga(String naslov, int godinaIzdanja, String autor,
                  String isbn, int brojStranica, String zanr) {
        super(naslov, godinaIzdanja);
        setAutor(autor);
        setIsbn(isbn);
        setBrojStranica(brojStranica);
        setZanr(zanr);
    }
    /** Konstruktor za rekonstrukciju iz baze (id i dostupnost dolaze iz zapisa). */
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

    public String getAutor() {
        return autor;
    }

    public void setAutor(String autor) {
        if (autor == null || autor.isBlank()) {
            throw new NeispravanUnosException("Autor ne smije biti prazan.");
        }
        this.autor = autor.trim();
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        if (isbn == null || isbn.isBlank()) {
            throw new NeispravanUnosException("ISBN ne smije biti prazan.");
        }
        this.isbn = isbn.trim();
    }

    public int getBrojStranica() {
        return brojStranica;
    }

    public void setBrojStranica(int brojStranica) {
        if (brojStranica <= 0) {
            throw new NeispravanUnosException("Broj stranica mora biti veći od 0.");
        }
        this.brojStranica = brojStranica;
    }

    public String getZanr() {
        return zanr;
    }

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