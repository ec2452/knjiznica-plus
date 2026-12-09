# Knjižnica+

Desktop aplikacija za vođenje male knjižnice: katalog publikacija (knjige, časopisi, DVD-i), članovi, posudbe i vraćanja s obračunom zakasnina te izvještaji. Napisana u **Javi 21** s **JavaFX** sučeljem i **SQLite** bazom, kao projekt kolegija *Programiranje u Javi*.

| Katalog | Članovi |
|---|---|
| ![Katalog](docs/slike/katalog.png) | ![Članovi](docs/slike/clanovi.png) |
| **Posudbe** (crveno = u kašnjenju) | **Izvještaji** |
| ![Posudbe](docs/slike/posudbe.png) | ![Izvještaji](docs/slike/izvjestaji.png) |

## Mogućnosti

- **Katalog:** dodavanje, uređivanje i brisanje knjiga, časopisa i DVD-a; pretraga po naslovu i autoru, filtar po vrsti, sortiranje klikom na zaglavlje.
- **Članovi:** registracija s ugrađenom provjerom unosa (ime, prezime, e-pošta), tri vrste članstva s različitom zakasninom, prikaz aktivnih posudbi odabranog člana.
- **Posudbe:** posudi i vrati, ograničenje broja istodobnih posudbi, rok ovisan o vrsti publikacije, automatski obračun zakasnine, crveno označeni redovi u kašnjenju.
- **Izvještaji:** stupčasti grafikon najposuđivanijih naslova, kružni grafikon po vrsti publikacije, izvoz kataloga u CSV i izvještaj o posudbama u TXT.
- **Podaci:** trajna pohrana u SQLite bazu, uvoz i izvoz CSV-a, sigurnosna kopija i vraćanje (Datoteka izbornik).
- **Pozadinski poslovi:** uvoz velikog kataloga s trakom napretka i gumbom *Otkaži*, periodična provjera kašnjenja, a sučelje ostaje responzivno.

## Pokretanje

Potrebno: **JDK 21 ili noviji** i **Maven 3.9+**. Ostalo (JavaFX, SQLite, JUnit) Maven povlači sam.

```bash
mvn javafx:run      # pokreće aplikaciju
mvn test            # pokreće sve testove
mvn clean verify    # čista izgradnja + testovi
```

U IntelliJ IDEA: otvori `pom.xml` kao projekt, pa pokreni klasu `hr.knjiznica.Main`. Mapa `src/main/resources` mora biti označena kao *Resources Root*.

Baza se sama stvara pri prvom pokretanju u `podaci/knjiznica.db`. Postavke (limit posudbi, mapa izvještaja) nalaze se u `knjiznica.properties`.

Za brzo punjenje primjerima pokreni `hr.knjiznica.demo.PocetniPodaci` (40 knjiga i 40 članova) dok je aplikacija zatvorena.

## Struktura projekta

```
src/main/java/hr/knjiznica/
├── Main.java                 ulazna točka (JavaFX Application)
├── model/                    domena: Publikacija (apstraktna), Knjiga, Casopis, DVD,
│                             Clan, VrstaClana (enum), Posudba, Zaduzivo (sučelje)
├── exception/                vlastite iznimke (hijerarhija iz KnjiznicaException)
├── service/                  poslovna logika: KatalogServis, ClanServis, PosudbaServis
├── repository/               pristup podacima: Repository<T,ID>, MemorijskiRepository,
│                             Jdbc*Repository, KnjiznicaBaza
├── io/                       CSV uvoz/izvoz, sigurnosna kopija, izvještaji, postavke
├── concurrent/               pozadinske niti i zadaci
├── ui/                       JavaFX ekrani, dijalozi, validacija, KnjiznicaKontekst
├── util/                     generičke klase i metode, DatabaseConnection, TestniPodaci
└── demo/                     konzolne demonstracije pojedinih koraka kolegija i PocetniPodaci
src/main/resources/knjiznica.css   jedinstvena tema sučelja
src/test/java/                     JUnit 5 testovi po paketima
```

