package hr.knjiznica.exception;

/**
 * Baca se kad se traži član kojeg nema u knjižnici.
 */
public class ClanNePostojiException extends KnjiznicaException {

    private static final long serialVersionUID = 1L;

    public ClanNePostojiException(int clanId) {
        super("Član s id-em " + clanId + " ne postoji.");
    }
}