package io.github.whosthatdeveloper.headpats.core;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Small jobs that run once a server tick for a few ticks, such as a Pokémon keeping its eyes on whoever petted it. */
public final class Scheduler {

    private static final List<Job> JOBS = new ArrayList<>();

    private record Job(Runnable action, int[] ticksLeft) {
    }

    private Scheduler() {
    }

    /** Runs {@code action} now and then every tick for {@code ticks} ticks in all. */
    public static void repeat(int ticks, Runnable action) {
        action.run();
        if (ticks > 1) {
            JOBS.add(new Job(action, new int[]{ticks - 1}));
        }
    }

    /** Called by the loader at the end of every server tick. */
    public static void tick() {
        Iterator<Job> it = JOBS.iterator();
        while (it.hasNext()) {
            Job job = it.next();
            try {
                job.action().run();
            } catch (RuntimeException e) {
                it.remove();
                continue;
            }
            if (--job.ticksLeft()[0] <= 0) {
                it.remove();
            }
        }
    }

    public static void clear() {
        JOBS.clear();
    }
}
