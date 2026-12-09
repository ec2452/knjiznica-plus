package hr.knjiznica;

import hr.knjiznica.ui.Dijalozi;
import hr.knjiznica.ui.GlavniProzor;
import hr.knjiznica.ui.KnjiznicaKontekst;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

/** Ulazna točka aplikacije Knjižnica+. */
public class Main extends Application {

    private GlavniProzor glavni;

    @Override
    public void start(Stage stage) {
        try {
            KnjiznicaKontekst kontekst = KnjiznicaKontekst.otvori();
            glavni = new GlavniProzor(stage, kontekst);
            glavni.prikazi();
        } catch (Exception e) {
            Dijalozi.greska(e);
            Platform.exit();
        }
    }

    @Override
    public void stop() {
        if (glavni != null) {
            glavni.zatvori();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}