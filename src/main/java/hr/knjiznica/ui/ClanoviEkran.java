package hr.knjiznica.ui;

import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.VrstaClana;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.format.DateTimeFormatter;

/** Ekran 2: tablica članova, forma za dodavanje/uređivanje i aktivne posudbe odabranog člana. */
public class ClanoviEkran extends HBox {

    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy.");

    private final KnjiznicaKontekst kontekst;
    private final ObservableList<Clan> redovi = FXCollections.observableArrayList();
    private final ObservableList<Posudba> posudbeClana = FXCollections.observableArrayList();
    private final TableView<Clan> tablica = new TableView<>();
    private final TableView<Posudba> tablicaPosudbi = new TableView<>();

    private final Polje ime = new Polje(Polje.neprazno("Ime"));
    private final Polje prezime = new Polje(Polje.neprazno("Prezime"));
    private final Polje email = new Polje(Polje.email());
    private final ComboBox<VrstaClana> vrsta = new ComboBox<>(
            FXCollections.observableArrayList(VrstaClana.values()));
    private final Label naslovForme = new Label("Novi član");

    /** Član kojeg trenutno uređujemo; null = forma dodaje novog. */
    private Clan uredjivani;

    public ClanoviEkran(KnjiznicaKontekst kontekst) {
        this.kontekst = kontekst;
        setSpacing(14);
        setPadding(new Insets(14));
        vrsta.setValue(VrstaClana.REDOVNI);

        izgradiTablicu();
        izgradiTablicuPosudbi();

        VBox lijevo = new VBox(10, tablica);
        VBox.setVgrow(tablica, Priority.ALWAYS);
        HBox.setHgrow(lijevo, Priority.ALWAYS);
        getChildren().addAll(lijevo, izgradiDesno());

        tablica.getSelectionModel().selectedItemProperty().addListener((o, a, odabran) -> {
            if (odabran != null) {
                uredjivani = odabran;
                naslovForme.setText("Uređivanje člana #" + odabran.getId());
                ime.postavi(odabran.getIme());
                prezime.postavi(odabran.getPrezime());
                email.postavi(odabran.getEmail());
                vrsta.setValue(odabran.getVrsta());
            }
            osvjeziPosudbeClana();
        });

        kontekst.naPromjenu(this::osvjezi);
        osvjezi();
    }

    private void izgradiTablicu() {
        tablica.getColumns().add(stupac("Ime", 110, Clan::getIme));
        tablica.getColumns().add(stupac("Prezime", 130, Clan::getPrezime));
        tablica.getColumns().add(stupac("E-pošta", 200, Clan::getEmail));
        tablica.getColumns().add(stupac("Vrsta", 100, c -> c.getVrsta().getNaziv()));
        tablica.getColumns().add(stupac("Član od", 100, c -> c.getDatumUclanjenja().format(DATUM)));
        tablica.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablica.setItems(redovi);
        tablica.setPlaceholder(new Label("Još nema članova. Dodaj prvog pomoću forme desno."));
    }

