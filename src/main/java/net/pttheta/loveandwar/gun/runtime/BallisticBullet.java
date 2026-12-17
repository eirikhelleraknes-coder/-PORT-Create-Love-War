package net.pttheta.loveandwar.gun.runtime;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.pttheta.loveandwar.Config;
import net.pttheta.loveandwar.gun.content.BulletDef;
import net.pttheta.loveandwar.gun.content.stat.ModifierSource;
import net.pttheta.loveandwar.gun.network.SBulletSegment;
import net.pttheta.loveandwar.network.ModMessages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class BallisticBullet {
    private static final Logger LOGGER = LoggerFactory.getLogger("createloveandwar/bullet");
    private final int id;
    private final UUID shooterId;
    private final ServerPlayer shooterRef;
    private final int shooterEntityId;
    private final BulletDef.ProjectileDef variant;
    private final List<ModifierSource> sources;
    private final String gunKey;
    private final double muzzleSpeed;
    private final double airDecay;
    private final double waterDecay;
    private final int penetration;
    private final float penetrationPower;
    private final ArmourModel.Round round;
    private final Vec3 launchPos;
    private final Vec3 launchDir;
    private final Set<Entity> alreadyHit = new HashSet<>();
    private Vec3 pos;
    private Vec3 vel;
    private int age;
    private int hitEntities;
    private double travelled;

    BallisticBullet(int id, ServerPlayer shooter, Vec3 dir, BulletDef.ProjectileDef variant, List<ModifierSource> sources, String gunKey, int pellets) {
        this.id = id;
        this.shooterId = shooter.getUUID();
        this.shooterRef = shooter;
        this.shooterEntityId = shooter.getId();
        this.variant = variant;
        this.sources = sources;
        this.gunKey = gunKey;
        this.muzzleSpeed = BallisticsModel.muzzleSpeed(gunKey);
        this.airDecay = RealisticDamage.airDecayLength(gunKey, pellets);
        this.waterDecay = BallisticsModel.waterDecay(this.airDecay);
        this.penetrationPower = variant.core().penetrationPower();
        this.penetration = Math.max(1, Math.round(this.penetrationPower));
        this.round = ArmourModel.active(gunKey) ? ArmourModel.roundFor(gunKey, pellets, this.penetrationPower) : null;
        this.pos = shooter.getEyePosition();
        this.launchPos = this.pos;
        this.launchDir = dir.normalize();
        this.vel = this.launchDir.scale(this.muzzleSpeed);
    }

    AABB sweepBox() {
        return new AABB(this.pos, this.pos.add(this.vel)).inflate(2.0);
    }

    boolean tick(ServerLevel level, List<LivingEntity> levelCandidates) {
        this.age++;
        ServerPlayer shooter = level.getServer().getPlayerList().getPlayer(this.shooterId);
        if (shooter == null && !this.shooterRef.isRemoved()) {
            shooter = this.shooterRef;
        }

        Vec3 tickStart = this.pos;
        String ended = null;
        if (shooter == null) {
            ended = "shooter left";
        } else if (this.age > 600) {
            ended = "expired";
        } else {
            ended = this.fly(level, shooter, levelCandidates);
        }

        if (!this.pos.equals(tickStart) || ended != null) {
            ModMessages.sendToNearbyPlayers(
                new SBulletSegment(this.id, this.shooterEntityId, tickStart, this.pos, this.age == 1, ended != null),
                level,
                (tickStart.x + this.pos.x) * 0.5,
                (tickStart.y + this.pos.y) * 0.5,
                (tickStart.z + this.pos.z) * 0.5,
                96.0
            );
        }

        if (ended != null && BulletFlight.trace) {
            LOGGER.info(
                "BULLET {} ended in block {} fluid {}",
                new Object[]{this.id, level.getBlockState(BlockPos.containing(this.pos)), level.getFluidState(BlockPos.containing(this.pos))}
            );
        }

        if (ended != null && (BulletFlight.trace || Config.GUN_DIAGNOSTICS != null && (Boolean)Config.GUN_DIAGNOSTICS.get())) {
            double straightY = this.launchPos.y + this.launchDir.y * this.travelled;
            LOGGER.info(
                "BULLET end gun={} reason={} at=({}, {}, {}) ticks={} travelled={}m speed={}m/s ({}% of muzzle) drop={}m",
                new Object[]{
                    this.gunKey,
                    ended,
                    String.format("%.1f", this.pos.x),
                    String.format("%.2f", this.pos.y),
                    String.format("%.1f", this.pos.z),
                    this.age,
                    String.format("%.1f", this.travelled),
                    String.format("%.0f", this.vel.length() * 20.0),
                    String.format("%.0f", this.vel.length() / this.muzzleSpeed * 100.0),
                    String.format("%.2f", straightY - this.pos.y)
                }
            );
        }

        return ended != null;
    }

    private String fly(ServerLevel level, ServerPlayer shooter, List<LivingEntity> levelCandidates) {
        AABB sweep = this.sweepBox();
        List<Entity> candidates;
        if (levelCandidates == null) {
            candidates = level.getEntities(shooter, sweep, e -> canHit(shooter, e));
        } else {
            candidates = new ArrayList<>();

            for (LivingEntity candidate : levelCandidates) {
                if (canHit(shooter, candidate) && candidate.getBoundingBox().inflate((double)candidate.getPickRadius()).intersects(sweep)) {
                    candidates.add(candidate);
                }
            }
        }

        double timeLeft = 1.0;

        for (int guard = 0; guard < 400 && timeLeft > 1.0E-6; guard++) {
            double speed = this.vel.length();
            if (speed < 0.5) {
                return "spent";
            }

            Vec3 dir = this.vel.scale(1.0 / speed);
            Vec3 from = this.pos;
            double wanted = speed * timeLeft;
            double length = Math.min(stepCap(level, from, dir, wanted), wanted);
            boolean water = level.getFluidState(BlockPos.containing(from.add(dir.scale(length * 0.5)))).is(FluidTags.WATER);
            double decay = water ? this.waterDecay : this.airDecay;
            double dt = decay / speed * Math.expm1(length / decay);
            if (dt > timeLeft) {
                length = decay * Math.log1p(timeLeft * speed / decay);
                dt = timeLeft;
            }

            Vec3 to = from.add(dir.scale(length)).add(0.0, -0.0122625 * dt * dt, 0.0);
            if (!level.hasChunkAt(BlockPos.containing(to))) {
                return "left loaded chunks";
            }

            if (to.y < (double)(level.getMinBuildHeight() - 32)) {
                return "fell out of the world";
            }

            BlockHitResult blockHit = level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, shooter));
            boolean hitBlock = blockHit.getType() != Type.MISS;
            if (BulletFlight.trace && hitBlock) {
                LOGGER.info("BULLET {} block hit at {}: {}", new Object[]{this.id, blockHit.getBlockPos(), level.getBlockState(blockHit.getBlockPos())});
            }

            double blockDist = hitBlock ? from.distanceTo(blockHit.getLocation()) : length + 1.0;
            List<EntityHitResult> hits = new ArrayList<>();

            for (Entity candidatex : candidates) {
                if (!this.alreadyHit.contains(candidatex)) {
                    Optional<Vec3> point = candidatex.getBoundingBox().inflate((double)candidatex.getPickRadius()).clip(from, to);
                    if (point.isPresent() && from.distanceTo(point.get()) <= blockDist) {
                        hits.add(new EntityHitResult(candidatex, point.get()));
                    }
                }
            }

            hits.sort(Comparator.comparingDouble(h -> h.getLocation().distanceToSqr(from)));
            float range = RealisticDamage.falloffAtSpeed(speed / this.muzzleSpeed);

            for (EntityHitResult hit : hits) {
                if (this.round != null && hit.getEntity() instanceof LivingEntity victim) {
                    double exit = ArmourModel.strike(
                        level, shooter, this.variant, this.sources, hit, victim, this.round, this.vel.length() * 20.0, this.muzzleSpeed * 20.0
                    );
                    this.alreadyHit.add(victim);
                    this.hitEntities++;
                    if (exit / 20.0 < 0.5) {
                        this.travelled = this.travelled + from.distanceTo(hit.getLocation());
                        this.pos = hit.getLocation();
                        return "stopped in " + victim.getName().getString();
                    }

                    this.vel = this.vel.scale(exit / 20.0 / this.vel.length());
                } else {
                    GunBallistics.applyImpacts(level, shooter, this.variant.core().impacts(), hit, this.variant.core().splashRadius(), this.sources, range);
                    this.alreadyHit.add(hit.getEntity());
                    this.hitEntities++;
                    if (this.hitEntities >= this.penetration) {
                        this.travelled = this.travelled + from.distanceTo(hit.getLocation());
                        this.pos = hit.getLocation();
                        return "hit " + hit.getEntity().getName().getString();
                    }
                }
            }

            if (hitBlock) {
                if (this.hitEntities == 0) {
                    GunBallistics.applyImpacts(level, shooter, this.variant.core().impacts(), blockHit, this.variant.core().splashRadius(), this.sources);
                }

                this.travelled += blockDist;
                this.pos = blockHit.getLocation();
                return "hit block";
            }

            this.pos = to;
            this.travelled += length;
            this.vel = this.vel.scale(Math.exp(-length / decay)).add(0.0, -0.024525 * dt, 0.0);
            timeLeft -= dt;
        }

        return null;
    }

    private static double stepCap(ServerLevel level, Vec3 from, Vec3 dir, double wanted) {
        if (wanted <= 1.0) {
            return 1.0;
        } else {
            MutableBlockPos probe = new MutableBlockPos();
            ChunkPos lastChunk = null;
            boolean lastChunkLoaded = false;

            for (double d = 0.0; d <= 8.0; d++) {
                probe.set(from.x + dir.x * d, from.y + dir.y * d, from.z + dir.z * d);
                ChunkPos chunk = new ChunkPos(probe);
                if (!chunk.equals(lastChunk)) {
                    lastChunk = chunk;
                    lastChunkLoaded = level.hasChunkAt(probe);
                }

                if (lastChunkLoaded && level.getFluidState(probe).is(FluidTags.WATER)) {
                    return 1.0;
                }
            }

            return 8.0;
        }
    }

    private static boolean canHit(ServerPlayer shooter, Entity e) {
        return e != shooter && e.isAlive() && !e.isSpectator() && e instanceof LivingEntity;
    }
}
