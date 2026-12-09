package hr.knjiznica.exception;

/**
 * Baca se kad član pokuša posuditi više publikacija nego što smije.
 */
public class PrekoracenLimitPosudbiException extends KnjiznicaException {

    private static final long serialVersionUID = 1L;

    public PrekoracenLimitPosudbiException(int limit) {
        super("Član je dosegao najveći dopušteni broj posudbi (" + limit + ").");
    }
}