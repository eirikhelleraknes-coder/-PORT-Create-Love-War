package net.pttheta.loveandwar.gun.runtime;

import java.util.Map;
import java.util.Map.Entry;

final class Accuracy {
    private static final Map<String, float[]> TABLE = Map.ofEntries(
        e("mat49", 9.0F, 12.0F),
        e("mat4954", 5.0F, 12.0F),
        e("thompson", 7.0F, 14.0F),
        e("mars", 2.0F, 12.0F),
        e("walker", 1.5F, 15.0F),
        e("navycarbine", 0.5F, 8.0F),
        e("perrin", 0.5F, 6.0F),
        e("dreysepistol", 15.0F, 25.0F),
        e("arm_pistol", 10.0F, 9.0F),
        e("g11k2", 1.0F, 3.0F),
        e("aai_acr", 1.0F, 3.0F),
        e("sa81", 10.0F, 3.5F),
        e("em2", 1.5F, 3.0F),
        e("chauchat", 2.0F, 10.0F),
        e("lebel", 1.0F, 3.5F),
        e("lebel_scope", 1.0F, 2.5F),
        e("rsc17", 2.5F, 4.0F),
        e("berthier", 2.0F, 4.5F),
        e("krag", 0.5F, 2.5F),
        e("krag_clean", 0.5F, 2.5F),
        e("leemetford", 1.0F, 3.5F),
        e("mas62", 3.0F, 3.0F),
        e("monitor", 3.0F, 4.0F),
        e("stg57", 3.0F, 2.5F),
        e("wf54", 3.0F, 3.0F),
        e("wz38", 2.5F, 2.5F),
        e("vetterli", 3.5F, 4.5F),
        e("vetterlivitali", 3.5F, 4.5F),
        e("martini_henry", 5.0F, 4.5F),
        e("martini_repeater", 5.0F, 5.0F),
        e("martinicarbine", 5.0F, 6.0F),
        e("snider_enfield", 2.0F, 6.0F),
        e("snider_enfield_carbine", 3.0F, 8.0F),
        e("chassepot", 4.0F, 6.0F),
        e("dreyse", 5.0F, 8.0F),
        e("p53_enfield", 9.0F, 6.0F),
        e("p61_enfield", 10.0F, 8.0F),
        e("wz35", 0.25F, 3.0F),
        e("tankgewehr", 0.25F, 3.0F),
        e("gepard_m3", 0.75F, 2.5F),
        e("1887", 10.0F, 90.0F),
        e("alof", 10.0F, 90.0F),
        e("sjogren", 10.0F, 72.0F),
        e("greener", 5.0F, 72.0F),
        e("caws", 4.0F, 60.0F)
    );

    private Accuracy() {
    }

    private static Entry<String, float[]> e(String gun, float base, float moa) {
        return Map.entry(gun, new float[]{base, moa});
    }

    static boolean has(String gunKey) {
        return TABLE.containsKey(gunKey);
    }

    static float groupMoa(String gunKey, float resolvedSpread) {
        float[] row = TABLE.get(gunKey);
        return row[1] * (row[0] > 0.0F ? resolvedSpread / row[0] : 1.0F);
    }

    static double sigmaDegrees(String gunKey, float resolvedSpread) {
        return (double)groupMoa(gunKey, resolvedSpread) / 60.0 / 4.29;
    }
}
