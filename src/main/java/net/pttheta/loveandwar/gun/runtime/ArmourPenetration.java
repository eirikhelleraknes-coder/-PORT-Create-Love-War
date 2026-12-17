package net.pttheta.loveandwar.gun.runtime;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer.Reduction;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
    modid = "createloveandwar"
)
public final class ArmourPenetration {
    private static LivingEntity target;
    private static float fraction;

    private ArmourPenetration() {
    }

    static void during(LivingEntity victim, float penetration, Runnable hurt) {
        if (penetration <= 0.0F) {
            hurt.run();
        } else {
            target = victim;
            fraction = penetration;

            try {
                hurt.run();
            } finally {
                target = null;
                fraction = 0.0F;
            }
        }
    }

    @SubscribeEvent
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (target != null && event.getEntity() == target) {
            float keep = 1.0F - fraction;
            event.addReductionModifier(Reduction.ARMOR, (container, reduction) -> reduction * keep);
        }
    }
}
