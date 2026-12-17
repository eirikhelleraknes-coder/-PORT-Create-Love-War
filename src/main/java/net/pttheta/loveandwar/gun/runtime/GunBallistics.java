package net.pttheta.loveandwar.gun.runtime;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.pttheta.loveandwar.Config;
import net.pttheta.loveandwar.LoveAndWarMod;
import net.pttheta.loveandwar.entity.ShotProjectile;
import net.pttheta.loveandwar.gun.content.BulletDef;
import net.pttheta.loveandwar.gun.content.stat.ModifierContext;
import net.pttheta.loveandwar.gun.content.stat.ModifierSource;
import net.pttheta.loveandwar.gun.content.stat.StatResolver;
import net.pttheta.loveandwar.gun.network.SShotTrail;
import net.pttheta.loveandwar.network.ModMessages;

public final class GunBallistics {
    private static final double HITSCAN_RANGE = 100.0;
    private static final float HEADSHOT_DAMAGE_MULTIPLIER = 2.0F;
    static final ResourceKey<DamageType> BULLET_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, LoveAndWarMod.asResource("bullet"));

    private GunBallistics() {
    }

    public static void fire(ServerPlayer shooter, BulletDef bullet, List<ModifierSource> sources, String gunKey) {
        ServerLevel level = shooter.serverLevel();
        float spread = StatResolver.resolve("spread", 0.0F, sources, ModifierContext.EMPTY);
        float vRecoil = StatResolver.resolve("vertical_recoil", 0.0F, sources, ModifierContext.EMPTY);
        float hRecoil = StatResolver.resolve("horizontal_recoil", 0.0F, sources, ModifierContext.EMPTY);
        boolean hitscan = !bullet.hitscans().isEmpty();
        BulletDef.ProjectileDef variant = hitscan ? bullet.hitscans().get(0) : (!bullet.projectiles().isEmpty() ? bullet.projectiles().get(0) : null);
        if (variant != null) {
            boolean flies = Config.BALLISTIC_BULLETS != null && (Boolean)Config.BALLISTIC_BULLETS.get() && BallisticsModel.flies(gunKey);
            int shotCount = Math.max(1, variant.core().shotCount());
            RandomSource random = shooter.getRandom();

            for (int i = 0; i < shotCount; i++) {
                Vec3 dir = realisticAccuracy(gunKey)
                    ? gaussianDirection(shooter.getViewVector(1.0F), Accuracy.sigmaDegrees(gunKey, spread), random)
                    : spreadDirection(shooter.getViewVector(1.0F), spread, random);
                if (flies) {
                    BulletFlight.launch(level, shooter, dir, variant, sources, gunKey, shotCount);
                } else if (hitscan) {
                    fireHitscan(level, shooter, dir, variant, bullet, sources, gunKey, shotCount);
                } else {
                    fireProjectile(level, shooter, dir, variant, bullet, sources, gunKey);
                }
            }

            applyKick(shooter, vRecoil, hRecoil);
        }
    }

    private static boolean realisticAccuracy(String gunKey) {
        return Config.REALISTIC_ACCURACY != null && (Boolean)Config.REALISTIC_ACCURACY.get() && Accuracy.has(gunKey);
    }

    private static Vec3 gaussianDirection(Vec3 look, double sigma, RandomSource random) {
        if (sigma <= 0.0) {
            return look;
        } else {
            double yaw = random.nextGaussian() * sigma;
            double pitch = random.nextGaussian() * sigma;
            return look.yRot((float)Math.toRadians(-yaw)).xRot((float)Math.toRadians(-pitch));
        }
    }

    private static Vec3 spreadDirection(Vec3 look, float spread, RandomSource random) {
        if (spread <= 0.0F) {
            return look;
        } else {
            float bulletSpread = 1.25F * spread;
            double theta = (double)random.nextFloat() * Math.PI * 2.0;
            double radius = (double)(random.nextFloat() * bulletSpread);
            double xComponent = radius * Math.sin(theta);
            double yComponent = radius * Math.cos(theta);
            float yawDegrees = (float)Math.atan(xComponent);
            float pitchDegrees = (float)Math.atan(yComponent);
            return look.yRot((float)Math.toRadians((double)(-yawDegrees))).xRot((float)Math.toRadians((double)(-pitchDegrees)));
        }
    }

    private static void fireHitscan(
        ServerLevel level,
        ServerPlayer shooter,
        Vec3 dir,
        BulletDef.ProjectileDef variant,
        BulletDef bullet,
        List<ModifierSource> sources,
        String gunKey,
        int pellets
    ) {
        Vec3 eye = shooter.getEyePosition();
        Vec3 look = dir.normalize();
        Vec3 to = eye.add(look.scale(100.0));
        BlockHitResult blockHit = level.clip(new ClipContext(eye, to, Block.COLLIDER, Fluid.NONE, shooter));
        double blockDist = blockHit.getType() != Type.MISS ? eye.distanceTo(blockHit.getLocation()) : 100.0;
        Vec3 clippedTo = eye.add(look.scale(blockDist));
        AABB box = shooter.getBoundingBox().expandTowards(look.scale(blockDist)).inflate(1.0);
        List<Entity> candidates = level.getEntities(shooter, box, e -> canHit(shooter, e));
        List<EntityHitResult> hits = new ArrayList<>();

        for (Entity candidate : candidates) {
            Optional<Vec3> point = candidate.getBoundingBox().inflate((double)candidate.getPickRadius()).clip(eye, clippedTo);
            point.ifPresent(p -> hits.add(new EntityHitResult(candidate, p)));
        }

        hits.sort(Comparator.comparingDouble(h -> h.getLocation().distanceToSqr(eye)));
        Vec3 trailEnd = !hits.isEmpty() ? hits.get(0).getLocation() : clippedTo;
        ModMessages.sendToNearbyPlayers(new SShotTrail(eye, trailEnd, shooter.getId()), level, eye.x, eye.y, eye.z, 200.0);
        int penetration = Math.max(1, Math.round(variant.core().penetrationPower()));
        int hitEntities = 0;
        ArmourModel.Round round = ArmourModel.active(gunKey) ? ArmourModel.roundFor(gunKey, pellets, variant.core().penetrationPower()) : null;
        double muzzleMps = (double)RealisticDamage.muzzleVelocity(gunKey);
        double carry = 1.0;

        for (EntityHitResult hit : hits) {
            float range = RealisticDamage.falloff(gunKey, pellets, eye.distanceTo(hit.getLocation()));
            if (round != null && hit.getEntity() instanceof LivingEntity victim) {
                double arrival = muzzleMps * (double)range * carry;
                double exit = ArmourModel.strike(level, shooter, variant, sources, hit, victim, round, arrival, muzzleMps);
                hitEntities++;
                if (exit / 20.0 < 0.5) {
                    break;
                }

                carry *= exit / arrival;
            } else {
                if (hitEntities >= penetration) {
                    break;
                }

                applyImpacts(level, shooter, variant.core().impacts(), hit, variant.core().splashRadius(), sources, range);
                hitEntities++;
            }
        }

        if (hitEntities == 0 && blockHit.getType() != Type.MISS) {
            applyImpacts(level, shooter, variant.core().impacts(), blockHit, variant.core().splashRadius(), sources);
        }
    }

    private static boolean canHit(ServerPlayer shooter, Entity e) {
        return e != shooter && e.isAlive() && !e.isSpectator() && e instanceof LivingEntity;
    }

    private static void fireProjectile(
        ServerLevel level, ServerPlayer shooter, Vec3 dir, BulletDef.ProjectileDef variant, BulletDef bullet, List<ModifierSource> sources, String gunKey
    ) {
        ShotProjectile projectile = new ShotProjectile(level, shooter, 0.0, 0.0, 0.0);
        projectile.setPos(shooter.getX(), shooter.getEyeY() - 0.1, shooter.getZ());
        projectile.owner = shooter;
        projectile.damage = resolveEntityDamage(variant.core().impacts(), sources);
        projectile.gravityFactor = variant.motion().gravityFactor();
        projectile.dragPerTick = variant.motion().dragInAir();
        float speed = variant.motion().launchSpeed() > 0.0F ? variant.motion().launchSpeed() : 3.0F;
        Vec3 look = dir.normalize();
        projectile.shoot(look.x, look.y, look.z, speed, 0.0F);
        level.addFreshEntity(projectile);
        ShotImpactHandler.track(
            projectile, new ShotImpactHandler.PendingShot(variant.core().impacts(), variant.core().splashRadius(), sources, variant, gunKey)
        );
    }

    static boolean isHeadshot(Vec3 hitPoint, LivingEntity target) {
        return ArmourModel.zoneAt(target, hitPoint) == ArmourModel.Zone.HEAD;
    }

    static float headshotMultiplier(EntityHitResult hit) {
        if (hit.getEntity() instanceof LivingEntity target && isHeadshot(hit.getLocation(), target)) {
            return 2.0F;
        }

        return 1.0F;
    }

    static float resolveEntityDamage(List<BulletDef.ImpactDef> impacts, List<ModifierSource> sources) {
        for (BulletDef.ImpactDef impact : impacts) {
            if ("ShotEntity".equals(impact.targetType())) {
                for (BulletDef.EffectDef effect : impact.impactEffects()) {
                    if ("ApplyDamage".equals(effect.effectType())) {
                        return StatResolver.resolve("impact_damage", 0.0F, StatSources.forImpact(sources, effect.modifiers()), ModifierContext.EMPTY);
                    }
                }
            }
        }

        return 0.0F;
    }

    static void applyImpacts(
        ServerLevel level, ServerPlayer shooter, List<BulletDef.ImpactDef> impacts, HitResult hit, float splashRadius, List<ModifierSource> sources
    ) {
        applyImpacts(level, shooter, impacts, hit, splashRadius, sources, 1.0F);
    }

    static void applyImpacts(
        ServerLevel level,
        ServerPlayer shooter,
        List<BulletDef.ImpactDef> impacts,
        HitResult hit,
        float splashRadius,
        List<ModifierSource> sources,
        float range
    ) {
        applyImpacts(level, shooter, impacts, hit, splashRadius, sources, range, false);
    }

    static void applyImpacts(
        ServerLevel level,
        ServerPlayer shooter,
        List<BulletDef.ImpactDef> impacts,
        HitResult hit,
        float splashRadius,
        List<ModifierSource> sources,
        float range,
        boolean ballistic
    ) {
        String targetType = hit instanceof EntityHitResult ? "ShotEntity" : "ShotBlock";

        for (BulletDef.ImpactDef impact : impacts) {
            if (impact.targetType().equals(targetType) || "ShotPosition".equals(impact.targetType())) {
                for (BulletDef.EffectDef effect : impact.impactEffects()) {
                    applyEffect(level, shooter, effect, hit, splashRadius, sources, range, ballistic);
                }
            }
        }
    }

    private static void applyEffect(
        ServerLevel level,
        ServerPlayer shooter,
        BulletDef.EffectDef effect,
        HitResult hit,
        float splashRadius,
        List<ModifierSource> sources,
        float range,
        boolean ballistic
    ) {
        List<ModifierSource> withEffect = StatSources.forImpact(sources, effect.modifiers());
        String var9 = effect.effectType();
        switch (var9) {
            case "ApplyDamage":
                applyDamage(level, shooter, withEffect, hit, splashRadius, range, ballistic);
                break;
            case "Explode":
                applyExplode(level, shooter, withEffect, hit);
                break;
            case "ApplyMobEffect":
                applyMobEffect(withEffect, hit);
        }
    }

    private static void applyDamage(
        ServerLevel level, ServerPlayer shooter, List<ModifierSource> sources, HitResult hit, float splashRadius, float range, boolean ballistic
    ) {
        float damage = StatResolver.resolve("impact_damage", 0.0F, sources, ModifierContext.EMPTY) * range;
        float knockback = StatResolver.resolve("knockback", 0.0F, sources, ModifierContext.EMPTY) / 25.0F;
        if (hit instanceof EntityHitResult eh && eh.getEntity() instanceof LivingEntity target) {
            float multiplier = isHeadshot(hit.getLocation(), target) ? 2.0F : 1.0F;
            hurt(shooter, target, damage * multiplier, knockback, ballistic ? 0.0F : RealisticDamage.armourPenetration(damage), ballistic);
        }

        if (splashRadius > 0.0F) {
            Vec3 center = hit.getLocation();

            for (Entity e : level.getEntities(
                shooter, new AABB(center, center).inflate((double)splashRadius), candidate -> candidate.isAlive() && candidate instanceof LivingEntity
            )) {
                if (hit instanceof EntityHitResult eh0 && e == eh0.getEntity()) {
                    continue;
                }

                double dist = e.position().distanceTo(center);
                float falloff = (float)Math.max(0.0, 1.0 - dist / (double)splashRadius);
                if (!(falloff <= 0.0F)) {
                    hurt(shooter, (LivingEntity)e, damage * falloff, knockback * falloff, 0.0F, false);
                }
            }
        }
    }

    static DamageSource bulletSource(ServerPlayer shooter) {
        return new DamageSource(shooter.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BULLET_DAMAGE), shooter);
    }

    private static void hurt(ServerPlayer shooter, LivingEntity target, float damage, float knockback, float penetration, boolean ballistic) {
        if (!(damage <= 0.0F)) {
            DamageSource source = ballistic ? bulletSource(shooter) : shooter.damageSources().playerAttack(shooter);
            ArmourPenetration.during(target, penetration, () -> target.hurt(source, damage));
            target.hurtTime = 0;
            target.hurtDuration = 0;
            target.invulnerableTime = 0;
            if (knockback > 0.0F) {
                Vec3 delta = target.position().subtract(shooter.position());
                if (delta.lengthSqr() > 1.0E-4) {
                    delta = delta.normalize();
                    target.knockback((double)knockback, -delta.x, -delta.z);
                }
            }
        }
    }

    private static void applyExplode(ServerLevel level, ServerPlayer shooter, List<ModifierSource> sources, HitResult hit) {
        float radius = StatResolver.resolve("explosion_radius", 0.0F, sources, ModifierContext.EMPTY);
        if (!(radius <= 0.0F)) {
            Vec3 pos = hit.getLocation();
            level.explode(shooter, pos.x, pos.y, pos.z, radius, ExplosionInteraction.MOB);
        }
    }

    private static void applyMobEffect(List<ModifierSource> sources, HitResult hit) {
        if (hit instanceof EntityHitResult eh && eh.getEntity() instanceof LivingEntity target) {
            String id = StatResolver.resolveOverride("mob_effect_id", "", sources, ModifierContext.EMPTY);
            if (id.isEmpty()) {
                return;
            }

            ResourceLocation rl = id.indexOf(58) >= 0 ? ResourceLocation.parse(id) : ResourceLocation.withDefaultNamespace(id);
            BuiltInRegistries.MOB_EFFECT.getHolder(rl).ifPresent(holder -> {
                int durationTicks = Math.max(1, Math.round(StatResolver.resolve("duration", 100.0F, sources, ModifierContext.EMPTY)));
                target.addEffect(new MobEffectInstance(holder, durationTicks, 0));
            });
            return;
        }
    }

    private static void applyKick(ServerPlayer shooter, float vertical, float horizontal) {
        float total = vertical + horizontal;
        if (!(total <= 0.0F)) {
            Vec3 back = shooter.getLookAngle().scale((double)(-total) / 2000.0);
            shooter.push(back.x, Math.max(0.0, back.y * 0.2), back.z);
        }
    }
}
