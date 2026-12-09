package hr.knjiznica.demo;

import hr.knjiznica.model.Knjiga;
import hr.knjiznica.model.VrstaClana;
import hr.knjiznica.ui.KnjiznicaKontekst;

/**
 * Jednokratno puni bazu s 40 knjiga i 40 članova.
 * Pokreni ga (desni klik > Run 'PocetniPodaci.main()') dok je aplikacija ZATVORENA.
 * Ako neka knjiga (ISBN) ili član već postoji, preskoči se i ide se dalje.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class PocetniPodaci {
/** Samo za pokretanje iz naredbenog retka; objekt se ne stvara. */
private PocetniPodaci() {
}

    // naslov, autor, godina, broj stranica, žanr
    private static final String[][] KNJIGE = {
            {"Zločin i kazna", "Fjodor Dostojevski", "1866", "671", "Roman"},
            {"Braća Karamazovi", "Fjodor Dostojevski", "1880", "824", "Roman"},
            {"Rat i mir", "Lav Tolstoj", "1869", "1225", "Roman"},
            {"Ana Karenjina", "Lav Tolstoj", "1877", "864", "Roman"},
            {"Proces", "Franz Kafka", "1925", "255", "Roman"},
            {"Preobrazba", "Franz Kafka", "1915", "96", "Novela"},
            {"Stranac", "Albert Camus", "1942", "123", "Roman"},
            {"Kuga", "Albert Camus", "1947", "308", "Roman"},
            {"1984", "George Orwell", "1949", "328", "Distopija"},
            {"Životinjska farma", "George Orwell", "1945", "112", "Satira"},
            {"Vrli novi svijet", "Aldous Huxley", "1932", "311", "Distopija"},
            {"Veliki Gatsby", "F. Scott Fitzgerald", "1925", "180", "Roman"},
            {"Starac i more", "Ernest Hemingway", "1952", "127", "Novela"},
            {"Sto godina samoće", "Gabriel Garcia Marquez", "1967", "417", "Roman"},
            {"Ljubav u doba kolere", "Gabriel Garcia Marquez", "1985", "348", "Roman"},
            {"Gospodar prstenova", "J. R. R. Tolkien", "1954", "1178", "Fantastika"},
            {"Hobit", "J. R. R. Tolkien", "1937", "310", "Fantastika"},
            {"Harry Potter i kamen mudraca", "J. K. Rowling", "1997", "223", "Fantastika"},
            {"Mali princ", "Antoine de Saint-Exupery", "1943", "96", "Bajka"},
            {"Don Quijote", "Miguel de Cervantes", "1605", "992", "Roman"},
            {"Ponos i predrasude", "Jane Austen", "1813", "432", "Roman"},
            {"Jane Eyre", "Charlotte Bronte", "1847", "532", "Roman"},
            {"Orkanski visovi", "Emily Bronte", "1847", "416", "Roman"},
            {"Dracula", "Bram Stoker", "1897", "418", "Horor"},
            {"Frankenstein", "Mary Shelley", "1818", "280", "Horor"},
            {"Dorian Gray", "Oscar Wilde", "1890", "254", "Roman"},
            {"Egzorcist", "William Peter Blatty", "1971", "340", "Horor"},
            {"Kako je propao Hrvatski sabor", "Miroslav Krleza", "1932", "190", "Drama"},
            {"Povratak Filipa Latinovicza", "Miroslav Krleza", "1932", "310", "Roman"},
            {"Zlatarevo zlato", "August Senoa", "1871", "150", "Roman"},
            {"Gospoda Glembajevi", "Miroslav Krleza", "1928", "120", "Drama"},
            {"Ciganin, ali najljepsi", "Ivan Kusan", "1953", "210", "Roman"},
            {"Koko i duhovi", "Ivan Kusan", "1958", "185", "Roman"},
            {"Priče iz davnine", "Ivana Brlic-Mazuranic", "1916", "170", "Bajka"},
            {"Ime ruže", "Umberto Eco", "1980", "592", "Roman"},
            {"Parfem", "Patrick Suskind", "1985", "263", "Roman"},
            {"Alkemicar", "Paulo Coelho", "1988", "208", "Roman"},
            {"Lovac na zmajeve", "Khaled Hosseini", "2003", "371", "Roman"},
            {"Da Vincijev kod", "Dan Brown", "2003", "454", "Triler"},
            {"Djevojka s tetovazom zmaja", "Stieg Larsson", "2005", "533", "Triler"}
    };

    private static final String[] IMENA = {"Ana", "Marko", "Ivana", "Luka", "Petra", "Ivan", "Marija", "Josip",
            "Lucija", "Matej", "Nina", "Filip", "Sara", "Karlo", "Eva", "Dino", "Lana", "Toni", "Mia", "Fran"};
    private static final String[] PREZIMENA = {"Horvat", "Kovacevic", "Babic", "Maric", "Juric", "Novak",
            "Knezevic", "Vukovic", "Maras", "Pavlovic", "Tomic", "Matic", "Peric", "Bozic", "Radic",
            "Soldo", "Grgic", "Zupan", "Loncar", "Barisic"};

    /**
     * Puni bazu početnim podacima (40 knjiga i 40 članova) dok je aplikacija zatvorena.
     *
     * @param args argumenti naredbenog retka (ne koriste se)
     * @throws Exception ako demonstracija naiđe na grešku (baza, datoteka, niti)
     */
    public static void main(String[] args) throws Exception {
        KnjiznicaKontekst kontekst = KnjiznicaKontekst.otvori();

        int knjiga = 0;
        for (int i = 0; i < KNJIGE.length; i++) {
            String[] k = KNJIGE[i];
            try {
                kontekst.dodajPublikaciju(new Knjiga(k[0], Integer.parseInt(k[2]), k[1],
                        String.format("978-953-%04d-%02d-0", 1000 + i, i), Integer.parseInt(k[3]), k[4]));
                knjiga++;
            } catch (Exception e) {
                System.out.println("Preskačem knjigu '" + k[0] + "': " + e.getMessage());
            }
        }

        VrstaClana[] vrste = VrstaClana.values();
        int clanova = 0;
        for (int i = 0; i < 40; i++) {
            String ime = IMENA[i % IMENA.length];
            String prezime = PREZIMENA[(i * 7 + i / 20) % PREZIMENA.length];
            String email = (ime + "." + prezime + (i + 1) + "@mail.hr").toLowerCase();
            try {
                kontekst.registrirajClana(ime, prezime, email, vrste[i % vrste.length]);
                clanova++;
            } catch (Exception e) {
                System.out.println("Preskačem člana " + email + ": " + e.getMessage());
            }
        }

        System.out.println("Dodano knjiga: " + knjiga + ", članova: " + clanova);
        System.exit(0);   // JavaFX/pozadinske niti ne drže program otvorenim
    }
}