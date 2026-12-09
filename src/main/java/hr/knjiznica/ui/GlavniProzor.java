package hr.knjiznica.ui;

import hr.knjiznica.concurrent.PozadinskiZadaci;
import hr.knjiznica.concurrent.ProvjeraZakasnina;
import hr.knjiznica.concurrent.UvozKatalogaZadatak;
import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.io.CsvIzvoz;
import hr.knjiznica.io.IzvjestajPisac;
import hr.knjiznica.io.SigurnosnaKopija;
import hr.knjiznica.model.Publikacija;
import hr.knjiznica.util.Dnevnik;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Glavni prozor: bočni izbornik, ekrani (katalog, članovi, posudbe, izvještaji) i statusna traka.
 * Dugotrajni poslovi (uvoz, izvoz, sigurnosna kopija) idu u pozadinu, a sučelje ostaje živo.
 *
 * <p><b>Višenitnost:</b> koristi se isključivo s JavaFX niti (JavaFX čvorovi nisu sigurni za druge niti).
 * Pozadinski poslovi vraćaju rezultat na JavaFX nit preko {@code Platform.runLater}.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class GlavniProzor {

    private static final Logger LOG = Dnevnik.za(GlavniProzor.class);

    private static final String[] NAZIVI_EKRANA = {"Katalog", "Članovi", "Posudbe", "Izvještaji"};
    private static final String[] OPISI_EKRANA = {
            "Pregled, pretraga i uređivanje publikacija",
            "Članovi knjižnice i njihove aktivne posudbe",
            "Posuđivanje i vraćanje, kašnjenja i zakasnine",
            "Statistika posudbi i izvoz podataka"};

    private final Stage stage;
    private final KnjiznicaKontekst kontekst;
    private final PozadinskiZadaci pozadina = new PozadinskiZadaci(2);
    private final ProvjeraZakasnina provjera;

    /** Sadržaj: svi ekrani u istom prostoru, prikazan je samo jedan. */
    private final StackPane kartice = new StackPane();
    private final Label naslovStranice = new Label();
    private final Label opisStranice = new Label();
    private final Label status = new Label("Spremno");
    private final Label kasnjenja = new Label();
    private final ProgressBar traka = new ProgressBar(0);
    private final Button otkazi = new Button("Otkaži");
    private UvozKatalogaZadatak trenutniUvoz;
    private final Scene scena;

    /**
     * Gradi glavni prozor (izbornik, ekrane i statusnu traku) i pokreće provjeru kašnjenja.
     *
     * @param stage prozor aplikacije
     * @param kontekst veza prema servisima i bazi
     */
    public GlavniProzor(Stage stage, KnjiznicaKontekst kontekst) {
        this.stage = stage;
        this.kontekst = kontekst;

        BorderPane korijen = new BorderPane();
        korijen.setTop(izgradiIzbornik());
        korijen.setLeft(izgradiBocniIzbornik());
        korijen.setCenter(izgradiSadrzaj());
        korijen.setBottom(izgradiStatusnuTraku());
        prikaziEkran(0);

        scena = new Scene(korijen, 1280, 780);
        Tema.primijeni(scena);
        stage.setTitle("Knjižnica+");
        stage.setScene(scena);

        // Pozadinska provjera kašnjenja svakih 5 s; rezultat se na ekran prebacuje preko runLater
        provjera = new ProvjeraZakasnina(() -> {
            int broj = kontekst.posudbe().izvjestajKasnjenja().size();
            Platform.runLater(() -> kasnjenja.setText(broj == 0 ? "" : "Posudbi u kašnjenju: " + broj));
        });
        provjera.pokreni(0, 5, TimeUnit.SECONDS);
    }

    /** Prikazuje prozor. */
    public void prikazi() {
        stage.show();
    }

    /** Poziva se pri izlasku: zaustavlja pozadinske niti. */
    public void zatvori() {
        provjera.close();
        if (trenutniUvoz != null) {
            trenutniUvoz.cancel(true);
        }
        pozadina.close();
    }

    // ---------- Gradnja sučelja ----------

    private MenuBar izgradiIzbornik() {
        MenuItem uvoz = new MenuItem("Uvoz kataloga iz CSV-a...");
        uvoz.setOnAction(e -> uvozKataloga());
        MenuItem izvoz = new MenuItem("Izvoz kataloga u CSV...");
        izvoz.setOnAction(e -> izvozKataloga());
        MenuItem spremiKopiju = new MenuItem("Spremi sigurnosnu kopiju...");
        spremiKopiju.setOnAction(e -> spremiKopiju());
        MenuItem vratiKopiju = new MenuItem("Vrati iz sigurnosne kopije...");
        vratiKopiju.setOnAction(e -> vratiKopiju());
        MenuItem izlaz = new MenuItem("Izlaz");
        izlaz.setOnAction(e -> stage.close());

        // Ikone i prečaci na tipkovnici
        uvoz.setGraphic(Ikone.uvoz());
        uvoz.setAccelerator(KeyCombination.keyCombination("Shortcut+O"));
        izvoz.setGraphic(Ikone.izvoz());
        izvoz.setAccelerator(KeyCombination.keyCombination("Shortcut+E"));
        spremiKopiju.setGraphic(Ikone.spremi());
        spremiKopiju.setAccelerator(KeyCombination.keyCombination("Shortcut+S"));
        vratiKopiju.setGraphic(Ikone.vrati());
        vratiKopiju.setAccelerator(KeyCombination.keyCombination("Shortcut+R"));
        izlaz.setGraphic(Ikone.izlaz());

        Menu datoteka = new Menu("Datoteka");
        datoteka.getItems().addAll(uvoz, izvoz, new SeparatorMenuItem(),
                spremiKopiju, vratiKopiju, new SeparatorMenuItem(), izlaz);

        CheckMenuItem tamna = new CheckMenuItem("Tamna tema");
        tamna.setGraphic(Ikone.tema());
        tamna.setSelected(Tema.jeTamna());
        tamna.setAccelerator(KeyCombination.keyCombination("Shortcut+D"));
        tamna.setOnAction(e -> {
            Tema.postavi(tamna.isSelected());
            Tema.primijeni(scena);
        });
        Menu prikaz = new Menu("Prikaz");
        prikaz.getItems().add(tamna);

        return new MenuBar(datoteka, prikaz);
    }

    /** Tamni bočni izbornik s gumbima za ekrane. */
    private VBox izgradiBocniIzbornik() {
        Label logo = new Label("Knjižnica+");
        logo.getStyleClass().add("logo");
        Label podnaslov = new Label("Upravljanje knjižnicom");
        podnaslov.getStyleClass().add("logo-podnaslov");

        ToggleGroup grupa = new ToggleGroup();
        VBox izbornik = new VBox(4, logo, podnaslov, new Region());
        ((Region) izbornik.getChildren().get(2)).setMinHeight(18);
        for (int i = 0; i < NAZIVI_EKRANA.length; i++) {
            final int indeks = i;
            ToggleButton gumb = new ToggleButton(NAZIVI_EKRANA[i]);
            gumb.setToggleGroup(grupa);
            gumb.setMaxWidth(Double.MAX_VALUE);
            gumb.getStyleClass().add("nav-gumb");
            gumb.setOnAction(e -> prikaziEkran(indeks));
            if (i == 0) {
                gumb.setSelected(true);
            }
            izbornik.getChildren().add(gumb);
        }
        // Uvijek mora biti odabran jedan ekran (ponovni klik ne smije poništiti odabir)
        grupa.selectedToggleProperty().addListener((o, staro, novo) -> {
            if (novo == null && staro != null) {
                staro.setSelected(true);
            }
        });
        izbornik.getStyleClass().add("bocni-izbornik");
        izbornik.setPrefWidth(210);
        izbornik.setMinWidth(210);
        return izbornik;
    }

    /** Zaglavlje stranice + svi ekrani jedan preko drugoga. */
    private Node izgradiSadrzaj() {
        kartice.getChildren().addAll(
                new KatalogEkran(kontekst),
                FxmlUcitavac.ucitaj("/fxml/clanovi.fxml", new ClanoviKontroler(kontekst)),
                new PosudbeEkran(kontekst),
                new IzvjestajiEkran(kontekst, this::izvozKataloga, this::spremiIzvjestaj));

        naslovStranice.getStyleClass().add("naslov-stranice");
        opisStranice.getStyleClass().add("opis-stranice");
        VBox zaglavlje = new VBox(2, naslovStranice, opisStranice);
        zaglavlje.setPadding(new Insets(22, 24, 4, 24));

        VBox.setVgrow(kartice, Priority.ALWAYS);
        VBox okvir = new VBox(zaglavlje, kartice);
        okvir.getStyleClass().add("sadrzaj");
        return okvir;
    }

    private void prikaziEkran(int indeks) {
        for (int i = 0; i < kartice.getChildren().size(); i++) {
            Node ekran = kartice.getChildren().get(i);
            ekran.setVisible(i == indeks);
            ekran.setManaged(i == indeks);
        }
        naslovStranice.setText(NAZIVI_EKRANA[indeks]);
        opisStranice.setText(OPISI_EKRANA[indeks]);
    }

    private HBox izgradiStatusnuTraku() {
        traka.setVisible(false);
        traka.setManaged(false);
        otkazi.setVisible(false);
        otkazi.setManaged(false);
        kasnjenja.getStyleClass().add("upozorenje");
        Region razmak = new Region();
        HBox.setHgrow(razmak, Priority.ALWAYS);
        HBox traka2 = new HBox(10, status, traka, otkazi, razmak, kasnjenja);
        traka2.setAlignment(Pos.CENTER_LEFT);
        traka2.setPadding(new Insets(6, 12, 6, 12));
        traka2.getStyleClass().add("statusna-traka");
        return traka2;
    }

    // ---------- Pomoćno: pozadinski posao ----------

    /** Isključuje sučelje, izvršava posao u pozadini i vraća rezultat na JavaFX nit. */
    private <T> void uPozadini(String opis, Callable<T> posao, Consumer<T> poUspjehu) {
        kartice.setDisable(true);
        status.setText(opis);
        pozadina.posalji(() -> {
            try {
                T rezultat = posao.call();
                Platform.runLater(() -> {
                    kartice.setDisable(false);
                    status.setText("Spremno");
                    poUspjehu.accept(rezultat);
                });
            } catch (Exception e) {
                LOG.log(Level.WARNING, "Radnja nije uspjela: " + opis, e);
                Platform.runLater(() -> {
                    kartice.setDisable(false);
                    status.setText("Spremno");
                    kontekst.obavijesti();   // memorija je možda vraćena na stanje iz baze
                    Dijalozi.greska(e);
                });
            }
            return null;
        });
    }

    private File odaberiDatoteku(String naslov, boolean spremanje, String opis, String nastavak, String imeZadano) {
        FileChooser fc = new FileChooser();
        fc.setTitle(naslov);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(opis, "*." + nastavak));
        File mapa = new File("podaci");
        if (mapa.isDirectory()) {
            fc.setInitialDirectory(mapa);
        }
        if (spremanje) {
            fc.setInitialFileName(imeZadano);
            return fc.showSaveDialog(stage);
        }
        return fc.showOpenDialog(stage);
    }

    // ---------- Izbornik: uvoz, izvoz, sigurnosna kopija ----------

    private void uvozKataloga() {
        File datoteka = odaberiDatoteku("Uvoz kataloga", false, "CSV datoteke", "csv", null);
        if (datoteka == null) {
            return;
        }
        UvozKatalogaZadatak zadatak = new UvozKatalogaZadatak(datoteka.toPath());
        trenutniUvoz = zadatak;
        traka.progressProperty().bind(zadatak.progressProperty());
        status.textProperty().bind(zadatak.messageProperty());
        traka.setVisible(true);
        traka.setManaged(true);
        otkazi.setVisible(true);
        otkazi.setManaged(true);
        kartice.setDisable(true);
        otkazi.setOnAction(e -> zadatak.cancel(true));

        zadatak.setOnSucceeded(e -> {
            UvozKatalogaZadatak.Ishod ishod = zadatak.getValue();
            zavrsiUvoz();
            status.setText("Spajam uvezeno u katalog...");
            kartice.setDisable(true);
            // Spajanje i zapis u bazu također idu u pozadinu
            uPozadini("Spremam u bazu...", () -> spojiUvezeno(ishod), rezultat -> {
                kontekst.obavijesti();
                String poruka = "Uvezeno: " + rezultat[0] + ", preskočeno (duplikati): " + rezultat[1]
                        + ", redaka s greškom: " + ishod.rezultat().greske().size() + ".";
                if (ishod.rezultat().imaGresaka()) {
                    List<String> prvih = ishod.rezultat().greske().stream().limit(5).toList();
                    poruka += "\n\nPrvih nekoliko grešaka:\n" + String.join("\n", prvih);
                }
                Dijalozi.info(poruka);
            });
        });
        zadatak.setOnCancelled(e -> {
            zavrsiUvoz();
            kartice.setDisable(false);
            status.setText("Uvoz je otkazan. Katalog nije promijenjen.");
        });
        zadatak.setOnFailed(e -> {
            zavrsiUvoz();
            kartice.setDisable(false);
            status.setText("Spremno");
            Dijalozi.greska(zadatak.getException());
        });
        pozadina.izvrsitelj().execute(zadatak);
    }

    private void zavrsiUvoz() {
        traka.progressProperty().unbind();
        status.textProperty().unbind();
        traka.setVisible(false);
        traka.setManaged(false);
        otkazi.setVisible(false);
        otkazi.setManaged(false);
        trenutniUvoz = null;
    }

    /** @return {uvezeno, preskočeno} */
    private int[] spojiUvezeno(UvozKatalogaZadatak.Ishod ishod) throws Exception {
        int uvezeno = 0;
        int preskoceno = 0;
        for (Publikacija p : ishod.katalog().getSve()) {
            try {
                kontekst.katalog().dodaj(p);
                uvezeno++;
            } catch (NeispravanUnosException e) {
                preskoceno++;   // npr. ISBN već postoji u katalogu
            }
        }
        kontekst.spremiSve();
        return new int[]{uvezeno, preskoceno};
    }

    private void izvozKataloga() {
        File datoteka = odaberiDatoteku("Izvoz kataloga", true, "CSV datoteke", "csv", "katalog.csv");
        if (datoteka == null) {
            return;
        }
        uPozadini("Izvozim katalog...",
                () -> CsvIzvoz.izvezi(datoteka.toPath(), kontekst.katalog().getSve()),
                broj -> Dijalozi.info("Izvezeno publikacija: " + broj + "\n" + datoteka));
    }

    private void spremiIzvjestaj() {
        uPozadini("Pišem izvještaj...",
                () -> IzvjestajPisac.napisi(kontekst.postavke().getMapaIzvjestaja(), kontekst.posudbe()),
                putanja -> Dijalozi.info("Izvještaj je spremljen:\n" + putanja.toAbsolutePath()));
    }

    private void spremiKopiju() {
        File datoteka = odaberiDatoteku("Sigurnosna kopija", true, "Sigurnosna kopija", "bak", "knjiznica.bak");
        if (datoteka == null) {
            return;
        }
        Path putanja = datoteka.toPath();
        uPozadini("Spremam sigurnosnu kopiju...", () -> {
            SigurnosnaKopija.spremi(putanja, kontekst.katalog(), kontekst.clanovi(), kontekst.posudbe());
            return putanja;
        }, p -> Dijalozi.info("Sigurnosna kopija je spremljena:\n" + p.toAbsolutePath()));
    }

    private void vratiKopiju() {
        File datoteka = odaberiDatoteku("Vraćanje iz sigurnosne kopije", false, "Sigurnosna kopija", "bak", null);
        if (datoteka == null) {
            return;
        }
        if (!Dijalozi.potvrdi("Vraćanje kopije",
                "Trenutni podaci bit će ZAMIJENJENI podacima iz kopije. Nastaviti?")) {
            return;
        }
        Path putanja = datoteka.toPath();
        uPozadini("Vraćam sigurnosnu kopiju...", () -> {
            var stanje = SigurnosnaKopija.ucitaj(putanja, kontekst.katalog(), kontekst.clanovi(), kontekst.posudbe());
            kontekst.uskladiBazuSMemorijom();
            return stanje;
        }, stanje -> {
            kontekst.obavijesti();
            Dijalozi.info("Podaci su vraćeni iz kopije.");
        });
    }
}