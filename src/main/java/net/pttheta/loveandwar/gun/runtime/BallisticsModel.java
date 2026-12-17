package net.pttheta.loveandwar.gun.runtime;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class BallisticsModel {
    public static final double GRAVITY = 0.024525;
    public static final double WATER_DRAG_RATIO = 2000.0;
    private static final double MIN_WATER_DECAY = 0.05;
    public static final double MIN_SPEED = 0.5;
    public static final double MAX_STEP = 1.0;
    public static final double DRY_STEP = 8.0;
    public static final int MAX_AGE = 600;
    private static final Set<String> ROCKET_GUNS = Set.of("gyrojet", "gyrojet_carbine");
    private static final Map<String, Double> ZERO_ANGLES = new ConcurrentHashMap<>();

    private BallisticsModel() {
    }

    public static boolean flies(String gunKey) {
        return RealisticDamage.muzzleVelocity(gunKey) > 0.0F && !ROCKET_GUNS.contains(gunKey);
    }

    public static double muzzleSpeed(String gunKey) {
        return (double)RealisticDamage.muzzleVelocity(gunKey) / 20.0;
    }

    public static double waterDecay(double airDecay) {
        return Math.max(0.05, airDecay / 2000.0);
    }

    public static double zeroDistance(String gunKey) {
        float mps = RealisticDamage.muzzleVelocity(gunKey);
        if (mps < 320.0F) {
            return 25.0;
        } else if (mps < 500.0F) {
            return 50.0;
        } else {
            return mps < 1000.0F ? 100.0 : 200.0;
        }
    }

    public static double zeroAngle(String gunKey, int pellets) {
        return ZERO_ANGLES.computeIfAbsent(gunKey + "#" + pellets, k -> solveZeroAngle(gunKey, pellets));
    }

    private static double solveZeroAngle(String gunKey, int pellets) {
        double decay = RealisticDamage.airDecayLength(gunKey, pellets);
        if (Double.isNaN(decay)) {
            return 0.0;
        } else {
            double v0 = muzzleSpeed(gunKey);
            double distance = zeroDistance(gunKey);
            double low = 0.0;
            double high = 0.5;

            for (int i = 0; i < 50; i++) {
                double mid = 0.5 * (low + high);
                if (heightAt(v0, decay, mid, distance) < 0.0) {
                    low = mid;
                } else {
                    high = mid;
                }
            }

            return 0.5 * (low + high);
        }
    }

    static double heightAt(double v0, double decay, double angle, double distance) {
        double x = 0.0;
        double y = 0.0;
        double vx = v0 * Math.cos(angle);
        double vy = v0 * Math.sin(angle);

        for (int guard = 0; guard < 100000; guard++) {
            double speed = Math.hypot(vx, vy);
            if (speed < 0.5) {
                return -1.0E9;
            }

            double step = Math.min(1.0, speed);
            double dt = step / speed;
            double nx = x + vx / speed * step;
            double ny = y + vy / speed * step;
            double drag = Math.exp(-step / decay);
            if (nx >= distance) {
                double f = (distance - x) / (nx - x);
                return y + (ny - y) * f;
            }

            x = nx;
            y = ny;
            vx *= drag;
            vy = vy * drag - 0.024525 * dt;
        }

        return -1.0E9;
    }

    public static String flightTable(String gunKey, int pellets, double seconds) {
        double decay = RealisticDamage.airDecayLength(gunKey, pellets);
        double v0 = muzzleSpeed(gunKey);
        double angle = zeroAngle(gunKey, pellets);
        StringBuilder out = new StringBuilder();
        double x = 0.0;
        double y = 0.0;
        double vx = v0 * Math.cos(angle);
        double vy = v0 * Math.sin(angle);
        double t = 0.0;
        double nextReport = 0.0;

        while (t <= seconds * 20.0) {
            double speed = Math.hypot(vx, vy);
            if (t >= nextReport) {
                out.append(String.format("t=%.2fs x=%.0fm v=%.0fm/s y=%+.2fm%n", t / 20.0, x, speed * 20.0, y));
                nextReport += 20.0;
            }

            if (speed < 0.5) {
                out.append("spent\n");
                break;
            }

            double step = Math.min(1.0, speed);
            double dt = step / speed;
            x += vx / speed * step;
            y += vy / speed * step;
            double drag = Math.exp(-step / decay);
            vx *= drag;
            vy = vy * drag - 0.024525 * dt;
            t += dt;
        }

        return out.toString();
    }
}
