package hr.knjiznica.ui;

import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.Publikacija;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.format.DateTimeFormatter;

/**
 * Ekran 3: posudi, vrati i produlji; tablica aktivnih posudbi s označenim kašnjenjima.
 *
 * <p><b>Višenitnost:</b> koristi se isključivo s JavaFX niti (JavaFX čvorovi nisu sigurni za druge niti).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class PosudbeEkran extends VBox {

    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final PseudoClass KASNI = PseudoClass.getPseudoClass("kasni");

    private final KnjiznicaKontekst kontekst;
    private final ComboBox<Clan> clanBox = new ComboBox<>();
    private final ComboBox<Publikacija> publikacijaBox = new ComboBox<>();
    private final ObservableList<Posudba> redovi = FXCollections.observableArrayList();
    private final TableView<Posudba> tablica = new TableView<>();
    private final Label ukupnoZakasnine = new Label();

    /**
     * Gradi ekran posudbi.
     *
     * @param kontekst veza prema servisima i bazi
     */
    public PosudbeEkran(KnjiznicaKontekst kontekst) {
        this.kontekst = kontekst;
        setSpacing(10);
        setPadding(new Insets(14));

        clanBox.setPromptText("Odaberi člana");
        clanBox.setPrefWidth(260);
        clanBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Clan c) {
                return c == null ? "" : c.getPunoIme() + " (" + c.getEmail() + ")";
            }

            @Override
            public Clan fromString(String s) {
                return null;
            }
        });
        publikacijaBox.setPromptText("Odaberi dostupnu publikaciju");
        publikacijaBox.setPrefWidth(340);
        publikacijaBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Publikacija p) {
                return p == null ? "" : p.getNaslov() + " (" + p.getGodinaIzdanja() + ")";
            }

            @Override
            public Publikacija fromString(String s) {
                return null;
            }
        });

        Button posudi = new Button("Posudi");
        posudi.getStyleClass().add("primarni");
        // Binding: Posudi je onemogućen dok nisu odabrani i član i publikacija
        posudi.disableProperty().bind(
                clanBox.valueProperty().isNull().or(publikacijaBox.valueProperty().isNull()));
        posudi.setOnAction(e -> posudi());

        Button vrati = new Button("Vrati odabranu");
        vrati.disableProperty().bind(tablica.getSelectionModel().selectedItemProperty().isNull());
        vrati.setOnAction(e -> vrati());

        Button produlji = new Button("Produlji odabranu");
        produlji.setGraphic(Ikone.sat());
        produlji.disableProperty().bind(tablica.getSelectionModel().selectedItemProperty().isNull());
        produlji.setOnAction(e -> produlji());

        HBox gornji = new HBox(8, new Label("Član:"), clanBox, new Label("Publikacija:"), publikacijaBox, posudi);
        gornji.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        gornji.getStyleClass().add("kartica");
        gornji.setPadding(new Insets(12));

        izgradiTablicu();
        ukupnoZakasnine.getStyleClass().add("podnaslov");
        Label pomoc = new Label("Crveno označeni redovi su posudbe u kašnjenju.");
        pomoc.getStyleClass().add("pomoc");

        VBox.setVgrow(tablica, Priority.ALWAYS);
        getChildren().addAll(gornji, tablica, new HBox(12, vrati, produlji, ukupnoZakasnine), pomoc);

        kontekst.naPromjenu(this::osvjezi);
        osvjezi();
    }

    private void izgradiTablicu() {
        tablica.getColumns().add(stupac("ID", 50, p -> String.valueOf(p.getId())));
        tablica.getColumns().add(stupac("Publikacija", 240, p -> p.getPublikacija().getNaslov()));
        tablica.getColumns().add(stupac("Član", 170, p -> p.getClan().getPunoIme()));
        tablica.getColumns().add(stupac("Posuđeno", 100, p -> p.getDatumPosudbe().format(DATUM)));
        tablica.getColumns().add(stupac("Rok", 100, p -> p.getRok().format(DATUM)));
        tablica.getColumns().add(stupac("Produljeno", 90, p -> p.brojProduljenja() == 0
                ? "-" : p.brojProduljenja() + " x"));
        tablica.getColumns().add(stupac("Kasni (dana)", 120, p -> String.valueOf(p.brojDanaKasnjenja())));
        tablica.getColumns().add(stupac("Zakasnina (EUR)", 120, p -> String.format("%.2f", p.iznosZakasnine())));
        tablica.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablica.setItems(redovi);
        tablica.setPlaceholder(new Label("Nema aktivnih posudbi."));

        // Redak u kašnjenju dobiva pseudo-klasu :kasni, a boju mu daje CSS datoteka
        tablica.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(Posudba p, boolean prazno) {
                super.updateItem(p, prazno);
                pseudoClassStateChanged(KASNI, !prazno && p != null && p.brojDanaKasnjenja() > 0);
            }
        });
    }

    private TableColumn<Posudba, String> stupac(String naziv, double sirina,
                                                java.util.function.Function<Posudba, String> vrijednost) {
        TableColumn<Posudba, String> s = new TableColumn<>(naziv);
        s.setPrefWidth(sirina);
        s.setCellValueFactory(c -> new ReadOnlyStringWrapper(vrijednost.apply(c.getValue())));
        return s;
    }

    private void posudi() {
        Clan clan = clanBox.getValue();
        Publikacija publikacija = publikacijaBox.getValue();
        try {
            Posudba posudba = kontekst.posudi(clan.getId(), publikacija.getId());
            Dijalozi.info("Posuđeno: '" + publikacija.getNaslov() + "'\nRok vraćanja: "
                    + posudba.getRok().format(DATUM));
        } catch (Exception e) {
            Dijalozi.greska(e);
            osvjezi();   // popis dostupnih možda više nije aktualan
        }
    }

    private void produlji() {
        Posudba odabrana = tablica.getSelectionModel().getSelectedItem();
        if (odabrana == null) {
            return;
        }
        try {
            Posudba produljena = kontekst.produlji(odabrana.getId());
            Dijalozi.info("Posudba je produljena.\nNovi rok vraćanja: " + produljena.getRok().format(DATUM)
                    + "\nProduljenja: " + produljena.brojProduljenja() + " od najviše " + Posudba.MAX_PRODULJENJA);
        } catch (Exception e) {
            Dijalozi.greska(e);
        }
    }

    private void vrati() {
        Posudba odabrana = tablica.getSelectionModel().getSelectedItem();
        if (odabrana == null) {
            return;
        }
        try {
            Posudba vracena = kontekst.vrati(odabrana.getId());
            if (vracena.iznosZakasnine() > 0) {
                Dijalozi.info(String.format("Vraćeno uz kašnjenje od %d dana.\nZakasnina: %.2f EUR",
                        vracena.brojDanaKasnjenja(), vracena.iznosZakasnine()));
            } else {
                Dijalozi.info("Publikacija je vraćena na vrijeme.");
            }
        } catch (Exception e) {
            Dijalozi.greska(e);
        }
    }

    /** Ponovno puni popise članova i dostupnih publikacija te tablicu aktivnih posudbi. */
    public void osvjezi() {
        Clan clan = clanBox.getValue();
        Publikacija publikacija = publikacijaBox.getValue();

        clanBox.setItems(FXCollections.observableArrayList(kontekst.clanovi().sviClanovi()));
        publikacijaBox.setItems(FXCollections.observableArrayList(kontekst.katalog().dostupne()));
        if (clan != null && clanBox.getItems().contains(clan)) {
            clanBox.setValue(clan);
        }
        if (publikacija != null && publikacijaBox.getItems().contains(publikacija)) {
            publikacijaBox.setValue(publikacija);
        }

        redovi.setAll(kontekst.posudbe().sveAktivnePosudbe());
        double zbroj = redovi.stream().mapToDouble(Posudba::iznosZakasnine).sum();
        ukupnoZakasnine.setText(String.format("Ukupna zakasnina aktivnih posudbi: %.2f EUR", zbroj));
    }
}