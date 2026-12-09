# Knjižnica+

Desktop aplikacija za vođenje male knjižnice: katalog publikacija (knjige, časopisi, DVD-i), članovi, posudbe s produljenjem i vraćanjem te obračunom zakasnina i izvještaji. Napisana u **Javi 21** s **JavaFX** sučeljem i **SQLite** bazom, kao projekt kolegija *Programiranje u Javi*.

| Katalog | Članovi |
|---|---|
| ![Katalog](docs/slike/katalog.png) | ![Članovi](docs/slike/clanovi.png) |
| **Posudbe** (crveno = u kašnjenju) | **Izvještaji** |
| ![Posudbe](docs/slike/posudbe.png) | ![Izvještaji](docs/slike/izvjestaji.png) |

## Mogućnosti

- **Katalog:** dodavanje, uređivanje i brisanje knjiga, časopisa i DVD-a; pretraga po naslovu i autoru, filtar po vrsti, sortiranje klikom na zaglavlje.
- **Članovi:** registracija s ugrađenom provjerom unosa (ime, prezime, e-pošta), tri vrste članstva s različitom zakasninom, **pretraga članova** (ime, e-pošta, vrsta) i prikaz aktivnih posudbi odabranog člana.
- **Posudbe:** posudi, vrati i **produlji**; ograničenje broja istodobnih posudbi, rok ovisan o vrsti publikacije, automatski obračun zakasnine, crveno označeni redovi u kašnjenju.
- **Izvještaji:** stupčasti grafikon najposuđivanijih naslova, kružni grafikon po vrsti publikacije, izvoz kataloga u CSV i izvještaj o posudbama u TXT.
- **Podaci:** trajna pohrana u SQLite bazu, uvoz i izvoz CSV-a, sigurnosna kopija i vraćanje (izbornik *Datoteka*).
- **Izgled:** svijetla i **tamna tema** (izbornik *Prikaz*, pamti se između pokretanja), ikone u izborniku i prečaci na tipkovnici (Ctrl+O uvoz, Ctrl+E izvoz, Ctrl+S spremi kopiju, Ctrl+R vrati kopiju, Ctrl+D tamna tema).
- **Pozadinski poslovi:** uvoz velikog kataloga s trakom napretka i gumbom *Otkaži*, periodična provjera kašnjenja, a sučelje ostaje responzivno.
- **Dnevnik rada:** događaji i greške zapisuju se u `podaci/knjiznica.log` (`java.util.logging`, rotacija 3 × 1 MB).

## Pokretanje

Potrebno: **JDK 21 ili noviji** i Maven (IntelliJ IDEA ima ugrađen). JavaFX, SQLite i JUnit Maven povlači sam.

```bash
mvn javafx:run      # pokreće aplikaciju
mvn test            # pokreće sve testove (+ izvještaj pokrivenosti JaCoCo)
mvn clean verify    # čista izgradnja + testovi + izvedivi JAR
mvn javadoc:javadoc # dokumentacija u target/site/apidocs/index.html
```

U IntelliJ IDEA: otvori `pom.xml` kao projekt, pa pokreni klasu `hr.knjiznica.Main`. Mapa `src/main/resources` mora biti označena kao *Resources Root*. Ako Maven nije na PATH-u, iste ciljeve pokreni iz panela **Maven → Lifecycle**.

Baza se sama stvara pri prvom pokretanju u `podaci/knjiznica.db`. Postavke (limit posudbi, mapa izvještaja) nalaze se u `knjiznica.properties`.

Za brzo punjenje primjerima pokreni `hr.knjiznica.demo.PocetniPodaci` (40 knjiga i 40 članova) dok je aplikacija zatvorena.

### Pokretanje bez IDE-a

`mvn package` (ili `verify`) stvara **`target/knjiznica-plus.jar`** sa svim ovisnostima (JavaFX, SQLite):

