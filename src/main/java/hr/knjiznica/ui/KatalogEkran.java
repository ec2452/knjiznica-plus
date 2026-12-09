package hr.knjiznica.ui;

import hr.knjiznica.model.Casopis;
import hr.knjiznica.model.DVD;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.Publikacija;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Ekran 1: katalog publikacija s pretraživanjem, filtriranjem po vrsti i dodaj/uredi/obriši.
 *
 * <p><b>Višenitnost:</b> koristi se isključivo s JavaFX niti (JavaFX čvorovi nisu sigurni za druge niti).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class KatalogEkran extends VBox {

    private static final String SVE_VRSTE = "Sve vrste";

    private final KnjiznicaKontekst kontekst;
    private final ObservableList<Publikacija> redovi = FXCollections.observableArrayList();
    private final FilteredList<Publikacija> filtrirano = new FilteredList<>(redovi, p -> true);
    private final TableView<Publikacija> tablica = new TableView<>();
    private final TextField pretraga = new TextField();
    private final ComboBox<String> vrstaFilter = new ComboBox<>(
            FXCollections.observableArrayList(SVE_VRSTE, "Knjiga", "Časopis", "DVD"));
    private final Label brojac = new Label();

    /**
     * Gradi ekran kataloga.
     *
     * @param kontekst veza prema servisima i bazi
     */
    public KatalogEkran(KnjiznicaKontekst kontekst) {
        this.kontekst = kontekst;
        setSpacing(10);
        setPadding(new Insets(14));

        pretraga.setPromptText("Pretraži po naslovu, autoru ili redatelju...");
        HBox.setHgrow(pretraga, Priority.ALWAYS);
        vrstaFilter.setValue(SVE_VRSTE);
        brojac.getStyleClass().add("pomoc");

        Button dodaj = new Button("Dodaj");
        Button uredi = new Button("Uredi");
        Button obrisi = new Button("Obriši");
        dodaj.getStyleClass().add("primarni");
        obrisi.getStyleClass().add("opasan");
        // Binding: Uredi i Obriši su onemogućeni dok ništa nije odabrano
        uredi.disableProperty().bind(tablica.getSelectionModel().selectedItemProperty().isNull());
        obrisi.disableProperty().bind(tablica.getSelectionModel().selectedItemProperty().isNull());

        dodaj.setOnAction(e -> dodaj());
        uredi.setOnAction(e -> uredi());
        obrisi.setOnAction(e -> obrisi());

        izgradiTablicu();

        pretraga.textProperty().addListener((o, a, b) -> primijeniFilter());
        vrstaFilter.valueProperty().addListener((o, a, b) -> primijeniFilter());

        HBox alati = new HBox(8, pretraga, vrstaFilter, dodaj, uredi, obrisi);
        alati.getStyleClass().add("kartica");
        alati.setPadding(new Insets(12));
        alati.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        VBox.setVgrow(tablica, Priority.ALWAYS);
        getChildren().addAll(alati, tablica, brojac);

        kontekst.naPromjenu(this::osvjezi);
        osvjezi();
    }

    private void izgradiTablicu() {
        TableColumn<Publikacija, String> naslov = stupac("Naslov", 280, p -> p.getNaslov());
        TableColumn<Publikacija, String> autor = stupac("Autor / redatelj", 200, KatalogEkran::autor);
        TableColumn<Publikacija, String> godina = stupac("Godina", 80, p -> String.valueOf(p.getGodinaIzdanja()));
        TableColumn<Publikacija, String> vrsta = stupac("Vrsta", 100, KatalogEkran::vrsta);
        TableColumn<Publikacija, String> dostupnost = stupac("Dostupnost", 110,
                p -> p.isDostupna() ? "Dostupna" : "Posuđena");
        // Dostupnost se prikazuje kao obojena "značka" (zelena = dostupna, narančasta = posuđena)
        dostupnost.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String tekst, boolean prazno) {
                super.updateItem(tekst, prazno);
                if (prazno || tekst == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label znacka = new Label(tekst);
                znacka.getStyleClass().addAll("znacka",
                        "Dostupna".equals(tekst) ? "znacka-dostupna" : "znacka-posudena");
                setGraphic(znacka);
                setText(null);
            }
        });
        tablica.getColumns().add(naslov);
        tablica.getColumns().add(autor);
        tablica.getColumns().add(godina);
        tablica.getColumns().add(vrsta);
        tablica.getColumns().add(dostupnost);
        tablica.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablica.setPlaceholder(new Label("Nema publikacija koje odgovaraju pretrazi."));

        // Sortiranje klikom na zaglavlje radi preko SortedList
        SortedList<Publikacija> sortirano = new SortedList<>(filtrirano);
        sortirano.comparatorProperty().bind(tablica.comparatorProperty());
        tablica.setItems(sortirano);
    }

    private TableColumn<Publikacija, String> stupac(String naziv, double sirina,
                                                    java.util.function.Function<Publikacija, String> vrijednost) {
        TableColumn<Publikacija, String> s = new TableColumn<>(naziv);
        s.setPrefWidth(sirina);
        s.setCellValueFactory(c -> new ReadOnlyStringWrapper(vrijednost.apply(c.getValue())));
        return s;
    }

    /** Autor knjige, redatelj DVD-a ili "-" za časopis (switch s uzorcima, bez default grane). */
    private static String autor(Publikacija p) {
        return switch (p) {
            case Knjiga k -> k.getAutor();
            case DVD d -> d.getRedatelj();
            case Casopis c -> "-";
        };
    }

    /** Naziv vrste za prikaz. Kompajler provjerava da su pokrivene sve vrste. */
    private static String vrsta(Publikacija p) {
        return switch (p) {
            case Knjiga k -> "Knjiga";
            case Casopis c -> "Časopis";
            case DVD d -> "DVD";
        };
    }

    private void primijeniFilter() {
        String tekst = pretraga.getText() == null ? "" : pretraga.getText().trim().toLowerCase();
        String vrstaOdabir = vrstaFilter.getValue();
        filtrirano.setPredicate(p -> {
            boolean vrstaOk = SVE_VRSTE.equals(vrstaOdabir) || vrsta(p).equals(vrstaOdabir);
            boolean tekstOk = tekst.isEmpty()
                    || p.getNaslov().toLowerCase().contains(tekst)
                    || autor(p).toLowerCase().contains(tekst);
            return vrstaOk && tekstOk;
        });
        brojac.setText("Prikazano " + filtrirano.size() + " od " + redovi.size() + " publikacija");
    }

    /** Ponovno puni tablicu iz servisa (poziva se nakon svake promjene podataka). */
    public void osvjezi() {
        Publikacija odabrana = tablica.getSelectionModel().getSelectedItem();
        redovi.setAll(kontekst.katalog().getSve());
        primijeniFilter();
        if (odabrana != null && redovi.contains(odabrana)) {
            tablica.getSelectionModel().select(odabrana);
        }
    }

    private void dodaj() {
        PublikacijaDijalog.prikazi(kontekst.katalog(), null).ifPresent(p -> {
            try {
                kontekst.dodajPublikaciju(p);
            } catch (Exception e) {
                Dijalozi.greska(e);
            }
        });
    }

    private void uredi() {
        Publikacija odabrana = tablica.getSelectionModel().getSelectedItem();
        if (odabrana == null) {
            return;
        }
        PublikacijaDijalog.prikazi(kontekst.katalog(), odabrana).ifPresent(p -> {
            try {
                kontekst.spremiPublikaciju(p);
            } catch (Exception e) {
                Dijalozi.greska(e);
            }
        });
    }

    private void obrisi() {
        Publikacija odabrana = tablica.getSelectionModel().getSelectedItem();
        if (odabrana == null) {
            return;
        }
        if (Dijalozi.potvrdi("Brisanje", "Obrisati '" + odabrana.getNaslov() + "'?")) {
            try {
                kontekst.obrisiPublikaciju(odabrana);
            } catch (Exception e) {
                Dijalozi.greska(e);
            }
        }
    }
}