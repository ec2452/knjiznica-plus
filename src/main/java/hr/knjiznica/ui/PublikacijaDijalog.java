package hr.knjiznica.ui;

import hr.knjiznica.model.Casopis;
import hr.knjiznica.model.DVD;
import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.Publikacija;
import hr.knjiznica.service.KatalogServis;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Dijalog s formom za dodavanje i uređivanje publikacije (knjiga, časopis ili DVD).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public final class PublikacijaDijalog {

    private static final String KNJIGA = "Knjiga";
    private static final String CASOPIS = "Časopis";
    private static final String DVD_VRSTA = "DVD";

    /** Jedan redak forme: za koju vrstu vrijedi, oznaka i polje. */
    private record Red(String vrsta, Label oznaka, Polje polje) {
        boolean vrijediZa(String odabrana) {
            return vrsta == null || vrsta.equals(odabrana);
        }
    }

    private PublikacijaDijalog() {
    }

    /**
     * Prikazuje dijalog za dodavanje ili uređivanje publikacije i čeka odgovor.
     *
     * @param katalog katalog u kojem se provjerava jedinstvenost ISBN-a
     * @param postojeca publikacija koju uređujemo, ili {@code null} za dodavanje nove
     * @return nova ili izmijenjena publikacija; prazno ako je korisnik odustao
     */
    public static Optional<Publikacija> prikazi(KatalogServis katalog, Publikacija postojeca) {
        boolean uredjivanje = postojeca != null;

        Dialog<Publikacija> dijalog = new Dialog<>();
        dijalog.setTitle(uredjivanje ? "Uredi publikaciju" : "Nova publikacija");
        ButtonType spremi = new ButtonType("Spremi", ButtonBar.ButtonData.OK_DONE);
        dijalog.getDialogPane().getButtonTypes().addAll(spremi, ButtonType.CANCEL);

        ComboBox<String> vrsta = new ComboBox<>(
                FXCollections.observableArrayList(KNJIGA, CASOPIS, DVD_VRSTA));
        vrsta.setValue(KNJIGA);

        int trenutnaGodina = Year.now().getValue();
        Polje naslov = new Polje(Polje.neprazno("Naslov"));
        Polje godina = new Polje(Polje.cijeliBroj("Godina", 1000, trenutnaGodina));
        Polje autor = new Polje(Polje.neprazno("Autor"));
        Polje isbn = new Polje(t -> {
            String greska = Polje.neprazno("ISBN").apply(t);
            if (greska != null) {
                return greska;
            }
            if (!uredjivanje && katalog.pronadiPoIsbn(t.trim()).isPresent()) {
                return "Knjiga s tim ISBN-om već postoji.";
            }
            return null;
        });
        Polje stranice = new Polje(Polje.cijeliBroj("Broj stranica", 1, 100_000));
        Polje zanr = new Polje(t -> null); // žanr je neobavezan (prazno = "Nepoznato")
        Polje brojIzdanja = new Polje(Polje.cijeliBroj("Broj izdanja", 1, 100_000));
        Polje mjesec = new Polje(Polje.cijeliBroj("Mjesec", 1, 12));
        Polje trajanje = new Polje(Polje.cijeliBroj("Trajanje (min)", 1, 10_000));
        Polje redatelj = new Polje(Polje.neprazno("Redatelj"));

        List<Red> redovi = new ArrayList<>();
        redovi.add(new Red(null, new Label("Naslov"), naslov));
        redovi.add(new Red(null, new Label("Godina izdanja"), godina));
        redovi.add(new Red(KNJIGA, new Label("Autor"), autor));
        redovi.add(new Red(KNJIGA, new Label("ISBN"), isbn));
        redovi.add(new Red(KNJIGA, new Label("Broj stranica"), stranice));
        redovi.add(new Red(KNJIGA, new Label("Žanr"), zanr));
        redovi.add(new Red(CASOPIS, new Label("Broj izdanja"), brojIzdanja));
        redovi.add(new Red(CASOPIS, new Label("Mjesec izdanja (1-12)"), mjesec));
        redovi.add(new Red(DVD_VRSTA, new Label("Trajanje (min)"), trajanje));
        redovi.add(new Red(DVD_VRSTA, new Label("Redatelj"), redatelj));

        GridPane mreza = new GridPane();
        mreza.setHgap(10);
        mreza.setVgap(8);
        mreza.setPadding(new Insets(16));
        mreza.add(new Label("Vrsta"), 0, 0);
        mreza.add(vrsta, 1, 0);
        int redak = 1;
        for (Red r : redovi) {
            mreza.add(r.oznaka(), 0, redak);
            mreza.add(r.polje().cvor(), 1, redak);
            redak++;
        }
        mreza.getColumnConstraints().addAll(
                new javafx.scene.layout.ColumnConstraints(160),
                new javafx.scene.layout.ColumnConstraints(320));
        dijalog.getDialogPane().setContent(mreza);
        Tema.primijeni(dijalog.getDialogPane());

        // Prikaži samo polja koja vrijede za odabranu vrstu
        Runnable prikaziPolja = () -> {
            for (Red r : redovi) {
                boolean vidljivo = r.vrijediZa(vrsta.getValue());
                for (Node n : List.of(r.oznaka(), r.polje().cvor())) {
                    n.setVisible(vidljivo);
                    n.setManaged(vidljivo);
                }
            }
            dijalog.getDialogPane().getScene().getWindow().sizeToScene();
        };
        vrsta.valueProperty().addListener((o, a, b) -> prikaziPolja.run());
        dijalog.setOnShown(e -> prikaziPolja.run());

        // Gumb Spremi je onemogućen dok neko vidljivo polje nije ispravno
        List<Observable> ovisnosti = new ArrayList<>();
        ovisnosti.add(vrsta.valueProperty());
        redovi.forEach(r -> ovisnosti.add(r.polje().valjanoProperty()));
        BooleanBinding sveValjano = Bindings.createBooleanBinding(
                () -> redovi.stream()
                        .filter(r -> r.vrijediZa(vrsta.getValue()))
                        .allMatch(r -> r.polje().jeValjano()),
                ovisnosti.toArray(new Observable[0]));
        dijalog.getDialogPane().lookupButton(spremi).disableProperty().bind(sveValjano.not());

        // Pri uređivanju: popuni polja; vrsta i ISBN se ne mijenjaju.
        // Hijerarhija je sealed, pa switch s uzorcima ne treba default granu.
        if (uredjivanje) {
            naslov.postavi(postojeca.getNaslov());
            godina.postavi(String.valueOf(postojeca.getGodinaIzdanja()));
            vrsta.setDisable(true);
            switch (postojeca) {
                case Knjiga k -> {
                    vrsta.setValue(KNJIGA);
                    autor.postavi(k.getAutor());
                    isbn.postavi(k.getIsbn());
                    isbn.onemoguci(true);
                    stranice.postavi(String.valueOf(k.getBrojStranica()));
                    zanr.postavi(k.getZanr());
                }
                case Casopis c -> {
                    vrsta.setValue(CASOPIS);
                    brojIzdanja.postavi(String.valueOf(c.getBrojIzdanja()));
                    mjesec.postavi(String.valueOf(c.getMjesecIzdanja()));
                }
                case DVD d -> {
                    vrsta.setValue(DVD_VRSTA);
                    trajanje.postavi(String.valueOf(d.getTrajanjeMinuta()));
                    redatelj.postavi(d.getRedatelj());
                }
            }
        }

        dijalog.setResultConverter(gumb -> {
            if (gumb != spremi) {
                return null;
            }
            try {
                int g = Integer.parseInt(godina.tekst());
                return switch (vrsta.getValue()) {
                    case KNJIGA -> {
                        Knjiga k = uredjivanje ? (Knjiga) postojeca
                                : new Knjiga(naslov.tekst(), g, autor.tekst(), isbn.tekst(),
                                Integer.parseInt(stranice.tekst()), zanr.tekst());
                        if (uredjivanje) {
                            k.setNaslov(naslov.tekst());
                            k.setGodinaIzdanja(g);
                            k.setAutor(autor.tekst());
                            k.setBrojStranica(Integer.parseInt(stranice.tekst()));
                            k.setZanr(zanr.tekst());
                        }
                        yield k;
                    }
                    case CASOPIS -> {
                        Casopis c = uredjivanje ? (Casopis) postojeca
                                : new Casopis(naslov.tekst(), g,
                                Integer.parseInt(brojIzdanja.tekst()), Integer.parseInt(mjesec.tekst()));
                        if (uredjivanje) {
                            c.setNaslov(naslov.tekst());
                            c.setGodinaIzdanja(g);
                            c.setBrojIzdanja(Integer.parseInt(brojIzdanja.tekst()));
                            c.setMjesecIzdanja(Integer.parseInt(mjesec.tekst()));
                        }
                        yield c;
                    }
                    default -> {
                        DVD d = uredjivanje ? (DVD) postojeca
                                : new DVD(naslov.tekst(), g, Integer.parseInt(trajanje.tekst()), redatelj.tekst());
                        if (uredjivanje) {
                            d.setNaslov(naslov.tekst());
                            d.setGodinaIzdanja(g);
                            d.setTrajanjeMinuta(Integer.parseInt(trajanje.tekst()));
                            d.setRedatelj(redatelj.tekst());
                        }
                        yield d;
                    }
                };
            } catch (RuntimeException e) {
                Dijalozi.greska(e);
                return null;
            }
        });

        return dijalog.showAndWait();
    }
}