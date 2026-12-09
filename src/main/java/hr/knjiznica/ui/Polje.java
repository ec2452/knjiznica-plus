package hr.knjiznica.ui;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Tekstualno polje s validacijom: poruka o grešci pojavljuje se ISPOD polja
 * čim korisnik počne tipkati ili napusti polje (ne tek na kraju).
 *
 * <p><b>Višenitnost:</b> koristi se isključivo s JavaFX niti (JavaFX čvorovi nisu sigurni za druge niti).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class Polje {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final TextField unos = new TextField();
    private final Label greska = new Label();
    private final VBox cvor = new VBox(2, unos, greska);
    private final Function<String, String> provjera;
    private final BooleanProperty valjano = new SimpleBooleanProperty();
    private boolean dirty;

    /**
     * Stvara polje s pravilom provjere.
     *
     * @param provjera funkcija koja za uneseni tekst vraća poruku o grešci ili {@code null} ako je tekst ispravan
     */
    public Polje(Function<String, String> provjera) {
        this.provjera = provjera;
        greska.getStyleClass().add("poruka-greske");
        greska.setWrapText(true);
        greska.setMaxWidth(320);
        greska.setManaged(false);
        greska.setVisible(false);
        unos.textProperty().addListener((o, stara, nova) -> {
            dirty = true;
            osvjezi();
        });
        unos.focusedProperty().addListener((o, bio, jest) -> {
            if (!jest) {
                dirty = true;
                osvjezi();
            }
        });
        osvjezi();
    }

    private void osvjezi() {
        String poruka = provjera.apply(unos.getText() == null ? "" : unos.getText());
        valjano.set(poruka == null);
        boolean prikazi = dirty && poruka != null;
        greska.setText(prikazi ? poruka : "");
        greska.setVisible(prikazi);
        greska.setManaged(prikazi);
        unos.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("neispravno"), prikazi);
    }

    /**
     * Vraća uneseni tekst.
     *
     * @return tekst bez razmaka na rubovima (prazan tekst ako ništa nije uneseno)
     */
    public String tekst() {
        return unos.getText() == null ? "" : unos.getText().trim();
    }

    /**
     * Postavlja tekst bez da odmah prikaže grešku.
     *
     * @param tekst novi tekst; {@code null} se tretira kao prazan
     */
    public void postavi(String tekst) {
        unos.setText(tekst == null ? "" : tekst);
        dirty = false;
        osvjezi();
    }

    /** Briše tekst, bez prikaza greške. */
    public void ocisti() {
        postavi("");
    }

    /**
     * Uključuje ili isključuje unos.
     *
     * @param onemoguceno {@code true} ako korisnik ne smije mijenjati tekst
     */
    public void onemoguci(boolean onemoguceno) {
        unos.setDisable(onemoguceno);
    }

    /**
     * Provjerava je li trenutni tekst ispravan.
     *
     * @return {@code true} ako provjera ne vraća grešku
     */
    public boolean jeValjano() {
        return valjano.get();
    }

    /**
     * Omogućuje vezanje ostalih elemenata (npr. gumba) na ispravnost polja.
     *
     * @return svojstvo koje je {@code true} dok je tekst ispravan
     */
    public BooleanProperty valjanoProperty() {
        return valjano;
    }

    /**
     * Vraća čvor za ugradnju u ekran (polje i poruka o grešci ispod njega).
     *
     * @return čvor polja
     */
    public VBox cvor() {
        return cvor;
    }

    /**
     * Vraća izvorno tekstualno polje.
     *
     * @return tekstualno polje
     */
    public TextField unos() {
        return unos;
    }

    // ---------- Gotove provjere ----------

    /**
     * Provjera da tekst nije prazan.
     *
     * @param naziv naziv polja za poruku o grešci
     * @return funkcija koja vraća poruku o grešci ili {@code null}
     */
    public static Function<String, String> neprazno(String naziv) {
        return t -> t.isBlank() ? naziv + " je obavezno polje." : null;
    }

    /**
     * Provjera da je tekst cijeli broj u rasponu.
     *
     * @param naziv naziv polja za poruku o grešci
     * @param min najmanja dopuštena vrijednost
     * @param max najveća dopuštena vrijednost
     * @return funkcija koja vraća poruku o grešci ili {@code null}
     */
    public static Function<String, String> cijeliBroj(String naziv, int min, int max) {
        return t -> {
            try {
                int v = Integer.parseInt(t.trim());
                return (v < min || v > max)
                        ? naziv + " mora biti između " + min + " i " + max + "." : null;
            } catch (NumberFormatException e) {
                return naziv + " mora biti cijeli broj.";
            }
        };
    }

    /**
     * Provjera da tekst izgleda kao e-adresa.
     *
     * @return funkcija koja vraća poruku o grešci ili {@code null}
     */
    public static Function<String, String> email() {
        return t -> {
            if (t.isBlank()) {
                return "E-pošta je obavezno polje.";
            }
            return EMAIL.matcher(t.trim()).matches() ? null : "E-pošta nije u ispravnom obliku (ime@domena.hr).";
        };
    }
}