    private void izgradiTablicuPosudbi() {
        TableColumn<Posudba, String> naslov = new TableColumn<>("Publikacija");
        naslov.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getPublikacija().getNaslov()));
        TableColumn<Posudba, String> rok = new TableColumn<>("Rok");
        rok.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getRok().format(DATUM)));
        TableColumn<Posudba, String> kasnjenje = new TableColumn<>("Kašnjenje");
        kasnjenje.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().brojDanaKasnjenja() > 0 ? c.getValue().brojDanaKasnjenja() + " d" : "-"));
        tablicaPosudbi.getColumns().addAll(naslov, rok, kasnjenje);
        tablicaPosudbi.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablicaPosudbi.setItems(posudbeClana);
        tablicaPosudbi.setPrefHeight(160);
        tablicaPosudbi.setPlaceholder(new Label("Odaberi člana da vidiš njegove aktivne posudbe."));
    }

    private VBox izgradiDesno() {
        naslovForme.getStyleClass().add("podnaslov");

        GridPane forma = new GridPane();
        forma.setHgap(10);
        forma.setVgap(8);
        forma.add(new Label("Ime"), 0, 0);
        forma.add(ime.cvor(), 1, 0);
        forma.add(new Label("Prezime"), 0, 1);
        forma.add(prezime.cvor(), 1, 1);
        forma.add(new Label("E-pošta"), 0, 2);
        forma.add(email.cvor(), 1, 2);
        forma.add(new Label("Vrsta člana"), 0, 3);
        forma.add(vrsta, 1, 3);

        Button spremi = new Button("Spremi");
        spremi.getStyleClass().add("primarni");
        Button novi = new Button("Novi član");
        Button obrisi = new Button("Obriši");
        obrisi.getStyleClass().add("opasan");

        // Binding: Spremi radi tek kad su sva polja ispravna; Obriši tek kad je član odabran
        spremi.disableProperty().bind(Bindings.createBooleanBinding(
                () -> !(ime.jeValjano() && prezime.jeValjano() && email.jeValjano()),
                ime.valjanoProperty(), prezime.valjanoProperty(), email.valjanoProperty()));
        obrisi.disableProperty().bind(tablica.getSelectionModel().selectedItemProperty().isNull());

        spremi.setOnAction(e -> spremi());
        novi.setOnAction(e -> novi());
        obrisi.setOnAction(e -> obrisi());

        Label aktivne = new Label("Aktivne posudbe odabranog člana");
        aktivne.getStyleClass().add("podnaslov");

        VBox desno = new VBox(10, naslovForme, forma, new HBox(8, spremi, novi, obrisi), new Separator(),
                aktivne, tablicaPosudbi);
        desno.getStyleClass().add("kartica");
        desno.setPadding(new Insets(18));
        desno.setPrefWidth(370);
        desno.setMinWidth(370);
        return desno;
    }

    private TableColumn<Clan, String> stupac(String naziv, double sirina,
                                             java.util.function.Function<Clan, String> vrijednost) {
        TableColumn<Clan, String> s = new TableColumn<>(naziv);
        s.setPrefWidth(sirina);
        s.setCellValueFactory(c -> new ReadOnlyStringWrapper(vrijednost.apply(c.getValue())));
        return s;
    }

    private void novi() {
        uredjivani = null;
        tablica.getSelectionModel().clearSelection();
        naslovForme.setText("Novi član");
        ime.ocisti();
        prezime.ocisti();
        email.ocisti();
        vrsta.setValue(VrstaClana.REDOVNI);
    }

    private void spremi() {
        try {
            if (uredjivani == null) {
                kontekst.registrirajClana(ime.tekst(), prezime.tekst(), email.tekst(), vrsta.getValue());
                novi();
            } else {
                kontekst.izmijeniClana(uredjivani.getId(), ime.tekst(), prezime.tekst(),
                        email.tekst(), vrsta.getValue());
            }
        } catch (Exception e) {
            Dijalozi.greska(e);
        }
    }

    private void obrisi() {
        Clan odabran = tablica.getSelectionModel().getSelectedItem();
        if (odabran == null) {
            return;
        }
        if (Dijalozi.potvrdi("Brisanje", "Obrisati člana " + odabran.getPunoIme() + "?")) {
            try {
                kontekst.obrisiClana(odabran);
                novi();
            } catch (Exception e) {
                Dijalozi.greska(e);
            }
        }
    }

    public void osvjezi() {
        Clan odabran = tablica.getSelectionModel().getSelectedItem();
        redovi.setAll(kontekst.clanovi().sviClanovi());
        if (odabran != null) {
            redovi.stream().filter(c -> c.getId() == odabran.getId()).findFirst()
                    .ifPresent(c -> tablica.getSelectionModel().select(c));
        }
        osvjeziPosudbeClana();
    }

    private void osvjeziPosudbeClana() {
        Clan odabran = tablica.getSelectionModel().getSelectedItem();
        if (odabran == null) {
            posudbeClana.clear();
        } else {
            posudbeClana.setAll(kontekst.posudbe().aktivnePosudbe(odabran.getId()));
        }
    }
}