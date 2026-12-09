package hr.knjiznica.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

/** Pomoćne metode za standardne dijaloge. */
public final class Dijalozi {

    private Dijalozi() {
    }

    public static void greska(Throwable e) {
        greska(PorukeGresaka.uPoruku(e));
    }

    public static void greska(String poruka) {
        prikazi(Alert.AlertType.ERROR, "Greška", poruka);
    }

    public static void info(String poruka) {
        prikazi(Alert.AlertType.INFORMATION, "Obavijest", poruka);
    }

    /** @return true ako je korisnik potvrdio */
    public static boolean potvrdi(String naslov, String poruka) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, poruka, ButtonType.YES, ButtonType.NO);
        alert.setTitle(naslov);
        alert.setHeaderText(null);
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private static void prikazi(Alert.AlertType tip, String naslov, String poruka) {
        Alert alert = new Alert(tip, poruka, ButtonType.OK);
        alert.setTitle(naslov);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}