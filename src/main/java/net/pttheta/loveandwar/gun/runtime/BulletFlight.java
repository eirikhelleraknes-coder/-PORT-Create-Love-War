package net.pttheta.loveandwar.gun.runtime;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent.Unload;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent.Post;
import net.pttheta.loveandwar.Config;
import net.pttheta.loveandwar.gun.content.BulletDef;
import net.pttheta.loveandwar.gun.content.stat.ModifierSource;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
    modid = "createloveandwar"
)
public final class BulletFlight {
    private static final Map<ServerLevel, List<BallisticBullet>> BULLETS = new IdentityHashMap<>();
    private static int nextId;
    static boolean trace;
    private static final boolean BENCH = Boolean.getBoolean("lw.selftest.bench");
    private static long benchNanos;
    private static long benchBullets;
    private static int benchTicks;
    private static final double UNION_MAX_SPAN = 256.0;

    private BulletFlight() {
    }

    static void launch(
        ServerLevel level, ServerPlayer shooter, Vec3 dir, BulletDef.ProjectileDef variant, List<ModifierSource> sources, String gunKey, int pellets
    ) {
        Vec3 aim = dir.normalize();
        if (Config.SIGHT_ZEROING == null || (Boolean)Config.SIGHT_ZEROING.get()) {
            aim = tiltUp(aim, BallisticsModel.zeroAngle(gunKey, pellets));
        }

        BallisticBullet bullet = new BallisticBullet(nextId++, shooter, aim, variant, sources, gunKey, pellets);
        List<BallisticBullet> bullets = BULLETS.computeIfAbsent(level, l -> new ArrayList<>());
        int cap = Config.MAX_BULLETS_IN_FLIGHT == null ? 0 : (Integer)Config.MAX_BULLETS_IN_FLIGHT.get();
        if (cap > 0 && bullets.size() >= cap) {
            bullets.remove(0);
        }

        bullets.add(bullet);
    }

    static Vec3 tiltUp(Vec3 dir, double angle) {
        if (angle == 0.0) {
            return dir;
        } else {
            Vec3 up = new Vec3(0.0, 1.0, 0.0);
            Vec3 perpendicularUp = up.subtract(dir.scale(dir.dot(up)));
            return perpendicularUp.lengthSqr() < 1.0E-8 ? dir : dir.scale(Math.cos(angle)).add(perpendicularUp.normalize().scale(Math.sin(angle))).normalize();
        }
    }

    @SubscribeEvent
    static void onLevelTick(Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            List<BallisticBullet> bullets = BULLETS.get(level);
            if (bullets != null && !bullets.isEmpty()) {
                long t0 = System.nanoTime();
                AABB union = null;

                for (BallisticBullet bullet : bullets) {
                    union = union == null ? bullet.sweepBox() : union.minmax(bullet.sweepBox());
                }

                List<LivingEntity> levelCandidates = null;
                if (union != null && unionIsTight(union)) {
                    levelCandidates = level.getEntitiesOfClass(LivingEntity.class, union, e -> e.isAlive() && !e.isSpectator());
                }

                int bulletCount = bullets.size();

                for (int i = bullets.size() - 1; i >= 0; i--) {
                    BallisticBullet bullet = bullets.get(i);
                    if (bullet.tick(level, levelCandidates)) {
                        int last = bullets.size() - 1;
                        bullets.set(i, bullets.get(last));
                        bullets.remove(last);
                    }
                }

                if (BENCH) {
                    benchNanos = benchNanos + (System.nanoTime() - t0);
                    benchBullets += (long)bulletCount;
                    if (++benchTicks % 20 == 0) {
                        LoggerFactory.getLogger("createloveandwar/bench")
                            .info(
                                "BENCH bullets in flight avg {} ms per tick on bullets {}",
                                String.format("%.3f", (double)benchNanos / 20.0 / 1000000.0),
                                String.format("%.0f", (double)benchBullets / 20.0)
                            );
                        benchNanos = 0L;
                        benchBullets = 0L;
                    }
                }

                if (bullets.isEmpty()) {
                    BULLETS.remove(level);
                }
            }
        }
    }

    private static boolean unionIsTight(AABB union) {
        return union.getXsize() <= 256.0 && union.getYsize() <= 256.0 && union.getZsize() <= 256.0;
    }

    @SubscribeEvent
    static void onLevelUnload(Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            BULLETS.remove(level);
        }
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        BULLETS.clear();
    }
}