```bash
java -jar target/knjiznica-plus.jar
```

Glavna klasa JAR-a je `Pokretac`, a ne `Main`: JavaFX odbija pokrenuti JAR čija glavna klasa nasljeđuje `Application`, pa `Pokretac` samo proslijedi poziv u `Main`.

Aplikacija s ugrađenim Javom (radi i bez instalirane Jave), iz korijena projekta u PowerShellu:

```powershell
mkdir target\ulaz
copy target\knjiznica-plus.jar target\ulaz\
& "<putanja do JDK-a>\bin\jpackage.exe" --type app-image --name KnjiznicaPlus --input target\ulaz --main-jar knjiznica-plus.jar --main-class hr.knjiznica.Pokretac --dest target\paket --java-options "-Dfile.encoding=UTF-8"
```

Rezultat je mapa `target\paket\KnjiznicaPlus` (pokreće se s `KnjiznicaPlus.exe`).

## Struktura projekta

```
src/main/java/hr/knjiznica/
├── Main.java                 JavaFX Application (pokretanje, dnevnik, zatvaranje)
├── Pokretac.java             ulazna točka izvedivog JAR-a (poziva Main)
├── model/                    domena: Publikacija (apstraktna, sealed) → Knjiga, Casopis, DVD;
│                             Clan, VrstaClana (enum), Posudba, Zaduzivo (sučelje)
├── exception/                vlastite iznimke (hijerarhija iz KnjiznicaException)
├── service/                  poslovna logika: KatalogServis, ClanServis, PosudbaServis
├── repository/               pristup podacima: Repository<T,ID>, MemorijskiRepository,
│                             Jdbc*Repository, KnjiznicaBaza
├── io/                       CSV uvoz/izvoz, sigurnosna kopija, izvještaji, postavke
├── concurrent/               pozadinske niti i zadaci
├── ui/                       JavaFX: ekrani, ClanoviKontroler (FXML), dijalozi, validacija,
│                             Tema, Ikone, KnjiznicaKontekst
├── util/                     generičke klase i metode, Dnevnik (logiranje), DatabaseConnection
└── demo/                     konzolne demonstracije pojedinih koraka kolegija i PocetniPodaci
src/main/resources/
├── knjiznica.css             svijetla tema (osnovni stil)
├── knjiznica-tamna.css       tamna tema (preglasava boje osnovnog stila)
└── fxml/clanovi.fxml         izgled ekrana "Članovi" (view)
src/test/java/                JUnit 5 testovi po paketima
```

## Teme kolegija i gdje su u kodu

