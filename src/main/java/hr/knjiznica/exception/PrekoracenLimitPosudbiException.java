package hr.knjiznica.exception;

/**
 * Baca se kad član pokuša posuditi više publikacija nego što smije.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class PrekoracenLimitPosudbiException extends KnjiznicaException {

    private static final long serialVersionUID = 1L;

    /**
     * Stvara iznimku s porukom koja sadrži limit.
     *
     * @param limit najveći dopušteni broj istodobnih posudbi
     */
    public PrekoracenLimitPosudbiException(int limit) {
        super("Član je dosegao najveći dopušteni broj posudbi (" + limit + ").");
    }
}