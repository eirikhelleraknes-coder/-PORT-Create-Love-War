package net.pttheta.loveandwar.gun.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent.Pre;
import net.pttheta.loveandwar.gun.runtime.GunActionState;
import net.pttheta.loveandwar.gun.runtime.GunEngine;
import net.pttheta.loveandwar.gun.runtime.GunItem;
import net.pttheta.loveandwar.item.ModDataComponents;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
    modid = "createloveandwar",
    value = {Dist.CLIENT}
)
public final class AdsBlendState {
    private static final float RATE_IN = 8.0F;
    private static final float RATE_OUT = 10.0F;
    private static final boolean DIAG = Boolean.getBoolean("lw.adsdiag");
    private static float blend;
    private static long lastFrameNanos;
    private static final long PREDICTION_NANOS = 400000000L;
    private static boolean predictedAiming;
    private static long predictedUntilNanos;
    private static String predictedKey = "";

    private AdsBlendState() {
    }

    @SubscribeEvent
    static void onRenderFrame(Pre event) {
        boolean aiming = aiming();
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0L ? 0.0F : (float)(now - lastFrameNanos) / 1.0E9F;
        lastFrameNanos = now;
        dt = Math.min(dt, 0.1F);
        float t = Mth.clamp(1.0F - (float)Math.exp((double)(-dt * (aiming ? 8.0F : 10.0F))), 0.0F, 1.0F);
        if (DIAG) {
            LoggerFactory.getLogger("createloveandwar/ads").info("ADS dt={} t={} blend={} aiming={}", new Object[]{dt, t, blend, aiming});
        }

        blend = Mth.lerp(t, blend, aiming ? 1.0F : 0.0F);
        if (!aiming && blend < 0.01F) {
            blend = 0.0F;
        }
    }

    public static float blend() {
        return blend;
    }

    public static boolean fullyAimed() {
        return blend > 0.999F;
    }

    public static void onAimPressSent(ItemStack stack, String inputType) {
        GunEngine.predictToggledGroup(stack, inputType).filter(group -> group.key().startsWith("ads")).ifPresent(group -> {
            GunActionState state = (GunActionState)stack.getOrDefault(ModDataComponents.GUN_ACTION_STATE, GunActionState.IDLE);
            predictedAiming = !state.activeToggles().contains(group.key());
            predictedKey = group.key();
            predictedUntilNanos = System.nanoTime() + 400000000L;
        });
    }

    public static String predictedAimKey() {
        return predictedUntilNanos != 0L && predictedAiming ? predictedKey : null;
    }

    private static boolean aiming() {
        boolean server = serverAiming();
        if (predictedUntilNanos != 0L) {
            if (server != predictedAiming && System.nanoTime() <= predictedUntilNanos) {
                return predictedAiming;
            }

            predictedUntilNanos = 0L;
        }

        return server;
    }

    private static boolean serverAiming() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return false;
        } else {
            ItemStack stack = mc.player.getMainHandItem();
            if (!(stack.getItem() instanceof GunItem)) {
                return false;
            } else {
                GunActionState state = (GunActionState)stack.getOrDefault(ModDataComponents.GUN_ACTION_STATE, GunActionState.IDLE);

                for (String toggle : state.activeToggles()) {
                    if (toggle.startsWith("ads")) {
                        return true;
                    }
                }

                return false;
            }
        }
    }
}
