package net.pttheta.loveandwar.gun.runtime;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent.Post;

@EventBusSubscriber(
    modid = "createloveandwar"
)
final class CasingLifetime {
    private static final int LIFETIME_TICKS = 1800;
    private static final int MAX_PER_LEVEL = 400;
    private static final Map<ServerLevel, List<CasingLifetime.Tracked>> CASINGS = new IdentityHashMap<>();

    private CasingLifetime() {
    }

    static void track(ServerLevel level, ItemEntity entity) {
        List<CasingLifetime.Tracked> tracked = CASINGS.computeIfAbsent(level, l -> new ArrayList<>());

        while (tracked.size() >= 400) {
            tracked.remove(0).entity().discard();
        }

        tracked.add(new CasingLifetime.Tracked(entity, level.getServer().getTickCount() + 1800));
    }

    @SubscribeEvent
    static void onLevelTick(Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            List<CasingLifetime.Tracked> tracked = CASINGS.get(level);
            if (tracked != null && !tracked.isEmpty()) {
                int now = level.getServer().getTickCount();

                for (int i = tracked.size() - 1; i >= 0; i--) {
                    CasingLifetime.Tracked t = tracked.get(i);
                    if (t.expiresAtTick() <= now || !t.entity().isAlive()) {
                        t.entity().discard();
                        int last = tracked.size() - 1;
                        tracked.set(i, tracked.get(last));
                        tracked.remove(last);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        CASINGS.clear();
    }

    private static record Tracked(ItemEntity entity, int expiresAtTick) {
    }
}
