package hr.knjiznica.ui;

import javafx.fxml.FXMLLoader;
import javafx.scene.Node;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;

/**
 * Učitava ekran opisan u FXML datoteci i povezuje ga s kontrolerom.
 *
 * <p>Kontroler stvaramo mi (a ne FXMLLoader), jer treba primiti {@link KnjiznicaKontekst}
 * kroz konstruktor. Zato se koristi "tvornica kontrolera" ({@code setControllerFactory}).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class FxmlUcitavac {

    private FxmlUcitavac() {
    }

    /**
     * Učitava ekran iz FXML datoteke i povezuje ga s već stvorenim kontrolerom.
     *
     * @param putanja putanja FXML datoteke u resursima, npr. {@code /fxml/clanovi.fxml}
     * @param kontroler već stvoren kontroler koji FXML navodi u atributu {@code fx:controller}
     * @return korijenski čvor ekrana
     * @throws IllegalStateException ako FXML datoteka ne postoji
     * @throws java.io.UncheckedIOException ako učitavanje FXML-a ne uspije
     */
    public static Node ucitaj(String putanja, Object kontroler) {
        URL adresa = FxmlUcitavac.class.getResource(putanja);
        if (adresa == null) {
            throw new IllegalStateException("FXML datoteka nije pronađena: " + putanja);
        }
        FXMLLoader loader = new FXMLLoader(adresa);
        loader.setControllerFactory(klasa -> kontroler);
        try {
            return loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Učitavanje FXML-a nije uspjelo: " + putanja, e);
        }
    }
}