| Tema | Gdje pogledati |
|---|---|
| **Klase i objekti, enkapsulacija** | `model/Clan`, `model/Publikacija` (privatna polja, validacija u settere), `Posudba` |
| **OOP: nasljeđivanje, apstrakcija, polimorfizam, sučelja** | `Publikacija` (apstraktna) → `Knjiga`, `Casopis`, `DVD`; sučelje `Zaduzivo`; polimorfna `maksimalniDaniPosudbe()`; `VrstaClana` (enum s poljima) |
| **Moderni Java (sealed, switch s uzorcima)** | `Publikacija` je `sealed ... permits Knjiga, Casopis, DVD`; `KatalogEkran.autor()/vrsta()`, `JdbcPublikacijaRepository`, `CsvIzvoz` koriste `switch` s uzorcima bez `default` grane, pa kompajler provjerava da su pokrivene sve vrste |
| **Kolekcije i streamovi** | `service/KatalogServis`, `PosudbaServis` (`List`, `Set`/`HashSet`/`TreeSet`, `Map`, `Deque`/`ArrayDeque` kao red čekanja po publikaciji; grupiranje i sortiranje streamovima), `topNajposudivanijih`, `posudbePoVrstiPublikacije`, `posudbePoClanu` |
| **Iznimke** | `exception/` (provjerene i neprovjerene, zajednička osnova `KnjiznicaException`), `ui/PorukeGresaka` (iznimka → poruka korisniku) |
| **Dokumentacija (Javadoc)** | Javadoc na javnim klasama i metodama; `mvn javadoc:javadoc` |
| **Generika** | `util/GenerickeMetode` (ograničeni tipovi, wildcard `? extends` / `? super`), `util/Par<A,B>`, `util/Rezultat<T>`, `repository/Repository<T,ID>`, `MemorijskiRepository<T,ID>` |
| **Datoteke (I/O)** | `io/CsvUvoz`, `CsvIzvoz`, `IzvjestajPisac`, `SigurnosnaKopija` (serijalizacija), `Postavke` (`.properties`), NIO `Path`/`Files`, try-with-resources |
| **Logiranje** | `util/Dnevnik` (`java.util.logging`: konzola + datoteka s rotacijom, vlastiti `Formatter`); `KnjiznicaKontekst`, `GlavniProzor` bilježe događaje i greške |
| **JavaFX** | `ui/`: `GlavniProzor`, `KatalogEkran`, `PosudbeEkran`, `IzvjestajiEkran`; ekran *Članovi* u **FXML-u** (`fxml/clanovi.fxml` + `ClanoviKontroler`, MVC); `ObservableList`, `FilteredList`/`SortedList`, binding svojstava, dijalozi, grafikoni, CSS teme (`Tema`) |
| **JDBC** | `repository/Jdbc*Repository`, `util/DatabaseConnection` (shema s `PRIMARY KEY`, `UNIQUE`, `CHECK`, strani ključevi, indeksi), `PreparedStatement`, mapiranje redaka u objekte |
| **Višenitnost** | `concurrent/`: `PozadinskiZadaci` (ExecutorService), `ProvjeraZakasnina` (ScheduledExecutorService), `UvozKatalogaZadatak` (JavaFX `Task` s napretkom i otkazivanjem), `ImenovaneNiti`; `ReentrantLock` u `PosudbaServis`; `Platform.runLater` za povratak na UI nit |
| **Testiranje** | `src/test/java`: JUnit 5, `@ParameterizedTest` za granične slučajeve, `@TempDir`, testovi iznimki, I/O, JDBC, višenitnosti i konteksta bez prozora; JaCoCo pokrivenost |
| **Alati za izgradnju** | `pom.xml`: Maven Surefire, JaCoCo, Javadoc i Shade plugin (izvedivi JAR); `jpackage` za aplikaciju s ugrađenim Javom |

## Arhitektura

```mermaid
flowchart LR
    UI["ui (JavaFX ekrani)"] --> K[KnjiznicaKontekst]
    K --> S["service (KatalogServis, ClanServis, PosudbaServis)"]
    K --> R["repository (Jdbc*Repository)"]
    R --> DB[(SQLite)]
    S --> M["model"]
    UI -.pozadinski poslovi.-> C["concurrent (Executor, Task)"]
    C --> IO["io (CSV, kopija, izvještaji)"]
```

Ekrani ne rade s bazom izravno: pozivaju `KnjiznicaKontekst`, koji mijenja stanje u servisima i odmah zapisuje promjenu u bazu. Dugotrajni poslovi (uvoz, izvoz, sigurnosna kopija) izvršavaju se u pozadini, a rezultat se na sučelje vraća preko `Platform.runLater`.

### Dijagram klasa (model i servisi)

![UML dijagram klasa](docs/slike/uml-klase.png)

### Baza podataka (ER dijagram)

![ER dijagram baze](docs/slike/er-baza.png)

Pravila (`CHECK`, `UNIQUE`, strani ključevi) provode se i u bazi, ne samo u Javi: duplikat ISBN-a ili e-pošte i brisanje člana ili publikacije s povijesti posudbi odbijaju se, a korisnik dobiva razumljivu poruku.

## Poslovna pravila

