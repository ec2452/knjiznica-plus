package hr.knjiznica.exception;

/**
 * Baca se kad se traži član kojeg nema u knjižnici.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class ClanNePostojiException extends KnjiznicaException {

    private static final long serialVersionUID = 1L;

    /**
     * Stvara iznimku za člana kojeg nema.
     *
     * @param clanId identifikator člana koji je traženo
     */
    public ClanNePostojiException(int clanId) {
        super("Član s id-em " + clanId + " ne postoji.");
    }
}