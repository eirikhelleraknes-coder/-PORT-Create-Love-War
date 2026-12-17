package net.pttheta.loveandwar.gun.runtime;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.pttheta.loveandwar.Config;
import net.pttheta.loveandwar.gun.content.BulletDef;
import net.pttheta.loveandwar.gun.content.stat.ModifierSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class ArmourModel {
    private static final double LEAD_G_PER_MM3 = 0.01134;
    private static final Logger LOGGER = LoggerFactory.getLogger("createloveandwar/armour");
    private static final double[] STANDING = new double[]{0.75, 0.375, 0.125};
    private static final double[] CROUCHING = new double[]{0.7, 0.325, 0.075};

    private ArmourModel() {
    }

    static boolean active(String gunKey) {
        return Config.REALISTIC_ARMOUR != null && (Boolean)Config.REALISTIC_ARMOUR.get() && RealisticDamage.projectileGrams(gunKey) > 0.0F;
    }

    static ArmourModel.Round roundFor(String gunKey, int pellets, float penetrationPower) {
        double grams = (double)RealisticDamage.projectileGrams(gunKey);
        double mm = (double)RealisticDamage.diameterMm(gunKey);
        if (!(grams <= 0.0) && !(mm <= 0.0)) {
            if (pellets > 1) {
                grams /= (double)pellets;
                mm = Math.cbrt(6.0 * grams / 0.03562566069170825);
            }

            double area = Math.PI * mm * mm / 4.0;
            boolean armourPiercing = penetrationPower >= 3.0F && penetrationPower != 5.0F && penetrationPower < 25.0F;
            if (armourPiercing) {
                area *= 0.36;
            } else if (penetrationPower <= 0.0F && !"aai_acr".equals(gunKey)) {
                area *= 1.3;
            }

            return new ArmourModel.Round(grams, area);
        } else {
            return null;
        }
    }

    static ArmourModel.Result resolve(LivingEntity target, Vec3 hit, ArmourModel.Round round, double speed) {
        double mass = round.grams() / 1000.0;
        double area = round.areaMm2();
        double energy = 0.5 * mass * speed * speed;
        ArmourModel.Zone zone = zoneAt(target, hit);
        ArmourModel.Piece piece = pieceFor(target, zone);
        double rating = piece == null ? 0.0 : piece.rating();
        double cost = rating * area;
        double afterArmour = energy;
        if (cost > 0.0) {
            if (energy <= cost) {
                double blunt = 0.0;
                if ((Boolean)Config.BLUNT_TRAUMA.get()) {
                    blunt = (Double)Config.BLUNT_MAX_FRACTION.get() / (1.0 + rating / (Double)Config.BLUNT_SOFTNESS.get());
                }

                return new ArmourModel.Result(true, speed * Math.sqrt(blunt), 0.0, zone, rating, "stopped by the armour", piece);
            }

            afterArmour = energy - cost;
        }

        double damageSpeed = Math.sqrt(2.0 * afterArmour / mass);
        double threshold = (Double)Config.BODY_THRESHOLD.get() * (double)Math.max(target.getMaxHealth(), 1.0F) / 20.0;
        if (round.grams() * damageSpeed / area <= threshold) {
            return new ArmourModel.Result(false, damageSpeed, 0.0, zone, rating, "stayed in the body", piece);
        } else {
            double exitSpeed = damageSpeed - threshold * area / round.grams();
            if (cost > 0.0) {
                double energyOut = 0.5 * mass * exitSpeed * exitSpeed;
                if (energyOut <= cost) {
                    return new ArmourModel.Result(false, damageSpeed, 0.0, zone, rating, "stopped leaving the armour", piece);
                }

                exitSpeed = Math.sqrt(2.0 * (energyOut - cost) / mass);
            }

            return new ArmourModel.Result(false, damageSpeed, exitSpeed, zone, rating, "went through", piece);
        }
    }

    static double strike(
        ServerLevel level,
        ServerPlayer shooter,
        BulletDef.ProjectileDef variant,
        List<ModifierSource> sources,
        EntityHitResult hit,
        LivingEntity victim,
        ArmourModel.Round round,
        double speedMps,
        double muzzleMps
    ) {
        ArmourModel.Result result = resolve(victim, hit.getLocation(), round, speedMps);
        double muzzle = Math.max(muzzleMps, 1.0E-6);
        double arrival = Math.min(1.0, speedMps / muzzle);
        float baseDamage = GunBallistics.resolveEntityDamage(variant.core().impacts(), sources);
        float multiplier = GunBallistics.headshotMultiplier(hit);
        float damageWithoutArmour = baseDamage * multiplier * RealisticDamage.falloffAtSpeed(arrival);
        float damageApplied = baseDamage
            * multiplier
            * (result.stopped() ? (float)(result.damageSpeed() / muzzle) : RealisticDamage.falloffAtSpeed(result.damageSpeed() / muzzle));
        float absorbed = Math.max(0.0F, damageWithoutArmour - damageApplied);
        if (BulletFlight.trace || Config.GUN_DIAGNOSTICS != null && (Boolean)Config.GUN_DIAGNOSTICS.get()) {
            LOGGER.info(
                "ARMOUR hit {} zone={} rating={} {}: damage speed {} m/s, leaves at {} m/s, armour absorbed {} damage",
                new Object[]{
                    victim.getName().getString(),
                    result.zone(),
                    String.format("%.1f", result.rating()),
                    result.note(),
                    String.format("%.0f", result.damageSpeed()),
                    String.format("%.0f", result.exitSpeed()),
                    String.format("%.2f", absorbed)
                }
            );
        }

        double exitSpeed;
        if (result.stopped()) {
            feedback(level, hit.getLocation());
            if (result.damageSpeed() > 0.0) {
                GunBallistics.applyImpacts(
                    level, shooter, variant.core().impacts(), hit, variant.core().splashRadius(), sources, (float)(result.damageSpeed() / muzzle), true
                );
            }

            exitSpeed = 0.0;
        } else {
            GunBallistics.applyImpacts(
                level,
                shooter,
                variant.core().impacts(),
                hit,
                variant.core().splashRadius(),
                sources,
                RealisticDamage.falloffAtSpeed(result.damageSpeed() / muzzle),
                true
            );
            exitSpeed = result.exitSpeed();
        }

        wear(victim, GunBallistics.bulletSource(shooter), absorbed, result.piece());
        return exitSpeed;
    }

    static void feedback(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.6F, 1.5F);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 6, 0.1, 0.1, 0.1, 0.25);
    }

    static double rating(ItemStack stack, EquipmentSlot slot, double slotMultiplier) {
        if (stack.isEmpty()) {
            return 0.0;
        } else {
            double[] sum = new double[2];
            stack.forEachModifier(slot, (attribute, modifier) -> {
                int i = attribute.is(Attributes.ARMOR) ? 0 : (attribute.is(Attributes.ARMOR_TOUGHNESS) ? 1 : -1);
                if (i >= 0 && modifier.operation() == Operation.ADD_VALUE) {
                    sum[i] += modifier.amount();
                }
            });
            return ratingFor(sum[0], sum[1], slotMultiplier);
        }
    }

    static double ratingFor(double points, double toughness, double slotMultiplier) {
        return points <= 0.0
            ? 0.0
            : (Double)Config.ARMOUR_RATING_PER_POINT.get()
                * points
                * (1.0 + (Double)Config.ARMOUR_TOUGHNESS_FACTOR.get() * Math.max(0.0, toughness))
                * slotMultiplier;
    }

    private static ArmourModel.Piece pieceFor(LivingEntity target, ArmourModel.Zone zone) {
        boolean wearing = false;

        for (ArmourModel.Zone z : ArmourModel.Zone.values()) {
            if (rating(target.getItemBySlot(z.slot), z.slot, z.multiplier) > 0.0) {
                wearing = true;
                break;
            }
        }

        if (wearing) {
            ItemStack stack = target.getItemBySlot(zone.slot);
            double r = rating(stack, zone.slot, zone.multiplier);
            return r > 0.0 ? new ArmourModel.Piece(stack, zone.slot, r) : null;
        } else {
            ItemStack body = target.getItemBySlot(EquipmentSlot.BODY);
            double bodyRating = rating(body, EquipmentSlot.BODY, 1.0);
            if (bodyRating > 0.0) {
                return new ArmourModel.Piece(body, EquipmentSlot.BODY, bodyRating);
            } else {
                double points = target.getAttributeValue(Attributes.ARMOR);
                if (points > 0.0) {
                    double r = ratingFor(points, target.getAttributeValue(Attributes.ARMOR_TOUGHNESS), 1.0);
                    return r > 0.0 ? new ArmourModel.Piece(ItemStack.EMPTY, EquipmentSlot.CHEST, r) : null;
                } else {
                    return null;
                }
            }
        }
    }

    static void wear(LivingEntity target, DamageSource source, float absorbed, ArmourModel.Piece piece) {
        if ((Boolean)Config.ARMOUR_WEAR.get() && piece != null && !(absorbed <= 0.0F)) {
            ItemStack stack = piece.stack();
            if (stack.isDamageableItem() && stack.canBeHurtBy(source)) {
                int points = (int)Math.max(1.0F, absorbed / 4.0F);
                stack.hurtAndBreak(points, target, piece.slot());
                if (BulletFlight.trace || Config.GUN_DIAGNOSTICS != null && (Boolean)Config.GUN_DIAGNOSTICS.get()) {
                    LOGGER.info(
                        "ARMOUR wear {} on {}: {} points, now {}/{}",
                        new Object[]{piece.slot(), stack.getItem(), points, stack.getDamageValue(), stack.getMaxDamage()}
                    );
                }
            }
        }
    }

    static ArmourModel.Zone zoneAt(LivingEntity target, Vec3 hit) {
        AABB box = target.getBoundingBox();
        Pose pose = target.getPose();
        double[] bands = STANDING;
        double h;
        if (pose == Pose.STANDING) {
            h = (hit.y - box.minY) / Math.max(box.getYsize(), 1.0E-6);
        } else if (pose == Pose.CROUCHING) {
            bands = CROUCHING;
            h = (hit.y - box.minY) / Math.max(box.getYsize(), 1.0E-6);
        } else {
            Vec3 axis = bodyAxis(target, pose);
            if (axis == null) {
                return ArmourModel.Zone.TORSO;
            }

            double length = Math.abs(axis.x) * box.getXsize() + Math.abs(axis.y) * box.getYsize() + Math.abs(axis.z) * box.getZsize();
            h = 0.5 + hit.subtract(box.getCenter()).dot(axis) / Math.max(length, 1.0E-6);
        }

        h = Math.max(0.0, Math.min(1.0, h));
        return h >= bands[0]
            ? ArmourModel.Zone.HEAD
            : (h >= bands[1] ? ArmourModel.Zone.TORSO : (h >= bands[2] ? ArmourModel.Zone.LEGS : ArmourModel.Zone.FEET));
    }

    private static Vec3 bodyAxis(LivingEntity target, Pose pose) {
        switch (pose) {
            case SWIMMING:
                return target.isSwimming() ? target.getLookAngle() : Vec3.directionFromRotation(0.0F, target.yBodyRot);
            case FALL_FLYING:
            case SPIN_ATTACK:
                return target.getLookAngle();
            case SLEEPING:
                Direction bed = target.getBedOrientation();
                return bed == null ? null : new Vec3((double)bed.getStepX(), 0.0, (double)bed.getStepZ());
            default:
                return null;
        }
    }

    static record Piece(ItemStack stack, EquipmentSlot slot, double rating) {
    }

    static record Result(boolean stopped, double damageSpeed, double exitSpeed, ArmourModel.Zone zone, double rating, String note, ArmourModel.Piece piece) {
    }

    static record Round(double grams, double areaMm2) {
    }

    static enum Zone {
        HEAD(EquipmentSlot.HEAD, 2.5),
        TORSO(EquipmentSlot.CHEST, 1.0),
        LEGS(EquipmentSlot.LEGS, 1.2),
        FEET(EquipmentSlot.FEET, 2.0);

        final EquipmentSlot slot;
        final double multiplier;

        private Zone(EquipmentSlot slot, double multiplier) {
            this.slot = slot;
            this.multiplier = multiplier;
        }
    }
}
