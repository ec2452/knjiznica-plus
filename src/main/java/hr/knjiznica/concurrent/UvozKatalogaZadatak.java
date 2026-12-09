package hr.knjiznica.concurrent;

import hr.knjiznica.io.CsvUvoz;
import hr.knjiznica.service.KatalogServis;
import javafx.concurrent.Task;

import java.nio.file.Path;
import java.util.concurrent.CancellationException;

/**
 * JavaFX {@link Task}: uvozi CSV u PRIVATNI katalog na pozadinskoj niti.
 *
 * <p>Sučelje tako nikad ne vidi napola uvezen katalog. Kad zadatak uspije, pozivatelj
 * prepiše publikacije iz {@link Ishod#katalog()} u glavni katalog.
 */
public class UvozKatalogaZadatak extends Task<UvozKatalogaZadatak.Ishod> {

    /** Rezultat zadatka: uvezeni katalog i izvještaj o uvozu. */
    public record Ishod(KatalogServis katalog, CsvUvoz.RezultatUvoza rezultat) {
    }

    private final Path datoteka;

    public UvozKatalogaZadatak(Path datoteka) {
        this.datoteka = datoteka;
    }

    @Override
    protected Ishod call() throws Exception {
        KatalogServis privatni = new KatalogServis();
        CsvUvoz.RezultatUvoza rez = CsvUvoz.uvezi(datoteka, privatni, (obradeno, ukupno) -> {
            if (isCancelled()) {
                throw new CancellationException("Uvoz je otkazan.");
            }
            updateProgress(obradeno, ukupno);
            updateMessage("Obrađeno " + obradeno + " / " + ukupno);
        });
        return new Ishod(privatni, rez);
    }
}