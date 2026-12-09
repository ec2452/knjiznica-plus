package hr.knjiznica.ui;

import javafx.scene.Node;
import javafx.scene.shape.SVGPath;

/**
 * Male ikone za izbornik, nacrtane kao vektorski oblici (nema slikovnih datoteka). Boja i debljina
 * crte dolaze iz CSS-a ({@code .ikona}), pa se ikone same prilagode temi.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class Ikone {

    private Ikone() {
    }

    /**
     * Strelica prema dolje u pladanj (uvoz).
     *
     * @return nova ikona; svaki poziv vraća novi čvor
     */
    public static Node uvoz() {
        return ikona("M7 1.5 V8.5 M4 5.8 L7 8.8 L10 5.8 M2 10.5 V12 H12 V10.5");
    }

    /**
     * Strelica prema gore iz pladnja (izvoz).
     *
     * @return nova ikona; svaki poziv vraća novi čvor
     */
    public static Node izvoz() {
        return ikona("M7 9 V2 M4 4.7 L7 1.7 L10 4.7 M2 10.5 V12 H12 V10.5");
    }

    /**
     * Disketa (spremanje).
     *
     * @return nova ikona; svaki poziv vraća novi čvor
     */
    public static Node spremi() {
        return ikona("M2 2 H10.5 L12 3.5 V12 H2 Z M4.5 2 V5 H9 V2 M4.5 12 V8.5 H9.5 V12");
    }

    /**
     * Zaokrenuta strelica (vraćanje iz kopije).
     *
     * @return nova ikona; svaki poziv vraća novi čvor
     */
    public static Node vrati() {
        return ikona("M3 5 H8.5 A3 3 0 0 1 8.5 11 H5 M5.5 2.5 L3 5 L5.5 7.5");
    }

    /**
     * Vrata sa strelicom (izlaz).
     *
     * @return nova ikona; svaki poziv vraća novi čvor
     */
    public static Node izlaz() {
        return ikona("M5 2 H2.5 V12 H5 M8.5 4.5 L11.5 7 L8.5 9.5 M11.5 7 H5.5");
    }

    /**
     * Krug podijeljen na pola (promjena teme).
     *
     * @return nova ikona; svaki poziv vraća novi čvor
     */
    public static Node tema() {
        return ikona("M7 1.5 A5.5 5.5 0 1 0 7 12.5 A5.5 5.5 0 0 0 7 1.5 Z M7 1.5 V12.5");
    }

    /**
     * Sat (produljenje roka).
     *
     * @return nova ikona; svaki poziv vraća novi čvor
     */
    public static Node sat() {
        return ikona("M7 1.5 A5.5 5.5 0 1 0 7 12.5 A5.5 5.5 0 0 0 7 1.5 Z M7 4 V7 L9 8.5");
    }

    private static Node ikona(String putanja) {
        SVGPath oblik = new SVGPath();
        oblik.setContent(putanja);
        oblik.getStyleClass().add("ikona");
        return oblik;
    }
}