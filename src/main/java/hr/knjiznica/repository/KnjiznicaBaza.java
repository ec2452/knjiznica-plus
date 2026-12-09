package hr.knjiznica.repository;

import hr.knjiznica.exception.NeispravanUnosException;
import hr.knjiznica.exception.PristupBaziException;
import hr.knjiznica.model.Clan;
import hr.knjiznica.model.Posudba;
import hr.knjiznica.model.Publikacija;
import hr.knjiznica.service.ClanServis;
import hr.knjiznica.service.KatalogServis;
import hr.knjiznica.service.PosudbaServis;
import hr.knjiznica.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static hr.knjiznica.repository.JdbcPomocnik.greska;
import static hr.knjiznica.repository.JdbcPomocnik.ponisti;

/**
 * Pročelje (fasada) prema bazi: drži tri repozitorija i omogućuje da se cijelo stanje
 * servisa spremi u bazu ili iz nje učita.
 *
 * <p>Redovi čekanja se NE spremaju u bazu (ostaju samo u memoriji).
 *
 * <p><b>Višenitnost:</b> sama nema promjenjivo stanje; pozivi spremiSve i ucitajSve trebaju se
 * izvoditi s jedne niti u isto vrijeme, jer čitaju kolekcije servisa.
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class KnjiznicaBaza {

    private final DatabaseConnection baza;
    private final JdbcPublikacijaRepository publikacije;
    private final JdbcClanRepository clanovi;
    private final JdbcPosudbaRepository posudbe;

    /**
     * Pri stvaranju osigurava da tablice postoje (prvo pokretanje stvara bazu).
     *
     * @param baza izvor veza prema bazi
     * @throws PristupBaziException ako se baza ne može otvoriti ili shema stvoriti
     */
    public KnjiznicaBaza(DatabaseConnection baza) throws PristupBaziException {
        this.baza = baza;
        baza.inicijaliziraj();
        this.publikacije = new JdbcPublikacijaRepository(baza);
        this.clanovi = new JdbcClanRepository(baza);
        this.posudbe = new JdbcPosudbaRepository(baza, publikacije, clanovi);
    }

    /**
     * Vraća repozitorij publikacija.
     *
     * @return repozitorij publikacija
     */
    public JdbcPublikacijaRepository publikacije() {
        return publikacije;
    }

    /**
     * Vraća repozitorij članova.
     *
     * @return repozitorij članova
     */
    public JdbcClanRepository clanovi() {
        return clanovi;
    }

    /**
     * Vraća repozitorij posudbi.
     *
     * @return repozitorij posudbi
     */
    public JdbcPosudbaRepository posudbe() {
        return posudbe;
    }

    /**
     * Sprema (dodaje ili ažurira) cijelo stanje servisa u JEDNOJ transakciji, grupnim izvršavanjem.
     * Redoslijed je bitan zbog stranih ključeva: prvo publikacije i članovi, pa posudbe.
     * Brisanje iz memorije se ovdje NE prenosi u bazu; za to služi deleteById.
     *
     * @param katalog katalog čije se publikacije spremaju
     * @param clanServis članovi koji se spremaju
     * @param posudbaServis posudbe koje se spremaju
     * @throws PristupBaziException ako spremanje ne uspije (transakcija se poništava)
     */
    public void spremiSve(KatalogServis katalog, ClanServis clanServis, PosudbaServis posudbaServis)
            throws PristupBaziException {
        try (Connection veza = baza.otvori()) {
            veza.setAutoCommit(false);
            try {
                publikacije.saveAll(veza, katalog.getSve());
                clanovi.saveAll(veza, clanServis.sviClanovi());
                posudbe.saveAll(veza, posudbaServis.svePosudbe());
                veza.commit();
            } catch (SQLException | PristupBaziException | RuntimeException e) {
                ponisti(veza, e);
                throw e;
            }
        } catch (SQLException e) {
            throw greska("Spremanje stanja u bazu nije uspjelo", e);
        }
    }

    /**
     * Zamjenjuje sadržaj servisa onim što je u bazi.
     *
     * @param katalog katalog koji se puni iz baze
     * @param clanServis popis članova koji se puni iz baze
     * @param posudbaServis posudbe koje se pune iz baze
     * @throws PristupBaziException ako čitanje ne uspije ili podaci u bazi nisu valjani
     */
    public void ucitajSve(KatalogServis katalog, ClanServis clanServis, PosudbaServis posudbaServis)
            throws PristupBaziException {
        List<Publikacija> svePublikacije = publikacije.findAll();
        List<Clan> sviClanovi = clanovi.findAll();

        Map<Integer, Publikacija> publikacijePoId = new HashMap<>();
        svePublikacije.forEach(p -> publikacijePoId.put(p.getId(), p));
        Map<Integer, Clan> clanoviPoId = new HashMap<>();
        sviClanovi.forEach(c -> clanoviPoId.put(c.getId(), c));
        List<Posudba> svePosudbe = posudbe.findAll(publikacijePoId, clanoviPoId);

        try {
            katalog.isprazni();
            svePublikacije.forEach(katalog::dodaj);
            clanServis.isprazni();
            sviClanovi.forEach(clanServis::dodajPostojeceg);
            posudbaServis.obnovi(svePosudbe, Map.of());
        } catch (NeispravanUnosException e) {
            throw new PristupBaziException("Podaci u bazi nisu valjani: " + e.getMessage(), e);
        }
    }
}