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
 *
 * <p><b>Višenitnost:</b> {@code call()} radi na pozadinskoj niti i dira samo privatni katalog;
 * napredak se javlja preko {@code updateProgress}, koji je siguran za JavaFX nit.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class UvozKatalogaZadatak extends Task<UvozKatalogaZadatak.Ishod> {

    /**
     * Rezultat zadatka: uvezeni katalog i izvještaj o uvozu.
     *
     * @param katalog privatni katalog s uvezenim publikacijama
     * @param rezultat broj uvezenih redaka i popis grešaka
     */
    public record Ishod(KatalogServis katalog, CsvUvoz.RezultatUvoza rezultat) {
    }

    private final Path datoteka;

    /**
     * Stvara zadatak uvoza (još se ne izvršava).
     *
     * @param datoteka CSV datoteka koja se uvozi
     */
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