- **Rok posudbe** ovisi o vrsti publikacije: knjiga 21 dan, časopis 7 dana, DVD 3 dana.
- **Zakasnina** = broj dana kašnjenja × dnevni iznos za vrstu članstva: student 0,05 EUR, umirovljenik 0,05 EUR, redovni član 0,10 EUR po danu.
- **Limit:** član može istodobno imati najviše 5 posudbi (zadano; mijenja se u `knjiznica.properties`, ključ `limit.posudbi`).
- **Produljenje:** rok se produlji za osnovno trajanje posudbe te vrste (knjiga 21, časopis 7, DVD 3 dana), najviše **2 puta**. Nije moguće ako posudba kasni, ako je već vraćena ili ako netko čeka na publikaciju. Broj produljenja izvodi se iz razmaka između datuma posudbe i roka, pa shema baze nije promijenjena.
- Posuđenu publikaciju nije moguće ponovno posuditi dok se ne vrati; član se može staviti u **red čekanja** (prvi iz reda ima prednost).

## Testovi i pokrivenost

```bash
mvn test                      # testovi + izvještaj pokrivenosti
# izvještaj: target/site/jacoco/index.html
```

Posljednje pokretanje (`mvn clean verify`): **223 testa, svi prolaze**. Testovi su podijeljeni po paketima: model (granični slučajevi zakasnine, produljenje, `equals`/`compareTo`), iznimke, servisi (uključujući pravila produljenja), generika, datoteke (CSV s greškama), JDBC repozitoriji na privremenoj bazi, višenitnost (utrka na istoj publikaciji, prekid uvoza, nastavak provjere nakon greške), dnevnik te kontekst-sloj bez prozora (tok članova i produljenja do baze).

Pokrivenost JaCoCo (instrukcije / linije):

| Dio | Instrukcije | Linije |
|---|---|---|
| exception | 100 % | 100 % |
| io | 92 % | 92 % |
| util | 87 % | 88 % |
| repository | 81 % | 79 % |
| model | 79 % | 92 % |
| service | 72 % | 76 % |
| **Ukupno bez JavaFX sloja (`ui`)** | **82 %** | **84 %** |
| `ui` (JavaFX ekrani) | 9 % | 10 % |
| **Ukupno cijeli projekt** | **49 %** | **54 %** |

Poslovna logika i pristup podacima su dobro pokriveni, a sučelje nije: JavaFX ekrani testirani su ručno, a automatski samo kroz `KnjiznicaKontekst` i pravilo pretrage članova.

## Poznata ograničenja

- Stanje se drži u memoriji i zapisuje u bazu, pa u slučaju greške pri zapisu memorija može privremeno odstupati od baze (korisnik dobiva upozorenje).
- Identifikatori objekata dodjeljuju se brojačem u modelu; kod vraćanja iz kopije brojač se usklađuje.
- Ekran *Članovi* je u FXML-u, a *Katalog*, *Posudbe* i *Izvještaji* izgrađeni su u kodu.
- Sučelje nema automatske testove (npr. TestFX); provjereno je ručno.
- Abecedno sortiranje naslova ne poznaje hrvatska slova pa se Č, Š i Ž razvrstavaju iza Z (rješenje bi bio `java.text.Collator`).

## Autor

Ema Čurla

## Javadoc

Sve javne klase, sučelja, metode i konstruktori imaju komentar s opisom, `@param`, `@return` i `@throws`; na razini klase su `@author`, `@version`, svrha i, gdje je smisleno, napomena o višenitnosti. Provjera je uključena u pom (`<doclint>all</doclint>`), pa generator ispisuje svako nedostajuće objašnjenje.

Generiranje (IntelliJ terminal, Alt + F12):

```
mvn javadoc:javadoc
```

Rezultat je `target\site\apidocs\index.html` (otvori u pregledniku). Gotova kopija nalazi se u mapi `docs/apidocs`.