## Teme kolegija i gdje su u kodu

| Tema | Gdje pogledati |
|---|---|
| **Klase i objekti, enkapsulacija** | `model/Clan`, `model/Publikacija` (privatna polja, validacija u settere), `Posudba` |
| **OOP: nasljeđivanje, apstrakcija, polimorfizam, sučelja** | `Publikacija` (apstraktna) → `Knjiga`, `Casopis`, `DVD`; sučelje `Zaduzivo`; polimorfna `maksimalniDaniPosudbe()`; `VrstaClana` (enum s poljima) |
| **Kolekcije i streamovi** | `service/KatalogServis`, `PosudbaServis` (`List`, `Set`/`HashSet`/`TreeSet`, `Map`, `Deque`/`ArrayDeque` kao red čekanja po publikaciji; grupiranje i sortiranje streamovima), `topNajposudivanijih`, `posudbePoVrstiPublikacije`, `posudbePoClanu` |
| **Iznimke** | `exception/` (provjerene i neprovjerene, zajednička osnova `KnjiznicaException`), `ui/PorukeGresaka` (iznimka → poruka korisniku) |
| **Dokumentacija (Javadoc)** | Javadoc na javnim klasama i metodama; `mvn javadoc:javadoc` |
| **Generika** | `util/GenerickeMetode` (ograničeni tipovi, wildcard `? extends` / `? super`), `util/Par<A,B>`, `util/Rezultat<T>`, `repository/Repository<T,ID>`, `MemorijskiRepository<T,ID>` |
| **Datoteke (I/O)** | `io/CsvUvoz`, `CsvIzvoz`, `IzvjestajPisac`, `SigurnosnaKopija` (serijalizacija), `Postavke` (`.properties`), NIO `Path`/`Files`, try-with-resources |
| **JavaFX** | `ui/` : `GlavniProzor`, `KatalogEkran`, `ClanoviEkran`, `PosudbeEkran`, `IzvjestajiEkran`; `ObservableList`, `FilteredList`/`SortedList`, binding svojstava, dijalozi, grafikoni, CSS tema |
| **JDBC** | `repository/Jdbc*Repository`, `util/DatabaseConnection` (shema s `PRIMARY KEY`, `UNIQUE`, `CHECK`, strani ključevi, indeksi), `PreparedStatement`, mapiranje redaka u objekte |
| **Višenitnost** | `concurrent/`: `PozadinskiZadaci` (ExecutorService), `ProvjeraZakasnina` (ScheduledExecutorService), `UvozKatalogaZadatak` (JavaFX `Task` s napretkom i otkazivanjem), `ImenovaneNiti`; `ReentrantLock` u `PosudbaServis`; `Platform.runLater` za povratak na UI nit |
| **Testiranje** | `src/test/java`: JUnit 5, `@TempDir`, testovi iznimki, I/O, JDBC i višenitnosti |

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
- Posuđenu publikaciju nije moguće ponovno posuditi dok se ne vrati; član se može staviti u **red čekanja** (prvi iz reda ima prednost).

## Testovi

```bash
mvn test
```

Testovi su podijeljeni po paketima: iznimke, servisi, generika, datoteke (uključujući CSV s greškama), JDBC repozitoriji na privremenoj bazi i višenitnost (utrka na istoj publikaciji, prekid uvoza, nastavak provjere nakon greške).

## Poznata ograničenja

- Stanje se drži u memoriji i zapisuje u bazu, pa u slučaju greške pri zapisu memorija može privremeno odstupati od baze (korisnik dobiva upozorenje).
- Identifikatori objekata dodjeljuju se brojačem u modelu; kod vraćanja iz kopije brojač se usklađuje.
- Sučelje je izgrađeno u kodu (bez FXML-a).

## Autor

Ema Čurla