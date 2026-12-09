package hr.knjiznica;

import hr.knjiznica.ui.Dijalozi;
import hr.knjiznica.ui.GlavniProzor;
import hr.knjiznica.ui.KnjiznicaKontekst;
import hr.knjiznica.util.Dnevnik;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Ulazna točka aplikacije Knjižnica+.
 *
 * <p><b>Višenitnost:</b> {@code start} i {@code stop} izvršavaju se na JavaFX niti; pozadinske niti
 * zaustavlja {@code GlavniProzor.zatvori()} pri izlasku.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class Main extends Application {
/** Stvara aplikaciju; JavaFX je sam pokreće. */
public Main() {
}

    private static final Logger LOG = Dnevnik.za(Main.class);

    private GlavniProzor glavni;

    @Override
    public void start(Stage stage) {
        try {
            KnjiznicaKontekst kontekst = KnjiznicaKontekst.otvori();
            glavni = new GlavniProzor(stage, kontekst);
            glavni.prikazi();
            LOG.info("Aplikacija pokrenuta.");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Pokretanje aplikacije nije uspjelo", e);
            Dijalozi.greska(e);
            Platform.exit();
        }
    }

    @Override
    public void stop() {
        if (glavni != null) {
            glavni.zatvori();
        }
        LOG.info("Aplikacija zatvorena.");
        Dnevnik.zatvori();
    }

    /**
     * Pokreće aplikaciju: postavlja dnevnik rada i otvara JavaFX prozor.
     *
     * @param args argumenti naredbenog retka (ne koriste se)
     */
    public static void main(String[] args) {
        Dnevnik.postavi(Path.of("podaci", "knjiznica.log"));
        launch(args);
    }
}