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
 */
public class Polje {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final TextField unos = new TextField();
    private final Label greska = new Label();
    private final VBox cvor = new VBox(2, unos, greska);
    private final Function<String, String> provjera;
    private final BooleanProperty valjano = new SimpleBooleanProperty();
    private boolean dirty;

    /** @param provjera vraća poruku o grešci ili null ako je tekst ispravan */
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

    public String tekst() {
        return unos.getText() == null ? "" : unos.getText().trim();
    }

    /** Postavlja tekst bez da odmah prikaže grešku. */
    public void postavi(String tekst) {
        unos.setText(tekst == null ? "" : tekst);
        dirty = false;
        osvjezi();
    }

    public void ocisti() {
        postavi("");
    }

    public void onemoguci(boolean onemoguceno) {
        unos.setDisable(onemoguceno);
    }

    public boolean jeValjano() {
        return valjano.get();
    }

    public BooleanProperty valjanoProperty() {
        return valjano;
    }

    public VBox cvor() {
        return cvor;
    }

    public TextField unos() {
        return unos;
    }

    // ---------- Gotove provjere ----------

    public static Function<String, String> neprazno(String naziv) {
        return t -> t.isBlank() ? naziv + " je obavezno polje." : null;
    }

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

    public static Function<String, String> email() {
        return t -> {
            if (t.isBlank()) {
                return "E-pošta je obavezno polje.";
            }
            return EMAIL.matcher(t.trim()).matches() ? null : "E-pošta nije u ispravnom obliku (ime@domena.hr).";
        };
    }
}