package hr.knjiznica.util;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Dnevnik (logiranje) aplikacije na temelju {@code java.util.logging}, bez dodatnih biblioteka.
 *
 * <p>Svaka klasa uzme svoj logger: {@code private static final Logger LOG = Dnevnik.za(Klasa.class);}
 * pa piše {@code LOG.info(...)}, {@code LOG.warning(...)} ili {@code LOG.log(Level.SEVERE, "...", iznimka)}.
 *
 * <p>Razine: {@code SEVERE} = nešto ozbiljno ne radi, {@code WARNING} = greška koju smo
 * zbrinuli (npr. vraćanje memorije iz baze), {@code INFO} = važni događaji (pokretanje, posudba),
 * {@code FINE} = detalji za traženje grešaka (zadano se ne ispisuje).
 *
 * <p>{@link #postavi(Path)} se zove jednom pri pokretanju: poruke idu u konzolu i u datoteku
 * (rotira se, najviše 3 datoteke po 1 MB). Dok se ne pozove (npr. u testovima), vrijede
 * zadane postavke Jave.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class Dnevnik {

    private static final String KORIJENSKI_PAKET = "hr.knjiznica";
    private static final int VELICINA_DATOTEKE = 1_000_000;
    private static final int BROJ_DATOTEKA = 3;

    private Dnevnik() {
    }

    /**
     * Vraća logger za klasu (ime loggera je ime klase).
     *
     * @param klasa klasa koja piše u dnevnik
     * @return logger s imenom te klase
     */
    public static Logger za(Class<?> klasa) {
        return Logger.getLogger(klasa.getName());
    }

    /**
     * Postavlja ispis u konzolu i u datoteku. Siguran je za višestruki poziv:
     * stari ispisi se zatvore, pa se postave novi.
     *
     * @param datoteka datoteka dnevnika, npr. {@code podaci/knjiznica.log}
     */
    public static synchronized void postavi(Path datoteka) {
        Logger korijen = Logger.getLogger(KORIJENSKI_PAKET);
        zatvori();
        korijen.setUseParentHandlers(false);   // inače bi se poruka ispisala dvaput
        korijen.setLevel(Level.INFO);

        ConsoleHandler konzola = new ConsoleHandler();
        konzola.setLevel(Level.INFO);
        konzola.setFormatter(new Oblik());
        korijen.addHandler(konzola);

        try {
            Path mapa = datoteka.toAbsolutePath().getParent();
            if (mapa != null) {
                Files.createDirectories(mapa);
            }
            // %g = redni broj rotirane datoteke; true = dopisuje na postojeću
            String uzorak = datoteka.toAbsolutePath().toString().replace('\\', '/') + ".%g";
            FileHandler zapis = new FileHandler(uzorak, VELICINA_DATOTEKE, BROJ_DATOTEKA, true);
            zapis.setEncoding(StandardCharsets.UTF_8.name());
            zapis.setLevel(Level.INFO);
            zapis.setFormatter(new Oblik());
            korijen.addHandler(zapis);
        } catch (IOException | SecurityException e) {
            // Bez datoteke aplikacija radi dalje, samo s ispisom u konzolu
            korijen.log(Level.WARNING, "Dnevnik u datoteku nije dostupan: " + e.getMessage());
        }
    }

    /** Zatvara ispise koje je postavio {@link #postavi(Path)} (poziva se pri gašenju). */
    public static synchronized void zatvori() {
        Logger korijen = Logger.getLogger(KORIJENSKI_PAKET);
        for (Handler h : korijen.getHandlers()) {
            korijen.removeHandler(h);
            h.close();
        }
    }

    /** Jedan redak po poruci: vrijeme, razina, kratko ime klase i poruka (+ stog iznimke). */
    private static final class Oblik extends Formatter {
        private static final DateTimeFormatter VRIJEME =
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        @Override
        public String format(LogRecord zapis) {
            String ime = zapis.getLoggerName() == null ? "" : zapis.getLoggerName();
            ime = ime.substring(ime.lastIndexOf('.') + 1);
            StringBuilder sb = new StringBuilder();
            sb.append(VRIJEME.format(LocalDateTime.ofInstant(zapis.getInstant(), ZoneId.systemDefault())))
                    .append(' ').append(String.format("%-7s", zapis.getLevel().getName()))
                    .append(' ').append(ime)
                    .append(" - ").append(formatMessage(zapis))
                    .append(System.lineSeparator());
            if (zapis.getThrown() != null) {
                StringWriter stog = new StringWriter();
                zapis.getThrown().printStackTrace(new PrintWriter(stog));
                sb.append(stog);
            }
            return sb.toString();
        }
    }
}