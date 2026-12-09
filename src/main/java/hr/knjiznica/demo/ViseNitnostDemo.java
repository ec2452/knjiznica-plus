package hr.knjiznica.demo;

import hr.knjiznica.concurrent.*;
import java.lang.management.ManagementFactory;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Demonstracijska klasa za pokretanje iz naredbenog retka (nije dio aplikacije).
 *
 * @author Ema Čurla
 * @version 1.0
 */
public class ViseNitnostDemo {
/** Samo za pokretanje iz naredbenog retka; objekt se ne stvara. */
private ViseNitnostDemo() {
}

    // ---- Četiri verzije iste "posudbe zadnjeg primjerka" ----
    static class Nezasticena {
        int zaliha = 1;
        boolean posudi() throws InterruptedException {
            if (zaliha > 0) { Thread.sleep(20); zaliha--; return true; }
            return false;
        }
    }
    static class SynchronizedZaliha {
        int zaliha = 1;
        synchronized boolean posudi() throws InterruptedException {
            if (zaliha > 0) { Thread.sleep(20); zaliha--; return true; }
            return false;
        }
    }
    static class BravaZaliha {
        private final ReentrantLock brava = new ReentrantLock();
        int zaliha = 1;
        boolean posudi() throws InterruptedException {
            if (!brava.tryLock(2, TimeUnit.SECONDS)) return false;
            try {
                if (zaliha > 0) { Thread.sleep(20); zaliha--; return true; }
                return false;
            } finally { brava.unlock(); }
        }
    }
    static class AtomskaZaliha {
        final AtomicInteger zaliha = new AtomicInteger(1);
        boolean posudi() {
            while (true) {
                int t = zaliha.get();
                if (t <= 0) return false;
                if (zaliha.compareAndSet(t, t - 1)) return true;
            }
        }
    }

    interface Posudba { boolean posudi() throws Exception; }

