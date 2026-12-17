package net.pttheta.loveandwar.gun.runtime;

import java.util.Map;
import java.util.Set;

public final class RecoilModel {
    public static final double SHOULDER = 0.55;
    public static final double HANDGUN = 1.6;
    private static final double SMOKELESS_J_PER_G = 1300.0;
    private static final double BLACK_POWDER_J_PER_G = 450.0;
    private static final double GAS_SPEED = 1220.0;
    private static final double GAS_SPEED_BLACK_POWDER = 900.0;
    private static final Set<String> HANDGUNS = Set.of("mars", "walker", "dreysepistol", "arm_pistol", "gyrojet");
    private static final Map<String, Float> MASS = Map.ofEntries(
        Map.entry("mat49", 3.5F),
        Map.entry("mat4954", 3.7F),
        Map.entry("thompson", 4.9F),
        Map.entry("mars", 1.2F),
        Map.entry("walker", 2.1F),
        Map.entry("navycarbine", 2.4F),
        Map.entry("perrin", 2.6F),
        Map.entry("dreysepistol", 1.1F),
        Map.entry("arm_pistol", 1.8F),
        Map.entry("g11k2", 3.8F),
        Map.entry("aai_acr", 3.9F),
        Map.entry("sa81", 4.9F),
        Map.entry("em2", 3.4F),
        Map.entry("chauchat", 9.1F),
        Map.entry("lebel", 4.2F),
        Map.entry("lebel_scope", 4.4F),
        Map.entry("rsc17", 5.3F),
        Map.entry("berthier", 3.4F),
        Map.entry("krag", 4.2F),
        Map.entry("krag_clean", 4.2F),
        Map.entry("leemetford", 4.0F),
        Map.entry("mas62", 4.1F),
        Map.entry("monitor", 4.5F),
        Map.entry("stg57", 5.7F),
        Map.entry("wf54", 4.3F),
        Map.entry("wz38", 4.0F),
        Map.entry("vetterli", 4.3F),
        Map.entry("vetterlivitali", 4.3F),
        Map.entry("martini_henry", 3.8F),
        Map.entry("martini_repeater", 4.0F),
        Map.entry("martinicarbine", 3.0F),
        Map.entry("snider_enfield", 3.9F),
        Map.entry("snider_enfield_carbine", 3.2F),
        Map.entry("chassepot", 4.0F),
        Map.entry("dreyse", 4.7F),
        Map.entry("p53_enfield", 4.0F),
        Map.entry("p61_enfield", 3.4F),
        Map.entry("wz35", 9.0F),
        Map.entry("tankgewehr", 15.9F),
        Map.entry("gepard_m3", 19.0F),
        Map.entry("1887", 4.1F),
        Map.entry("alof", 3.5F),
        Map.entry("sjogren", 4.3F),
        Map.entry("greener", 3.6F),
        Map.entry("caws", 4.2F),
        Map.entry("gyrojet", 0.6F),
        Map.entry("gyrojet_carbine", 2.4F),
        Map.entry("martinilauncher", 4.5F),
        Map.entry("pvg43", 6.5F)
    );
    private static final Map<String, Double> IMPULSE = Map.of("gyrojet", 0.68, "gyrojet_carbine", 0.68, "martinilauncher", 22.0, "pvg43", 45.0);

    private RecoilModel() {
    }

    public static boolean has(String gunKey) {
        return MASS.containsKey(gunKey) && (IMPULSE.containsKey(gunKey) || RealisticDamage.muzzleVelocity(gunKey) > 0.0F);
    }

    public static boolean isHandgun(String gunKey) {
        return HANDGUNS.contains(gunKey);
    }

    public static double impulse(String gunKey) {
        Double fixed = IMPULSE.get(gunKey);
        if (fixed != null) {
            return fixed;
        } else {
            double v = (double)RealisticDamage.muzzleVelocity(gunKey);
            double bullet = (double)RealisticDamage.projectileGrams(gunKey) / 1000.0;
            boolean blackPowder = RealisticDamage.blackPowder(gunKey);
            double chargeKg = 0.5 * bullet * v * v / (blackPowder ? 450.0 : 1300.0) / 1000.0;
            return bullet * v + chargeKg * (blackPowder ? 900.0 : 1220.0);
        }
    }

    public static double freeRecoilVelocity(String gunKey) {
        return impulse(gunKey) / (double)MASS.get(gunKey).floatValue();
    }

    public static double peakDegrees(String gunKey) {
        return freeRecoilVelocity(gunKey) * (isHandgun(gunKey) ? 1.6 : 0.55);
    }
}
