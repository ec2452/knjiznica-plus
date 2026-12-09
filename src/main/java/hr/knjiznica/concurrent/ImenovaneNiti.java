package hr.knjiznica.concurrent;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/** Tvornica niti koja nitima daje čitljiva imena (npr. "uvoz-1"). */
public class ImenovaneNiti implements ThreadFactory {
    private final String prefiks;
    private final boolean daemon;
    private final AtomicInteger brojac = new AtomicInteger(1);

    public ImenovaneNiti(String prefiks, boolean daemon) {
        this.prefiks = prefiks;
        this.daemon = daemon;
    }

    @Override
    public Thread newThread(Runnable r) {
        Thread t = new Thread(r, prefiks + "-" + brojac.getAndIncrement());
        t.setDaemon(daemon);
        return t;
    }
}
