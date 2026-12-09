package hr.knjiznica.ui;

import javafx.geometry.Insets;
import javafx.scene.chart.*;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.Map;

/**
 * Ekran 4: stupčasti grafikon najposuđivanijih naslova, kružni grafikon po vrstama i izvoz.
 *
 * <p><b>Višenitnost:</b> koristi se isključivo s JavaFX niti (JavaFX čvorovi nisu sigurni za druge niti).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class IzvjestajiEkran extends VBox {

    private final KnjiznicaKontekst kontekst;
    private final BarChart<String, Number> stupcasti;
    private final PieChart kruzni = new PieChart();

    /**
     * Gradi ekran s grafikonima i gumbima za izvoz.
     *
     * @param kontekst veza prema servisima i bazi
     * @param izvozKataloga radnja koja se izvršava klikom na izvoz kataloga
     * @param izvjestajUDatoteku radnja koja se izvršava klikom na spremanje izvještaja
     */
    public IzvjestajiEkran(KnjiznicaKontekst kontekst, Runnable izvozKataloga, Runnable izvjestajUDatoteku) {
        this.kontekst = kontekst;
        setSpacing(10);
        setPadding(new Insets(14));

        CategoryAxis osX = new CategoryAxis();
        NumberAxis osY = new NumberAxis();
        osY.setLabel("Broj posudbi");
        osY.setMinorTickVisible(false);
        // Os prikazuje samo cijele brojeve (nema smisla "2,25 posudbe")
        osY.setTickLabelFormatter(new NumberAxis.DefaultFormatter(osY) {
            @Override
            public String toString(Number broj) {
                double vrijednost = broj.doubleValue();
                // tolerancija: oznake osi mogu biti npr. 0,9999999999999999 umjesto 1
                return Math.abs(vrijednost - Math.rint(vrijednost)) < 1e-9
                        ? String.valueOf((long) Math.rint(vrijednost)) : "";
            }
        });
        stupcasti = new BarChart<>(osX, osY);
        stupcasti.setTitle("Najposuđivaniji naslovi");
        stupcasti.setLegendVisible(false);
        stupcasti.setAnimated(false);
        stupcasti.setCategoryGap(30);   // veći razmak pretvara stupce u tanke crte

        kruzni.setTitle("Posudbe po vrsti publikacije");
        kruzni.setAnimated(false);

        stupcasti.getStyleClass().add("kartica");
        kruzni.getStyleClass().add("kartica");
        HBox grafikoni = new HBox(14, stupcasti, kruzni);
        HBox.setHgrow(stupcasti, Priority.ALWAYS);
        HBox.setHgrow(kruzni, Priority.ALWAYS);
        VBox.setVgrow(grafikoni, Priority.ALWAYS);

        Button izvezi = new Button("Izvezi katalog u CSV...");
        izvezi.setOnAction(e -> izvozKataloga.run());
        Button izvjestaj = new Button("Spremi izvještaj o posudbama (TXT)");
        izvjestaj.setOnAction(e -> izvjestajUDatoteku.run());
        izvjestaj.getStyleClass().add("primarni");

        getChildren().addAll(grafikoni, new HBox(8, izvezi, izvjestaj));
        kontekst.naPromjenu(this::osvjezi);
        osvjezi();
    }

    /** Ponovno računa grafikone iz trenutnih podataka (poziva se nakon svake promjene). */
    public void osvjezi() {
        XYChart.Series<String, Number> serija = new XYChart.Series<>();
        for (Map.Entry<String, Long> unos : kontekst.posudbe().topNajposudivanijih(5)) {
            serija.getData().add(new XYChart.Data<>(unos.getKey(), unos.getValue()));
        }
        stupcasti.getData().setAll(java.util.List.of(serija));

        kruzni.getData().clear();
        kontekst.posudbe().posudbePoVrstiPublikacije().forEach((vrsta, broj) ->
                kruzni.getData().add(new PieChart.Data(("Casopis".equals(vrsta) ? "Časopis" : vrsta) + " (" + broj + ")", broj)));
    }
}