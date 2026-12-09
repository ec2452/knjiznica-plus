package hr.knjiznica.repository;

import hr.knjiznica.exception.NeispravanUnosException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Generička implementacija koja entitete čuva u memoriji.
 * Napisana je jednom i vrijedi za bilo koji tip entiteta i ključa.
 *
 * <p>{@link LinkedHashMap} čuva redoslijed spremanja, a traženje po ključu je brzo.
 *
 * <p><b>Višenitnost:</b> nije sigurna za istodobni pristup (obična {@link LinkedHashMap}).
 *
 * @param <T>  tip entiteta
 * @param <ID> tip ključa
 * @author Ema Čurla
 * @version 1.0
 */
public class MemorijskiRepository<T, ID> implements Repository<T, ID> {

    private final Map<ID, T> podaci = new LinkedHashMap<>();
    private final Function<T, ID> izvlacenjeKljuca;

    /**
     * Stvara prazan repozitorij.
     *
     * @param izvlacenjeKljuca funkcija koja iz entiteta izvlači ključ (npr. {@code Clan::getId})
     */
    public MemorijskiRepository(Function<T, ID> izvlacenjeKljuca) {
        this.izvlacenjeKljuca = izvlacenjeKljuca;
    }

    // Preinake nemaju "throws": implementacija smije deklarirati MANJE iznimki od sučelja.

    @Override
    public T save(T entitet) {
        if (entitet == null) {
            throw new NeispravanUnosException("Entitet ne smije biti prazan.");
        }
        podaci.put(izvlacenjeKljuca.apply(entitet), entitet);
        return entitet;
    }

    @Override
    public Optional<T> findById(ID id) {
        return Optional.ofNullable(podaci.get(id));
    }

    @Override
    public List<T> findAll() {
        return List.copyOf(podaci.values()); // nepromjenjiva kopija
    }

    @Override
    public boolean deleteById(ID id) {
        return podaci.remove(id) != null;
    }

    @Override
    public long count() {
        return podaci.size();
    }

    @Override
    public boolean existsById(ID id) {
        return podaci.containsKey(id);
    }
}