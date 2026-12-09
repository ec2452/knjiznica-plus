package hr.knjiznica.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

/**
 * Pomoćne metode za standardne dijaloge.
 *
 * <p><b>Višenitnost:</b> koristi se isključivo s JavaFX niti (JavaFX čvorovi nisu sigurni za druge niti).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class Dijalozi {

    private Dijalozi() {
    }

    /**
     * Prikazuje dijalog s porukom za korisnika koja je izvedena iz iznimke.
     *
     * @param e iznimka čija se poruka prevodi u razumljiv tekst (vidi {@link PorukeGresaka})
     */
    public static void greska(Throwable e) {
        greska(PorukeGresaka.uPoruku(e));
    }

    /**
     * Prikazuje dijalog s greškom i čeka da ga korisnik zatvori.
     *
     * @param poruka tekst greške
     */
    public static void greska(String poruka) {
        prikazi(Alert.AlertType.ERROR, "Greška", poruka);
    }

    /**
     * Prikazuje informativni dijalog i čeka da ga korisnik zatvori.
     *
     * @param poruka tekst obavijesti
     */
    public static void info(String poruka) {
        prikazi(Alert.AlertType.INFORMATION, "Obavijest", poruka);
    }

    /**
     * Pita korisnika da potvrdi radnju (gumbi Da i Ne).
     *
     * @param naslov naslov prozora
     * @param poruka pitanje koje se postavlja
     * @return {@code true} ako je korisnik odabrao Da
     */
    public static boolean potvrdi(String naslov, String poruka) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, poruka, ButtonType.YES, ButtonType.NO);
        alert.setTitle(naslov);
        alert.setHeaderText(null);
        Tema.primijeni(alert.getDialogPane());
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private static void prikazi(Alert.AlertType tip, String naslov, String poruka) {
        Alert alert = new Alert(tip, poruka, ButtonType.OK);
        alert.setTitle(naslov);
        alert.setHeaderText(null);
        Tema.primijeni(alert.getDialogPane());
        alert.showAndWait();
    }
}