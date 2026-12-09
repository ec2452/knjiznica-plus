package hr.knjiznica.ui;

import javafx.scene.Scene;
import javafx.scene.control.DialogPane;

import java.util.List;
import java.util.prefs.Preferences;

/**
 * Svijetla i tamna tema. Osnovni stil ({@code knjiznica.css}) uvijek vrijedi, a tamna tema
 * je dodatna datoteka ({@code knjiznica-tamna.css}) koja samo preglasava boje.
 *
 * <p>Izbor se pamti između pokretanja preko {@link Preferences} (na Windowsima u registru
 * korisnika), pa se aplikacija otvara u temi koju je korisnik zadnju odabrao.
 *
 * <p><b>Višenitnost:</b> zove se s JavaFX niti.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class Tema {

    private static final String OSNOVNI_STIL = "/knjiznica.css";
    private static final String TAMNI_STIL = "/knjiznica-tamna.css";
    private static final String KLJUC = "tamnaTema";

    private static boolean tamna = ucitajIzbor();

    private Tema() {
    }

    /**
     * Provjerava je li odabrana tamna tema.
     *
     * @return {@code true} ako je tamna tema uključena
     */
    public static boolean jeTamna() {
        return tamna;
    }

    /**
     * Postavlja i pamti izbor. Prikazane scene treba osvježiti pozivom {@link #primijeni(Scene)}.
     *
     * @param novaTamna {@code true} za tamnu, {@code false} za svijetlu temu
     */
    public static void postavi(boolean novaTamna) {
        tamna = novaTamna;
        try {
            Preferences.userNodeForPackage(Tema.class).putBoolean(KLJUC, novaTamna);
        } catch (RuntimeException e) {
            // pamćenje izbora nije presudno: tema radi i bez njega
        }
    }

    /**
     * Primjenjuje trenutnu temu na scenu.
     *
     * @param scena scena čiji se stilovi zamjenjuju
     */
    public static void primijeni(Scene scena) {
        scena.getStylesheets().setAll(stilovi());
    }

    /**
     * Primjenjuje trenutnu temu na dijalog.
     *
     * @param dijalog dijalog čiji se stilovi zamjenjuju
     */
    public static void primijeni(DialogPane dijalog) {
        dijalog.getStylesheets().setAll(stilovi());
    }

    /** Adrese stilskih datoteka za trenutnu temu (osnovna uvijek prva). */
    static List<String> stilovi() {
        String osnovni = Tema.class.getResource(OSNOVNI_STIL).toExternalForm();
        if (!tamna) {
            return List.of(osnovni);
        }
        return List.of(osnovni, Tema.class.getResource(TAMNI_STIL).toExternalForm());
    }

    private static boolean ucitajIzbor() {
        try {
            return Preferences.userNodeForPackage(Tema.class).getBoolean(KLJUC, false);
        } catch (RuntimeException e) {
            return false;
        }
    }
}