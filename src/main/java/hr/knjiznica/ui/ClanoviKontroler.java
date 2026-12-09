package hr.knjiznica.ui;

import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.VrstaClana;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.function.Function;

/**
 * CONTROLLER ekrana "Članovi" (MVC). Izgled je u {@code /fxml/clanovi.fxml} (view), a podaci
 * su u modelu ({@link Clan}, {@code ClanServis}) kojem se pristupa kroz {@link KnjiznicaKontekst}.
 *
 * <p>Polja označena s {@code @FXML} puni FXMLLoader prema atributu {@code fx:id}, a metode
 * s {@code @FXML} spajaju se na događaje (npr. {@code onAction="#spremi"}).
 *
 * <p><b>Višenitnost:</b> koristi se isključivo s JavaFX niti (JavaFX čvorovi nisu sigurni za druge niti).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class ClanoviKontroler {

    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy.");

    private final KnjiznicaKontekst kontekst;

    // ----- Podaci za tablice -----
    private final ObservableList<Clan> redovi = FXCollections.observableArrayList();
    private final FilteredList<Clan> filtrirano = new FilteredList<>(redovi, c -> true);
    private final ObservableList<Posudba> posudbeClana = FXCollections.observableArrayList();

    // ----- Polja s validacijom (ubacuju se u FXML mjesta u initialize) -----
    private final Polje ime = new Polje(Polje.neprazno("Ime"));
    private final Polje prezime = new Polje(Polje.neprazno("Prezime"));
    private final Polje email = new Polje(Polje.email());

    /** Član kojeg trenutno uređujemo; null = forma dodaje novog. */
    private Clan uredjivani;

    // ----- Elementi iz FXML-a (fx:id) -----
    @FXML private TextField pretraga;
    @FXML private TableView<Clan> tablica;
    @FXML private TableColumn<Clan, String> stupacIme;
    @FXML private TableColumn<Clan, String> stupacPrezime;
    @FXML private TableColumn<Clan, String> stupacEmail;
    @FXML private TableColumn<Clan, String> stupacVrsta;
    @FXML private TableColumn<Clan, String> stupacClanOd;

    @FXML private TableView<Posudba> tablicaPosudbi;
    @FXML private TableColumn<Posudba, String> stupacPublikacija;
    @FXML private TableColumn<Posudba, String> stupacRok;
    @FXML private TableColumn<Posudba, String> stupacKasnjenje;

    @FXML private Label naslovForme;
    @FXML private VBox imeMjesto;
    @FXML private VBox prezimeMjesto;
    @FXML private VBox emailMjesto;
    @FXML private ComboBox<VrstaClana> vrsta;
    @FXML private Button spremiGumb;
    @FXML private Button obrisiGumb;

    /**
     * Stvara kontroler; FXML ga dobiva kao gotov objekt (vidi {@link FxmlUcitavac}).
     *
     * @param kontekst veza prema servisima i bazi
     */
    public ClanoviKontroler(KnjiznicaKontekst kontekst) {
        this.kontekst = kontekst;
    }

    /** FXMLLoader je pozove nakon što su svi {@code @FXML} elementi popunjeni. */
    @FXML
    private void initialize() {
        imeMjesto.getChildren().add(ime.cvor());
        prezimeMjesto.getChildren().add(prezime.cvor());
        emailMjesto.getChildren().add(email.cvor());

        vrsta.setItems(FXCollections.observableArrayList(VrstaClana.values()));
        vrsta.setValue(VrstaClana.REDOVNI);

        postaviTablicuClanova();
        postaviTablicuPosudbi();
        povezi();

        kontekst.naPromjenu(this::osvjezi);
        osvjezi();
    }

    private void postaviTablicuClanova() {
        stupac(stupacIme, Clan::getIme);
        stupac(stupacPrezime, Clan::getPrezime);
        stupac(stupacEmail, Clan::getEmail);
        stupac(stupacVrsta, c -> c.getVrsta().getNaziv());
        stupac(stupacClanOd, c -> c.getDatumUclanjenja().format(DATUM));
        tablica.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablica.setItems(filtrirano);
        tablica.setPlaceholder(new Label("Nema članova koji odgovaraju. Dodaj člana pomoću forme desno."));
    }

    private void postaviTablicuPosudbi() {
        stupac(stupacPublikacija, p -> p.getPublikacija().getNaslov());
        stupac(stupacRok, p -> p.getRok().format(DATUM));
        stupac(stupacKasnjenje,
                p -> p.brojDanaKasnjenja() > 0 ? p.brojDanaKasnjenja() + " d" : "-");
        tablicaPosudbi.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablicaPosudbi.setItems(posudbeClana);
        tablicaPosudbi.setPlaceholder(new Label("Odaberi člana da vidiš njegove aktivne posudbe."));
    }

    /** Veže stupac na vrijednost koju iz retka izvlači zadana funkcija. */
    private static <T> void stupac(TableColumn<T, String> stupac, Function<T, String> vrijednost) {
        stupac.setCellValueFactory(c -> new ReadOnlyStringWrapper(vrijednost.apply(c.getValue())));
    }

    /** Svojstva i slušatelji: gumbi se uključuju sami, a odabir retka puni formu. */
    private void povezi() {
        // Pretraga: tablica prikazuje samo članove čiji podaci sadrže upisani tekst
        pretraga.textProperty().addListener((o, staro, novo) -> filtrirano.setPredicate(c -> odgovara(c, novo)));

        // Spremi radi tek kad su sva polja ispravna; Obriši tek kad je član odabran
        spremiGumb.disableProperty().bind(Bindings.createBooleanBinding(
                () -> !(ime.jeValjano() && prezime.jeValjano() && email.jeValjano()),
                ime.valjanoProperty(), prezime.valjanoProperty(), email.valjanoProperty()));
        obrisiGumb.disableProperty().bind(tablica.getSelectionModel().selectedItemProperty().isNull());

        tablica.getSelectionModel().selectedItemProperty().addListener((o, staro, odabran) -> {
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
    }

    // ---------- Događaji iz FXML-a ----------

    @FXML
    private void novi() {
        uredjivani = null;
        tablica.getSelectionModel().clearSelection();
        naslovForme.setText("Novi član");
        ime.ocisti();
        prezime.ocisti();
        email.ocisti();
        vrsta.setValue(VrstaClana.REDOVNI);
    }

    @FXML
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

    @FXML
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

    /** Je li član rezultat pretrage (bez razlike veličine slova; prazan tekst prikazuje sve). */
    static boolean odgovara(Clan clan, String upit) {
        if (upit == null || upit.isBlank()) {
            return true;
        }
        String trazeno = upit.trim().toLowerCase();
        return clan.getPunoIme().toLowerCase().contains(trazeno)
                || clan.getEmail().toLowerCase().contains(trazeno)
                || clan.getVrsta().getNaziv().toLowerCase().contains(trazeno);
    }

    // ---------- Osvježavanje ----------

    /** Ponovno puni tablice iz modela (poziva se nakon svake promjene podataka). */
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