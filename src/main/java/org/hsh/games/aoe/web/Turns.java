package org.hsh.games.aoe.web;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/** Who can use the game now: the page or the clock. Who waits first is the next one, so the page waits for one tick at most. */
final class Turns {
    /** A computer that is too slow for the speed lets the game go slower. It never has more ticks than this to do. */
    private static final int MOST_TICKS = 8;

    private final ReentrantLock lock = new ReentrantLock(true);
    private double pending;

    <T> T take(Supplier<T> work) {
        lock.lock();
        try {
            return work.get();
        } finally {
            lock.unlock();
        }
    }

    /** @param ticks the time that is gone. The result has only complete ticks, and the rest waits for the next time. */
    int due(double ticks) {
        pending = Math.min(MOST_TICKS, pending + ticks);
        int due = (int) pending;
        pending -= due;
        return due;
    }
}
