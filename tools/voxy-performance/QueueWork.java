package survey;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import java.lang.reflect.Field;

/** Live membership views, sampled together on the client thread. */
final class QueueWork {
    private final LongSet missing, reextract, refresh, inFlight;
    private final boolean hasRefresh;

    QueueWork(Object terrain) throws ReflectiveOperationException {
        missing = ((Long2IntMap) read(terrain, "missingIndex")).keySet();
        reextract = (LongSet) read(terrain, "queuedReextract");
        inFlight = ((Long2LongMap) read(terrain, "inFlight")).keySet();
        LongSet optionalRefresh;
        try {
            optionalRefresh = (LongSet) read(terrain, "lodRefresh");
        } catch (NoSuchFieldException oldScheduler) {
            optionalRefresh = null;
        }
        hasRefresh = optionalRefresh != null;
        refresh = hasRefresh ? optionalRefresh : LongSets.EMPTY_SET;
    }

    private static Object read(Object terrain, String name) throws ReflectiveOperationException {
        Field field = terrain.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(terrain);
    }

    private boolean waiting(long key) {
        return missing.contains(key) || reextract.contains(key) || refresh.contains(key);
    }

    boolean pending(long key) {
        return waiting(key) || inFlight.contains(key);
    }

    void appendTo(StringBuilder line) {
        // Start with the large missing set and probe membership with the smaller queues.
        int queued = missing.size();
        for (var keys = reextract.iterator(); keys.hasNext();) {
            if (!missing.contains(keys.nextLong())) queued++;
        }
        for (var keys = refresh.iterator(); keys.hasNext();) {
            long key = keys.nextLong();
            if (!missing.contains(key) && !reextract.contains(key)) queued++;
        }
        int pending = queued;
        for (var keys = inFlight.iterator(); keys.hasNext();) {
            if (!waiting(keys.nextLong())) pending++;
        }
        line.append(" missing=").append(missing.size())
            .append(" queuedReextract=").append(reextract.size())
            .append(" lodRefresh=").append(refresh.size())
            .append(" lodRefreshSupported=").append(hasRefresh ? 1 : 0)
            .append(" inFlight=").append(inFlight.size())
            .append(" queuedUnique=").append(queued)
            .append(" pendingUnique=").append(pending);
    }
}
