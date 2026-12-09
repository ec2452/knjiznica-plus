package hr.knjiznica.repository;

import hr.knjiznica.exception.PristupBaziException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Sitne pomoćne metode zajedničke svim JDBC repozitorijima (vidljive samo u ovom paketu).
 *
 * @author Ema Čurla
 * @version 1.0
 */
final class JdbcPomocnik {

    private JdbcPomocnik() {
    }

    /** Omata SQLException u našu iznimku; izvorna greška ostaje kao uzrok. */
    static PristupBaziException greska(String poruka, SQLException uzrok) {
        return new PristupBaziException(poruka + ": " + uzrok.getMessage(), uzrok);
    }

    /** Postavlja cijeli broj koji može biti prazan (NULL u bazi). */
    static void postaviCijeli(PreparedStatement izjava, int indeks, Integer vrijednost) throws SQLException {
        if (vrijednost == null) {
            izjava.setNull(indeks, Types.INTEGER);
        } else {
            izjava.setInt(indeks, vrijednost);
        }
    }

    /**
     * Poništava transakciju. Ako i poništavanje ne uspije, ta se druga greška
     * dodaje izvornoj kao "potisnuta", pa se ništa ne gubi.
     */
    static void ponisti(Connection veza, Exception izvornaGreska) {
        try {
            veza.rollback();
        } catch (SQLException e) {
            izvornaGreska.addSuppressed(e);
        }
    }

    /**
     * Priprema tekst za LIKE: znakove % i _ tretira kao obične znakove,
     * a okolo dodaje % da traži dio teksta. Koristi se s "ESCAPE '\'".
     */
    static String zaLike(String tekst) {
        String sigurno = (tekst == null ? "" : tekst.trim())
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + sigurno + "%";
    }
}