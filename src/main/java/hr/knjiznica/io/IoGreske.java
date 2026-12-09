package hr.knjiznica.io;

import hr.knjiznica.exception.DatotekaException;

import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

/**
 * Pomoćne metode za rad s greškama datoteka. Vidljiva je samo unutar paketa io.
 *
 * @author Ema Čurla
 * @version 1.0
 */
final class IoGreske {

    private IoGreske() {
    }

    /**
     * Pretvara tehničku IOException u DatotekaException s razumljivom porukom.
     * Izvorna iznimka se čuva kao uzrok.
     */
    static DatotekaException pretvori(IOException e, Path datoteka, String radnja) {
        String razlog;
        if (e instanceof NoSuchFileException) {
            razlog = "datoteka ili mapa ne postoji";
        } else if (e instanceof AccessDeniedException) {
            razlog = "nema prava pristupa";
        } else if (e instanceof CharacterCodingException) {
            razlog = "datoteka nije u UTF-8 kodiranju";
        } else if (e instanceof EOFException) {
            razlog = "datoteka je prazna ili oštećena";
        } else {
            razlog = "greška ulaza/izlaza";
        }
        return new DatotekaException(radnja + " nije uspjelo (" + razlog + "): " + datoteka, e);
    }

    /** Provjere prije čitanja, da poruke budu jasne. */
    static void provjeriZaCitanje(Path datoteka) throws DatotekaException {
        if (datoteka == null) {
            throw new DatotekaException("Putanja datoteke nije zadana.");
        }
        if (!Files.exists(datoteka)) {
            throw new DatotekaException("Datoteka ne postoji: " + datoteka);
        }
        if (Files.isDirectory(datoteka)) {
            throw new DatotekaException("Zadana putanja je mapa, a ne datoteka: " + datoteka);
        }
        if (!Files.isReadable(datoteka)) {
            throw new DatotekaException("Nema prava čitanja datoteke: " + datoteka);
        }
    }

    /** Stvara mapu u kojoj će datoteka biti, ako ne postoji. */
    static void osigurajMapu(Path datoteka) throws IOException {
        Path roditelj = datoteka.toAbsolutePath().getParent();
        if (roditelj != null) {
            Files.createDirectories(roditelj);
        }
    }
}