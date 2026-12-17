package net.pttheta.loveandwar.gun.client.anim;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.pttheta.loveandwar.gun.runtime.GunActionState;

final class RemoteGunAnim {
    private static final long NANOS_PER_TICK = 50000000L;
    private static final float RESYNC_TICKS = 3.0F;
    private static final long FORGET_NANOS = 10000000000L;
    private static final Map<Integer, RemoteGunAnim.Clock> CLOCKS = new HashMap<>();
    private static long lastSweepNanos;

    private RemoteGunAnim() {
    }

    static float ticks(int entityId, String gunKey, GunActionState state) {
        long now = System.nanoTime();
        sweep(now);
        String serverKey = state.activeGroup();
        if (serverKey.isEmpty()) {
            CLOCKS.remove(entityId);
            return -1.0F;
        } else {
            int serverElapsed = state.groupTicksElapsed();
            RemoteGunAnim.Clock c = CLOCKS.computeIfAbsent(entityId, id -> new RemoteGunAnim.Clock());
            c.seenNanos = now;
            boolean fresh = !serverKey.equals(c.key) || !gunKey.equals(c.gun) || serverElapsed < c.lastElapsed;
            if (fresh) {
                c.gun = gunKey;
                c.key = serverKey;
                c.startNanos = now - (long)serverElapsed * 50000000L;
            } else if ((float)serverElapsed - ticksSince(c, now) > 3.0F) {
                c.startNanos = now - (long)serverElapsed * 50000000L;
            }

            c.lastElapsed = serverElapsed;
            return ticksSince(c, now);
        }
    }

    private static float ticksSince(RemoteGunAnim.Clock c, long now) {
        return (float)(now - c.startNanos) / 5.0E7F;
    }

    private static void sweep(long now) {
        if (now - lastSweepNanos >= 10000000000L) {
            lastSweepNanos = now;
            Iterator<RemoteGunAnim.Clock> it = CLOCKS.values().iterator();

            while (it.hasNext()) {
                if (now - it.next().seenNanos > 10000000000L) {
                    it.remove();
                }
            }
        }
    }

    private static final class Clock {
        String gun = "";
        String key = "";
        int lastElapsed;
        long startNanos;
        long seenNanos;
    }
}
