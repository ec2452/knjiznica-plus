package hr.knjiznica;

/**
 * Ulazna točka za izvedivi JAR ({@code java -jar knjiznica-plus.jar}, dvoklik, jpackage).
 *
 * <p>Zašto posebna klasa: kad glavna klasa u JAR-u nasljeđuje {@code javafx.application.Application},
 * Java provjerava da je JavaFX na putanji modula i inače javlja "JavaFX runtime components are
 * missing". Klasa koja ne nasljeđuje {@code Application} tu provjeru zaobilazi, pa JavaFX
 * može biti običan dio JAR-a. Ona samo prosljeđuje poziv klasi {@link Main}.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class Pokretac {

    private Pokretac() {
    }

    /**
     * Pokreće aplikaciju preko klase {@link Main}.
     *
     * @param args argumenti naredbenog retka, prosljeđuju se dalje
     */
    public static void main(String[] args) {
        Main.main(args);
    }
}