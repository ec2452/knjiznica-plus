package hr.knjiznica.io;

import hr.knjiznica.exception.NeispravanUnosException;

import java.util.ArrayList;
import java.util.List;

/**
 * Čitanje i pisanje jednog retka CSV-a. Razdvojnik je točka-zarez (kao u hrvatskom Excelu).
 * Polje koje sadrži točka-zarez ili navodnike zapisuje se u navodnicima,
 * a navodnik unutar polja se udvostručuje.
 *
 * @author Ema Čurla
 * @version 1.0
 */
final class CsvPomocnik {

    static final char RAZDVOJNIK = ';';

    private CsvPomocnik() {
    }

    /** Razdvaja redak na polja i pritom poštuje navodnike. */
    static List<String> podijeli(String redak) {
        List<String> polja = new ArrayList<>();
        StringBuilder trenutno = new StringBuilder();
        boolean uNavodnicima = false;

        for (int i = 0; i < redak.length(); i++) {
            char znak = redak.charAt(i);
            if (uNavodnicima) {
                if (znak == '"') {
                    if (i + 1 < redak.length() && redak.charAt(i + 1) == '"') {
                        trenutno.append('"'); // dva navodnika = jedan navodnik u tekstu
                        i++;
                    } else {
                        uNavodnicima = false;
                    }
                } else {
                    trenutno.append(znak);
                }
            } else if (znak == '"') {
                uNavodnicima = true;
            } else if (znak == RAZDVOJNIK) {
                polja.add(trenutno.toString());
                trenutno.setLength(0);
            } else {
                trenutno.append(znak);
            }
        }
        if (uNavodnicima) {
            throw new NeispravanUnosException("Navodnici nisu zatvoreni.");
        }
        polja.add(trenutno.toString());
        return polja;
    }

    /** Priprema jedno polje za zapis u CSV. */
    static String zaCsv(String polje) {
        String tekst = polje == null ? "" : polje.replace('\r', ' ').replace('\n', ' ');
        boolean trebaNavodnike = tekst.indexOf(RAZDVOJNIK) >= 0 || tekst.indexOf('"') >= 0;
        if (!trebaNavodnike) {
            return tekst;
        }
        return '"' + tekst.replace("\"", "\"\"") + '"';
    }

    /** Spaja polja u jedan redak. */
    static String spoji(List<String> polja) {
        StringBuilder redak = new StringBuilder();
        for (int i = 0; i < polja.size(); i++) {
            if (i > 0) {
                redak.append(RAZDVOJNIK);
            }
            redak.append(zaCsv(polja.get(i)));
        }
        return redak.toString();
    }
}