    static int pokusaj(Posudba p, int niti) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger uspjesi = new AtomicInteger();
        List<Thread> lista = new ArrayList<>();
        for (int i = 0; i < niti; i++) {
            Thread t = new Thread(() -> {
                try { start.await(); if (p.posudi()) uspjesi.incrementAndGet(); }
                catch (Exception e) { Thread.currentThread().interrupt(); }
            }, "klijent-" + i);
            lista.add(t); t.start();
        }
        start.countDown();                       // svi kreću u istom trenutku
        for (Thread t : lista) t.join();
        return uspjesi.get();
    }

    /**
     * Pokreće demonstraciju višenitnosti: bazen niti, utrku na istoj publikaciji i zaštitu bravom.
     *
     * @param args argumenti naredbenog retka (ne koriste se)
     * @throws Exception ako demonstracija naiđe na grešku (baza, datoteka, niti)
     */
    public static void main(String[] args) throws Exception {
        System.out.println("=== 1. Pool, Callable, Future ===");
        try (PozadinskiZadaci pz = new PozadinskiZadaci(3)) {
            Future<Integer> f = pz.posalji(() -> { Thread.sleep(200); return 42; });
            System.out.println("Rezultat: " + f.get() + " (nit: " + Thread.currentThread().getName() + ")");
            Future<Integer> greska = pz.posalji(() -> { throw new IllegalStateException("puklo"); });
            try { greska.get(); }
            catch (ExecutionException e) { System.out.println("ExecutionException, uzrok: " + e.getCause()); }
            Future<Integer> spor = pz.posalji(() -> { Thread.sleep(10_000); return 1; });
            try { spor.get(300, TimeUnit.MILLISECONDS); }
            catch (TimeoutException e) { spor.cancel(true); System.out.println("Timeout -> cancel(true), otkazano=" + spor.isCancelled()); }
        }

        System.out.println("\n=== 2. Utrka (8 niti, 1 primjerak) ===");
        for (int krug = 1; krug <= 3; krug++) {
            Nezasticena n = new Nezasticena();
            int u = pokusaj(n::posudi, 8);
            System.out.println("Krug " + krug + " nezaštićeno: uspjelo " + u + "/8, zaliha=" + n.zaliha);
        }
        System.out.println("synchronized:  uspjelo " + pokusaj(new SynchronizedZaliha()::posudi, 8) + "/8");
        System.out.println("ReentrantLock: uspjelo " + pokusaj(new BravaZaliha()::posudi, 8) + "/8");
        System.out.println("CAS (atomic):  uspjelo " + pokusaj(new AtomskaZaliha()::posudi, 8) + "/8");

        System.out.println("\n=== 3. Brojači (100 niti x 10000) ===");
        int[] obican = {0};
        AtomicInteger atomski = new AtomicInteger();
        ConcurrentHashMap<String, Integer> mapa = new ConcurrentHashMap<>();
        ExecutorService es = Executors.newFixedThreadPool(8);
        List<Callable<Void>> poslovi = new ArrayList<>();
        for (int i = 0; i < 100; i++) poslovi.add(() -> {
            for (int j = 0; j < 10_000; j++) { obican[0]++; atomski.incrementAndGet(); mapa.merge("k", 1, Integer::sum); }
            return null;
        });
        es.invokeAll(poslovi); es.shutdown();
        System.out.println("očekivano 1000000 | int++: " + obican[0] + " | Atomic: " + atomski.get() + " | merge: " + mapa.get("k"));
        System.out.println("(int++ najčešće pokaže manje od milijun, ali utrka je nedeterministička.)");

        System.out.println("\n=== 4. Deadlock i popravak ===");
        Object[] lose = {new Object(), new Object()};
        CountDownLatch obojeImaju = new CountDownLatch(2);
        for (int i = 0; i < 2; i++) {
            final int a = i, b = 1 - i;
            Thread t = new Thread(() -> {
                synchronized (lose[a]) {
                    obojeImaju.countDown();
                    try { obojeImaju.await(); } catch (InterruptedException e) { return; }
                    synchronized (lose[b]) { System.out.println("nikad"); }
                }
            }, "deadlock-" + i);
            t.setDaemon(true); t.start();
        }
        Thread.sleep(500);
        long[] ids = ManagementFactory.getThreadMXBean().findDeadlockedThreads();
        System.out.println("Deadlockanih niti: " + (ids == null ? 0 : ids.length));

        Object[] dobre = {new Object(), new Object()};
        CountDownLatch gotovo = new CountDownLatch(2);
        for (int i = 0; i < 2; i++) {
            Thread t = new Thread(() -> {
                synchronized (dobre[0]) {          // UVIJEK isti redoslijed
                    synchronized (dobre[1]) { gotovo.countDown(); }
                }
            });
            t.setDaemon(true); t.start();
        }
        System.out.println("Isti redoslijed brava, završilo: " + gotovo.await(2, TimeUnit.SECONDS));

        System.out.println("\n=== 5. Zakazana provjera ===");
        AtomicInteger poziv = new AtomicInteger();
        try (ProvjeraZakasnina pr = new ProvjeraZakasnina(() -> {
            if (poziv.incrementAndGet() == 2) throw new RuntimeException("namjerna greška");
        })) {
            pr.pokreni(0, 100, TimeUnit.MILLISECONDS);
            Thread.sleep(700);
            pr.zaustavi();
            System.out.println("Uspješnih: " + pr.getBrojProvjera() + ", grešaka: " + pr.getBrojGresaka() + ", radi: " + pr.radi());
        }

        System.out.println("\n=== 6. Gašenje poola ===");
        PozadinskiZadaci pz = new PozadinskiZadaci(2);
        pz.posalji(() -> { Thread.sleep(60_000); return 0; });
        long t0 = System.currentTimeMillis();
        boolean uljudno = pz.zatvori(1, TimeUnit.SECONDS);
        System.out.println("Uljudno: " + uljudno + ", trajalo ~" + (System.currentTimeMillis() - t0) + " ms");
        try { pz.posalji(() -> 1); } catch (RejectedExecutionException e) { System.out.println("RejectedExecutionException nakon gašenja"); }
    }
}